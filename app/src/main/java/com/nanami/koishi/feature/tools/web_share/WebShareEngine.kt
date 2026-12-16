package com.nanami.koishi.feature.tools.web_share

import android.content.Context
import android.os.Build
import androidx.core.net.toUri
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.lan_transfer.engine.discovery.NetworkInterfaceProvider
import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.PickedFile
import com.nanami.koishi.feature.tools.web_share.engine.ReceivedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.SharedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.UploadProgressEntry
import com.nanami.koishi.feature.tools.web_share.engine.WebShareFileStore
import com.nanami.koishi.feature.tools.web_share.engine.WebShareHttpServer
import com.nanami.koishi.feature.tools.web_share.engine.WebShareNetworkUtil
import com.nanami.koishi.feature.tools.web_share.engine.WebSharePendingUpload
import com.nanami.koishi.feature.tools.web_share.engine.WebShareReadableFile
import com.nanami.koishi.feature.tools.web_share.engine.WebShareSecurity
import com.nanami.koishi.feature.tools.web_share.engine.WebShareServerDelegate
import com.nanami.koishi.feature.tools.web_share.engine.WebShareServerSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

internal fun interface WebShareServiceController {
    fun setRunning(context: Context, running: Boolean)
}

private object DefaultWebShareServiceController : WebShareServiceController {
    override fun setRunning(context: Context, running: Boolean) {
        if (running) {
            WebShareForegroundService.start(context)
        } else {
            WebShareForegroundService.stop(context)
        }
    }
}

