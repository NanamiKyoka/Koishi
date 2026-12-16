package com.nanami.koishi.feature.tools.web_share.engine

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class WebShareHttpServerTest {

    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun servesOfflineHtmlWithoutExternalCdnLinks() = runTest {
        val delegate = FakeDelegate()
        val server = WebShareHttpServer(delegate)
        val port = server.start(host = "127.0.0.1", preferredPort = 0)
        try {
            val response = client.newCall(
                Request.Builder().url("http://127.0.0.1:$port/").get().build()
            ).execute()
            response.use { res ->
                assertEquals(200, res.code)
                val html = res.body?.string().orEmpty()
                assertTrue(html.contains("Koishi Web Share"))
                assertFalse(html.contains("https://"))
                assertFalse(html.contains("http://"))
            }
        } finally {
            server.stop()
        }
    }

    @Test
    fun enforcesPasscodeForListDownloadAndUpload() = runTest {
        val payload = "你好，Koishi 网页快传！".toByteArray(StandardCharsets.UTF_8)
        val fileId = "fileId_12345678"
        val delegate = FakeDelegate(
            passcodeEnabled = true,
            passcode = "K9M4P2",
            allowUpload = true,
            files = mapOf(fileId to FakeSharedFile(fileId, "测试报告.txt", "text/plain", payload))
        )
        val server = WebShareHttpServer(delegate)
        val port = server.start(host = "127.0.0.1", preferredPort = 0)
        try {
            // Unauthenticated requests are rejected with 401
            client.newCall(Request.Builder().url("http://127.0.0.1:$port/api/files").get().build()).execute().use {
                assertEquals(401, it.code)
            }
            client.newCall(Request.Builder().url("http://127.0.0.1:$port/api/files/$fileId").get().build()).execute().use {
                assertEquals(401, it.code)
            }
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/upload?name=a.txt")
                    .post("abc".toRequestBody("text/plain".toMediaType()))
                    .build()
            ).execute().use {
                assertEquals(401, it.code)
            }

            // Wrong passcode is rejected
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/auth")
                    .post("""{"passcode":"WRONG"}""".toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute().use {
                assertEquals(401, it.code)
            }

            // Correct passcode returns session token
            val token = client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/auth")
                    .post("""{"passcode":"k9m4p2"}""".toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute().use { res ->
                assertEquals(200, res.code)
                val auth = json.decodeFromString<WebShareAuthResponseDto>(res.body!!.string())
                assertTrue(auth.ok)
                assertNotNull(auth.token)
                auth.token!!
            }

            // Authenticated file listing succeeds
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/files")
                    .header(WebShareHttpServer.HEADER_TOKEN, token)
                    .get()
                    .build()
            ).execute().use { res ->
                assertEquals(200, res.code)
                val list = json.decodeFromString<WebShareFilesResponseDto>(res.body!!.string())
                assertEquals(1, list.files.size)
                assertEquals("测试报告.txt", list.files.single().name)
            }

            // Authenticated streaming download via query token succeeds with UTF-8 Content-Disposition
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/files/$fileId?token=$token")
                    .get()
                    .build()
            ).execute().use { res ->
                assertEquals(200, res.code)
                val disposition = res.header("Content-Disposition").orEmpty()
                assertTrue(disposition.contains("filename*=UTF-8''"))
                assertArrayEquals(payload, res.body!!.bytes())
            }
        } finally {
            server.stop()
        }
    }

    @Test
    fun blocksInvalidFileIdAndPathTraversalAttempts() = runTest {
        val fileId = "validFile_987654"
        val delegate = FakeDelegate(
            passcodeEnabled = false,
            files = mapOf(fileId to FakeSharedFile(fileId, "demo.bin", "application/octet-stream", byteArrayOf(1, 2, 3)))
        )
        val server = WebShareHttpServer(delegate)
        val port = server.start(host = "127.0.0.1", preferredPort = 0)
        try {
            // Encoded traversal attempt
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/files/..%2F..%2Fetc%2Fpasswd")
                    .get()
                    .build()
            ).execute().use {
                assertEquals(400, it.code)
            }

            // Multi-segment path
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/files/sub/dir/file")
                    .get()
                    .build()
            ).execute().use {
                assertEquals(400, it.code)
            }

            // Unknown valid-format fileId returns 404
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/files/unknownId_123456")
                    .get()
                    .build()
            ).execute().use {
                assertEquals(404, it.code)
            }
        } finally {
            server.stop()
        }
    }

    @Test
    fun uploadRespectsToggleSanitizesFileNameAndPreventsOverwrite() = runTest {
        val delegate = FakeDelegate(passcodeEnabled = false, allowUpload = false)
        val server = WebShareHttpServer(delegate)
        val port = server.start(host = "127.0.0.1", preferredPort = 0)
        try {
            // Disabled upload returns 403
            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/upload?name=test.txt")
                    .post("hello".toRequestBody("text/plain".toMediaType()))
                    .build()
            ).execute().use {
                assertEquals(403, it.code)
            }

            // Enable upload and test malicious filename + duplicate name
            delegate.allowUpload = true
            val encodedDirty = URLEncoder.encode("../../evil/report.txt", StandardCharsets.UTF_8.name())
            val firstBody = "first payload".toByteArray(StandardCharsets.UTF_8)
            val secondBody = "second payload".toByteArray(StandardCharsets.UTF_8)

            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/upload?name=$encodedDirty")
                    .post(firstBody.toRequestBody("text/plain".toMediaType()))
                    .build()
            ).execute().use { res ->
                assertEquals(200, res.code)
                val uploadRes = json.decodeFromString<WebShareUploadResponseDto>(res.body!!.string())
                assertTrue(uploadRes.ok)
                assertEquals("evil_report.txt", uploadRes.fileName)
                assertEquals(firstBody.size.toLong(), uploadRes.size)
            }

            client.newCall(
                Request.Builder()
                    .url("http://127.0.0.1:$port/api/upload?name=$encodedDirty")
                    .post(secondBody.toRequestBody("text/plain".toMediaType()))
                    .build()
            ).execute().use { res ->
                assertEquals(200, res.code)
                val uploadRes = json.decodeFromString<WebShareUploadResponseDto>(res.body!!.string())
                assertTrue(uploadRes.ok)
                assertEquals("evil_report (1).txt", uploadRes.fileName)
            }

            assertArrayEquals(firstBody, delegate.uploads["evil_report.txt"])
            assertArrayEquals(secondBody, delegate.uploads["evil_report (1).txt"])
        } finally {
            server.stop()
        }
    }

    private data class FakeSharedFile(
        val id: String,
        val name: String,
        val mimeType: String,
        val bytes: ByteArray
    )

    private class FakeDelegate(
        var passcodeEnabled: Boolean = false,
        var passcode: String = "",
        var allowUpload: Boolean = true,
        private val files: Map<String, FakeSharedFile> = emptyMap()
    ) : WebShareServerDelegate {
        val uploads = linkedMapOf<String, ByteArray>()

        override fun currentSnapshot(): WebShareServerSnapshot = WebShareServerSnapshot(
            sharedFiles = files.values.map {
                SharedFileEntry(
                    id = it.id,
                    uri = "content://fake/${it.id}",
                    name = it.name,
                    size = it.bytes.size.toLong(),
                    mimeType = it.mimeType,
                    addedAtMillis = 0L
                )
            },
            allowUpload = allowUpload,
            passcodeEnabled = passcodeEnabled,
            passcode = passcode
        )

        override fun openSharedFile(fileId: String): WebShareReadableFile? {
            val file = files[fileId] ?: return null
            return WebShareReadableFile(
                id = file.id,
                name = file.name,
                size = file.bytes.size.toLong(),
                mimeType = file.mimeType,
                openStream = { ByteArrayInputStream(file.bytes) }
            )
        }

        override fun openUploadTarget(fileName: String, mimeType: String): WebSharePendingUpload {
            val unique = WebShareSecurity.resolveUniqueFileName(fileName) { uploads.containsKey(it) }
            val out = ByteArrayOutputStream()
            return WebSharePendingUpload(
                finalName = unique,
                output = out,
                publish = { success, bytesWritten ->
                    if (success) {
                        uploads[unique] = out.toByteArray()
                        ReceivedFileEntry(
                            id = unique,
                            name = unique,
                            size = bytesWritten,
                            mimeType = mimeType,
                            contentUri = null,
                            folderUri = "",
                            receivedAtMillis = 0L
                        )
                    } else {
                        null
                    }
                }
            )
        }

        override fun onUploadProgress(uploadId: String, fileName: String, bytesReceived: Long, totalBytes: Long) = Unit

        override fun onUploadFinished(uploadId: String, received: ReceivedFileEntry?) = Unit

        override fun deviceName(): String = "Test Device"
    }
}
