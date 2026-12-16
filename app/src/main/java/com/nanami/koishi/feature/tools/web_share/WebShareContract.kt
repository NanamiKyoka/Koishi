package com.nanami.koishi.feature.tools.web_share

import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.PickedFile
import com.nanami.koishi.feature.tools.web_share.engine.ReceivedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.SharedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.UploadProgressEntry
import com.nanami.koishi.feature.tools.web_share.engine.WebShareNetworkUtil

data class WebShareUiState(
    val isRunning: Boolean = false,
    val isTransitioning: Boolean = false,
    val port: Int? = null,
    val localAddresses: List<String> = emptyList(),
    val selectedAddressIndex: Int = 0,
    val passcodeEnabled: Boolean = false,
    val passcode: String = "",
    val allowUpload: Boolean = true,
    val sharedFiles: List<SharedFileEntry> = emptyList(),
    val receivedFiles: List<ReceivedFileEntry> = emptyList(),
    val activeUploads: List<UploadProgressEntry> = emptyList(),
    val folderUri: String = "",
    val userMessageRes: Int? = null,
    val userMessageArgs: List<String> = emptyList(),
    val userMessageIsError: Boolean = false
) {
    val accessUrls: List<String>
        get() {
            val activePort = port ?: return emptyList()
            return WebShareNetworkUtil.buildAccessUrls(localAddresses, activePort)
        }

    val primaryUrl: String?
        get() {
            val urls = accessUrls
            if (urls.isEmpty()) return null
            val safeIndex = selectedAddressIndex.coerceIn(0, urls.lastIndex)
            return urls[safeIndex]
        }
}

sealed interface WebShareUiEvent {
    data class OnToggleServer(val enabled: Boolean) : WebShareUiEvent
    data object OnRefreshNetwork : WebShareUiEvent
    data class OnSelectAddress(val index: Int) : WebShareUiEvent
    data class OnTogglePasscode(val enabled: Boolean) : WebShareUiEvent
    data object OnRegeneratePasscode : WebShareUiEvent
    data class OnToggleAllowUpload(val enabled: Boolean) : WebShareUiEvent
    data class OnFilesPicked(val files: List<PickedFile>) : WebShareUiEvent
    data class OnRemoveSharedFile(val fileId: String) : WebShareUiEvent
    data object OnClearSharedFiles : WebShareUiEvent
    data class OnRemoveReceivedRecord(val id: String) : WebShareUiEvent
    data object OnClearReceivedRecords : WebShareUiEvent
    data object OnDismissMessage : WebShareUiEvent
}
