package com.nanami.koishi.feature.tools.web_share.engine

import kotlinx.serialization.Serializable
import java.io.InputStream
import java.io.OutputStream

data class SharedFileEntry(
    val id: String,
    val uri: String,
    val name: String,
    val size: Long,
    val mimeType: String,
    val addedAtMillis: Long
)

data class ReceivedFileEntry(
    val id: String,
    val name: String,
    val size: Long,
    val mimeType: String,
    val contentUri: String?,
    val folderUri: String,
    val receivedAtMillis: Long
)

data class UploadProgressEntry(
    val id: String,
    val fileName: String,
    val bytesReceived: Long,
    val totalBytes: Long
) {
    val progress: Float
        get() = if (totalBytes > 0L) {
            (bytesReceived.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class WebShareServerSnapshot(
    val sharedFiles: List<SharedFileEntry>,
    val allowUpload: Boolean,
    val passcodeEnabled: Boolean,
    val passcode: String
)

data class WebShareReadableFile(
    val id: String,
    val name: String,
    val size: Long,
    val mimeType: String,
    val openStream: () -> InputStream
)

data class WebSharePendingUpload(
    val finalName: String,
    val output: OutputStream,
    val publish: (success: Boolean, bytesWritten: Long) -> ReceivedFileEntry?
)

interface WebShareServerDelegate {
    fun currentSnapshot(): WebShareServerSnapshot
    fun openSharedFile(fileId: String): WebShareReadableFile?
    fun openUploadTarget(fileName: String, mimeType: String): WebSharePendingUpload
    fun onUploadProgress(uploadId: String, fileName: String, bytesReceived: Long, totalBytes: Long)
    fun onUploadFinished(uploadId: String, received: ReceivedFileEntry?)
    fun deviceName(): String
}

@Serializable
data class WebShareStatusDto(
    val authRequired: Boolean,
    val authenticated: Boolean,
    val allowUpload: Boolean,
    val deviceName: String
)

@Serializable
data class WebShareFileItemDto(
    val id: String,
    val name: String,
    val size: Long,
    val mimeType: String
)

@Serializable
data class WebShareFilesResponseDto(
    val allowUpload: Boolean,
    val files: List<WebShareFileItemDto>
)

@Serializable
data class WebShareAuthRequestDto(
    val passcode: String = ""
)

@Serializable
data class WebShareAuthResponseDto(
    val ok: Boolean,
    val token: String? = null,
    val error: String? = null
)

@Serializable
data class WebShareUploadResponseDto(
    val ok: Boolean,
    val fileName: String,
    val size: Long
)

@Serializable
data class WebShareErrorDto(
    val error: String
)
