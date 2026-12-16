package com.nanami.koishi.feature.tools.web_share.engine

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.connector
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.netty.NettyApplicationEngine
import io.ktor.server.plugins.origin
import io.ktor.server.request.header
import io.ktor.server.request.receiveChannel
import io.ktor.server.request.receiveText
import io.ktor.server.response.header
import io.ktor.server.response.respondOutputStream
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class WebShareHttpServer(
    private val delegate: WebShareServerDelegate,
    internal val authManager: WebShareAuthManager = WebShareAuthManager(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
) {
    private var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null
    private var boundPort: Int = 0

    val port: Int
        get() = boundPort

    val isRunning: Boolean
        get() = server != null

    suspend fun start(
        host: String = "0.0.0.0",
        preferredPort: Int = WebShareNetworkUtil.DEFAULT_PORT
    ): Int {
        check(server == null) { "WebShareHttpServer is already running" }
        val targetPort = if (preferredPort == 0) {
            0
        } else {
            WebShareNetworkUtil.findAvailablePort(preferredPort = preferredPort)
        }
        val engine = embeddedServer(
            factory = Netty,
            configure = {
                connector {
                    this.host = host
                    this.port = targetPort
                }
                enableHttp2 = false
            },
            module = { installRoutes() }
        )
        return try {
            engine.start(wait = false)
            server = engine
            boundPort = engine.engine.resolvedConnectors().firstOrNull()?.port ?: targetPort
            boundPort
        } catch (error: Exception) {
            runCatching { engine.stop(gracePeriodMillis = 0, timeoutMillis = 500) }
            server = null
            boundPort = 0
            throw error
        }
    }

    suspend fun stop() {
        val engine = server ?: return
        server = null
        boundPort = 0
        authManager.invalidateAllSessions()
        engine.stop(gracePeriodMillis = 300, timeoutMillis = 1_500)
    }

    fun invalidateSessions() {
        authManager.invalidateAllSessions()
    }

    private fun Application.installRoutes() {
        routing {
            get("/") {
                call.response.header(HttpHeaders.CacheControl, "no-store")
                call.respondText(
                    text = WebShareHtmlPage.render(),
                    contentType = ContentType.Text.Html.withParameter("charset", "utf-8"),
                    status = HttpStatusCode.OK
                )
            }

            get("/api/status") {
                val snapshot = delegate.currentSnapshot()
                val authenticated = call.isRequestAuthorized(snapshot)
                call.response.header(HttpHeaders.CacheControl, "no-store")
                call.respondJson(
                    WebShareStatusDto(
                        authRequired = snapshot.passcodeEnabled && snapshot.passcode.isNotBlank(),
                        authenticated = authenticated,
                        allowUpload = snapshot.allowUpload,
                        deviceName = delegate.deviceName()
                    )
                )
            }

            post("/api/auth") {
                val snapshot = delegate.currentSnapshot()
                val body = runCatching {
                    json.decodeFromString<WebShareAuthRequestDto>(call.receiveText())
                }.getOrNull() ?: return@post call.respondError(HttpStatusCode.BadRequest, "Invalid request body")

                val remoteKey = call.request.origin.remoteAddress
                val (result, token) = authManager.authenticate(
                    remoteKey = remoteKey,
                    passcodeEnabled = snapshot.passcodeEnabled,
                    activePasscode = snapshot.passcode,
                    providedPasscode = body.passcode
                )
                when (result) {
                    PasscodeAuthResult.AUTHORIZED -> call.respondJson(
                        WebShareAuthResponseDto(ok = true, token = token)
                    )
                    PasscodeAuthResult.INVALID -> call.respondJson(
                        WebShareAuthResponseDto(ok = false, error = "Invalid passcode"),
                        status = HttpStatusCode.Unauthorized
                    )
                    PasscodeAuthResult.RATE_LIMITED -> call.respondJson(
                        WebShareAuthResponseDto(ok = false, error = "Too many attempts"),
                        status = HttpStatusCode.TooManyRequests
                    )
                }
            }

            get("/api/files") {
                val snapshot = delegate.currentSnapshot()
                if (!call.isRequestAuthorized(snapshot)) {
                    return@get call.respondError(HttpStatusCode.Unauthorized, "Passcode required")
                }
                call.response.header(HttpHeaders.CacheControl, "no-store")
                call.respondJson(
                    WebShareFilesResponseDto(
                        allowUpload = snapshot.allowUpload,
                        files = snapshot.sharedFiles.map { entry ->
                            WebShareFileItemDto(
                                id = entry.id,
                                name = entry.name,
                                size = entry.size,
                                mimeType = entry.mimeType
                            )
                        }
                    )
                )
            }

            get("/api/files/{id...}") {
                val snapshot = delegate.currentSnapshot()
                if (!call.isRequestAuthorized(snapshot)) {
                    return@get call.respondError(HttpStatusCode.Unauthorized, "Passcode required")
                }
                val idSegments = call.parameters.getAll("id").orEmpty()
                if (idSegments.size != 1) {
                    return@get call.respondError(HttpStatusCode.BadRequest, "Invalid file id")
                }
                val fileId = idSegments.first()
                if (!WebShareSecurity.isValidFileId(fileId)) {
                    return@get call.respondError(HttpStatusCode.BadRequest, "Invalid file id")
                }
                val readable = delegate.openSharedFile(fileId)
                    ?: return@get call.respondError(HttpStatusCode.NotFound, "File not found")

                val inputStream = try {
                    withContext(Dispatchers.IO) { readable.openStream() }
                } catch (_: Exception) {
                    return@get call.respondError(HttpStatusCode.NotFound, "File unavailable")
                }

                val contentType = runCatching { ContentType.parse(readable.mimeType) }
                    .getOrDefault(ContentType.Application.OctetStream)
                call.response.header(
                    HttpHeaders.ContentDisposition,
                    WebShareSecurity.buildContentDisposition(readable.name)
                )
                if (readable.size >= 0L) {
                    call.response.header(HttpHeaders.ContentLength, readable.size.toString())
                }
                call.response.header(HttpHeaders.CacheControl, "no-store")
                try {
                    call.respondOutputStream(
                        contentType = contentType,
                        status = HttpStatusCode.OK
                    ) {
                        withContext(Dispatchers.IO) {
                            inputStream.use { input ->
                                val buffer = ByteArray(STREAM_BUFFER_SIZE)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    if (read > 0) write(buffer, 0, read)
                                }
                                flush()
                            }
                        }
                    }
                } catch (error: Exception) {
                    runCatching { inputStream.close() }
                    throw error
                }
            }

            post("/api/upload") {
                val snapshot = delegate.currentSnapshot()
                if (!call.isRequestAuthorized(snapshot)) {
                    return@post call.respondError(HttpStatusCode.Unauthorized, "Passcode required")
                }
                if (!snapshot.allowUpload) {
                    return@post call.respondError(HttpStatusCode.Forbidden, "Uploads are disabled")
                }
                val rawName = call.request.queryParameters["name"]
                    ?: call.request.header(HEADER_FILE_NAME)
                val safeName = WebShareSecurity.sanitizeFileName(rawName)
                val mimeType = call.request.header(HttpHeaders.ContentType)
                    ?.substringBefore(';')
                    ?.trim()
                    ?.ifBlank { null }
                    ?: "application/octet-stream"
                val expectedSize = call.request.header(HEADER_FILE_SIZE)?.toLongOrNull()
                    ?: call.request.header(HttpHeaders.ContentLength)?.toLongOrNull()
                    ?: -1L

                val uploadId = UUID.randomUUID().toString()
                val pending = try {
                    withContext(Dispatchers.IO) {
                        delegate.openUploadTarget(safeName, mimeType)
                    }
                } catch (error: Exception) {
                    return@post call.respondError(
                        HttpStatusCode.InternalServerError,
                        error.message ?: "Unable to create destination file"
                    )
                }

                var written = 0L
                var success = false
                var lastProgressAt = 0L
                delegate.onUploadProgress(uploadId, pending.finalName, 0L, expectedSize)

                val channel = call.receiveChannel()
                try {
                    withContext(Dispatchers.IO) {
                        pending.output.use { output ->
                            val buffer = ByteArray(STREAM_BUFFER_SIZE)
                            while (true) {
                                val read = channel.readAvailable(buffer, 0, buffer.size)
                                if (read < 0) break
                                if (read == 0) continue
                                output.write(buffer, 0, read)
                                written += read
                                val now = System.currentTimeMillis()
                                if (now - lastProgressAt >= PROGRESS_THROTTLE_MS) {
                                    lastProgressAt = now
                                    delegate.onUploadProgress(uploadId, pending.finalName, written, expectedSize)
                                }
                            }
                            output.flush()
                        }
                    }
                    success = true
                } catch (error: Exception) {
                    val published = runCatching {
                        withContext(Dispatchers.IO) { pending.publish(false, written) }
                    }.getOrNull()
                    delegate.onUploadFinished(uploadId, published)
                    return@post call.respondError(
                        HttpStatusCode.InternalServerError,
                        error.message ?: "Upload failed"
                    )
                }

                val received = withContext(Dispatchers.IO) {
                    pending.publish(success, written)
                }
                delegate.onUploadProgress(uploadId, pending.finalName, written, expectedSize.coerceAtLeast(written))
                delegate.onUploadFinished(uploadId, received)
                call.respondJson(
                    WebShareUploadResponseDto(
                        ok = true,
                        fileName = received?.name ?: pending.finalName,
                        size = written
                    )
                )
            }
        }
    }

    private fun ApplicationCall.isRequestAuthorized(snapshot: WebShareServerSnapshot): Boolean {
        val token = request.header(HEADER_TOKEN) ?: request.queryParameters["token"]
        val passcode = request.header(HEADER_PASSCODE)
        return authManager.isAuthorized(
            passcodeEnabled = snapshot.passcodeEnabled,
            activePasscode = snapshot.passcode,
            token = token,
            passcodeHeader = passcode
        )
    }

    private suspend inline fun <reified T> ApplicationCall.respondJson(
        payload: T,
        status: HttpStatusCode = HttpStatusCode.OK
    ) {
        respondText(
            text = json.encodeToString(payload),
            contentType = ContentType.Application.Json.withParameter("charset", "utf-8"),
            status = status
        )
    }

    private suspend fun ApplicationCall.respondError(status: HttpStatusCode, message: String) {
        respondJson(WebShareErrorDto(error = message), status = status)
    }

    companion object {
        const val HEADER_TOKEN = "X-WebShare-Token"
        const val HEADER_PASSCODE = "X-WebShare-Passcode"
        const val HEADER_FILE_NAME = "X-File-Name"
        const val HEADER_FILE_SIZE = "X-File-Size"
        private const val STREAM_BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_THROTTLE_MS = 100L
    }
}