class WebShareEngine internal constructor(
    context: Context,
    private val networkInterfaceProvider: NetworkInterfaceProvider,
    private val serviceController: WebShareServiceController
) {
    constructor(context: Context) : this(
        context = context,
        networkInterfaceProvider = NetworkInterfaceProvider(),
        serviceController = DefaultWebShareServiceController
    )

    private val appContext = context.applicationContext
    private val fileStore = WebShareFileStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val serverMutex = Mutex()
    private val uploadsById = ConcurrentHashMap<String, UploadProgressEntry>()
    private var httpServer: WebShareHttpServer? = null

    private val _uiState = MutableStateFlow(
        WebShareUiState(
            localAddresses = WebShareNetworkUtil.discoverLanAddresses(networkInterfaceProvider),
            folderUri = fileStore.folderUri()
        )
    )
    val uiState: StateFlow<WebShareUiState> = _uiState.asStateFlow()

    private val serverDelegate = object : WebShareServerDelegate {
        override fun currentSnapshot(): WebShareServerSnapshot {
            val state = _uiState.value
            return WebShareServerSnapshot(
                sharedFiles = state.sharedFiles,
                allowUpload = state.allowUpload,
                passcodeEnabled = state.passcodeEnabled,
                passcode = state.passcode
            )
        }

        override fun openSharedFile(fileId: String): WebShareReadableFile? {
            if (!WebShareSecurity.isValidFileId(fileId)) return null
            val entry = _uiState.value.sharedFiles.firstOrNull { it.id == fileId } ?: return null
            val uri = entry.uri.toUri()
            return WebShareReadableFile(
                id = entry.id,
                name = entry.name,
                size = entry.size,
                mimeType = entry.mimeType,
                openStream = {
                    appContext.contentResolver.openInputStream(uri)
                        ?: error("Unable to open shared file")
                }
            )
        }

        override fun openUploadTarget(fileName: String, mimeType: String): WebSharePendingUpload =
            fileStore.openUploadTarget(fileName, mimeType)

        override fun onUploadProgress(
            uploadId: String,
            fileName: String,
            bytesReceived: Long,
            totalBytes: Long
        ) {
            uploadsById[uploadId] = UploadProgressEntry(
                id = uploadId,
                fileName = fileName,
                bytesReceived = bytesReceived,
                totalBytes = totalBytes
            )
            publishActiveUploads()
        }

        override fun onUploadFinished(uploadId: String, received: ReceivedFileEntry?) {
            uploadsById.remove(uploadId)
            _uiState.update { state ->
                val updatedReceived = if (received != null) {
                    listOf(received) + state.receivedFiles
                } else {
                    state.receivedFiles
                }
                state.copy(
                    activeUploads = uploadsById.values.toList(),
                    receivedFiles = updatedReceived
                )
            }
        }

        override fun deviceName(): String =
            "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Koishi" }
    }

    fun refreshNetwork() {
        val addresses = WebShareNetworkUtil.discoverLanAddresses(networkInterfaceProvider)
        _uiState.update { state ->
            val nextIndex = if (addresses.isEmpty()) {
                0
            } else {
                state.selectedAddressIndex.coerceIn(0, addresses.lastIndex)
            }
            state.copy(
                localAddresses = addresses,
                selectedAddressIndex = nextIndex
            )
        }
    }

    fun onEvent(event: WebShareUiEvent) {
        when (event) {
            is WebShareUiEvent.OnToggleServer -> {
                if (event.enabled) startServer() else stopServer()
            }
            WebShareUiEvent.OnRefreshNetwork -> refreshNetwork()
            is WebShareUiEvent.OnSelectAddress -> _uiState.update { state ->
                val maxIdx = (state.localAddresses.size - 1).coerceAtLeast(0)
                state.copy(selectedAddressIndex = event.index.coerceIn(0, maxIdx))
            }
            is WebShareUiEvent.OnTogglePasscode -> togglePasscode(event.enabled)
            WebShareUiEvent.OnRegeneratePasscode -> regeneratePasscode()
            is WebShareUiEvent.OnToggleAllowUpload -> _uiState.update {
                it.copy(allowUpload = event.enabled)
            }
            is WebShareUiEvent.OnFilesPicked -> addSharedFiles(event.files)
            is WebShareUiEvent.OnRemoveSharedFile -> _uiState.update { state ->
                state.copy(sharedFiles = state.sharedFiles.filterNot { it.id == event.fileId })
            }
            WebShareUiEvent.OnClearSharedFiles -> _uiState.update {
                it.copy(sharedFiles = emptyList())
            }
            is WebShareUiEvent.OnRemoveReceivedRecord -> _uiState.update { state ->
                state.copy(receivedFiles = state.receivedFiles.filterNot { it.id == event.id })
            }
            WebShareUiEvent.OnClearReceivedRecords -> _uiState.update {
                it.copy(receivedFiles = emptyList())
            }
            WebShareUiEvent.OnDismissMessage -> _uiState.update {
                it.copy(userMessageRes = null, userMessageArgs = emptyList(), userMessageIsError = false)
            }
        }
    }

    private fun startServer() {
        scope.launch {
            serverMutex.withLock {
                if (httpServer?.isRunning == true) return@withLock
                _uiState.update { it.copy(isTransitioning = true) }
                val addresses = withContext(Dispatchers.IO) {
                    WebShareNetworkUtil.discoverLanAddresses(networkInterfaceProvider)
                }
                if (addresses.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isRunning = false,
                            isTransitioning = false,
                            port = null,
                            localAddresses = emptyList(),
                            userMessageRes = R.string.web_share_no_lan_error,
                            userMessageArgs = emptyList(),
                            userMessageIsError = true
                        )
                    }
                    return@withLock
                }
                val server = WebShareHttpServer(delegate = serverDelegate)
                val boundPort = runCatching {
                    withContext(Dispatchers.IO) {
                        server.start(host = "0.0.0.0", preferredPort = WebShareNetworkUtil.DEFAULT_PORT)
                    }
                }.getOrElse {
                    _uiState.update {
                        it.copy(
                            isRunning = false,
                            isTransitioning = false,
                            port = null,
                            localAddresses = addresses,
                            userMessageRes = R.string.web_share_start_failed,
                            userMessageArgs = emptyList(),
                            userMessageIsError = true
                        )
                    }
                    return@withLock
                }
                httpServer = server
                _uiState.update { state ->
                    state.copy(
                        isRunning = true,
                        isTransitioning = false,
                        port = boundPort,
                        localAddresses = addresses,
                        selectedAddressIndex = state.selectedAddressIndex.coerceIn(0, addresses.lastIndex),
                        userMessageRes = R.string.web_share_started_toast,
                        userMessageArgs = emptyList(),
                        userMessageIsError = false
                    )
                }
                serviceController.setRunning(appContext, true)
            }
        }
    }

    private fun stopServer() {
        scope.launch {
            serverMutex.withLock {
                val runningServer = httpServer
                if (runningServer == null && !_uiState.value.isRunning) {
                    serviceController.setRunning(appContext, false)
                    return@withLock
                }
                _uiState.update { it.copy(isTransitioning = true) }
                httpServer = null
                uploadsById.clear()
                runCatching {
                    withContext(Dispatchers.IO) {
                        runningServer?.stop()
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        isRunning = false,
                        isTransitioning = false,
                        port = null,
                        activeUploads = emptyList(),
                        userMessageRes = R.string.web_share_stopped_toast,
                        userMessageArgs = emptyList(),
                        userMessageIsError = false
                    )
                }
                serviceController.setRunning(appContext, false)
            }
        }
    }

    private fun togglePasscode(enabled: Boolean) {
        httpServer?.invalidateSessions()
        _uiState.update { state ->
            val code = if (enabled) {
                state.passcode.ifBlank { WebShareSecurity.generatePasscode() }
            } else {
                ""
            }
            state.copy(passcodeEnabled = enabled, passcode = code)
        }
    }

    private fun regeneratePasscode() {
        httpServer?.invalidateSessions()
        _uiState.update { state ->
            if (!state.passcodeEnabled) state
            else state.copy(passcode = WebShareSecurity.generatePasscode())
        }
    }

    private fun addSharedFiles(pickedFiles: List<PickedFile>) {
        if (pickedFiles.isEmpty()) return
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val existingUris = state.sharedFiles.mapTo(mutableSetOf()) { it.uri }
            val additions = pickedFiles
                .filter { existingUris.add(it.uri.toString()) }
                .map { picked ->
                    SharedFileEntry(
                        id = WebShareSecurity.generateFileId(),
                        uri = picked.uri.toString(),
                        name = picked.displayName ?: picked.fileName,
                        size = picked.size,
                        mimeType = picked.mimeType,
                        addedAtMillis = now
                    )
                }
            val merged = state.sharedFiles + additions
            state.copy(
                sharedFiles = merged,
                userMessageRes = if (additions.isNotEmpty()) R.string.web_share_files_added else null,
                userMessageArgs = if (additions.isNotEmpty()) listOf(additions.size.toString()) else emptyList(),
                userMessageIsError = false
            )
        }
    }

    private fun publishActiveUploads() {
        _uiState.update { it.copy(activeUploads = uploadsById.values.toList()) }
    }
}
