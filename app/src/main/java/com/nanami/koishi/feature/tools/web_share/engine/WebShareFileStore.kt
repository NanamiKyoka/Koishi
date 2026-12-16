package com.nanami.koishi.feature.tools.web_share.engine

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

class WebShareFileStore(private val context: Context) {

    private val appContext = context.applicationContext

    fun openUploadTarget(fileName: String, mimeType: String): WebSharePendingUpload {
        val sanitized = WebShareSecurity.sanitizeFileName(fileName)
        val resolvedMime = resolveMimeType(sanitized, mimeType)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openWithMediaStore(sanitized, resolvedMime)
        } else {
            openWithLegacyDirectory(sanitized, resolvedMime)
        }
    }

    fun folderUri(): String {
        val documentId = "primary:${Environment.DIRECTORY_DOWNLOADS}/$SUB_DIRECTORY"
        return DocumentsContract.buildDocumentUri(
            EXTERNAL_STORAGE_AUTHORITY,
            documentId
        ).toString()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun openWithMediaStore(desiredName: String, mimeType: String): WebSharePendingUpload {
        val resolver = appContext.contentResolver
        val existingNames = queryExistingMediaStoreNames()
        val uniqueName = WebShareSecurity.resolveUniqueFileName(desiredName) { candidate ->
            existingNames.contains(candidate.lowercase(Locale.ROOT))
        }
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$SUB_DIRECTORY"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, uniqueName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create destination file")
        val output = resolver.openOutputStream(uri)
            ?: run {
                resolver.delete(uri, null, null)
                error("Unable to open destination file")
            }
        val folder = folderUri()
        return WebSharePendingUpload(
            finalName = uniqueName,
            output = output,
            publish = { success, bytesWritten ->
                if (success) {
                    val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                    ReceivedFileEntry(
                        id = UUID.randomUUID().toString(),
                        name = uniqueName,
                        size = bytesWritten,
                        mimeType = mimeType,
                        contentUri = uri.toString(),
                        folderUri = folder,
                        receivedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    resolver.delete(uri, null, null)
                    null
                }
            }
        )
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun queryExistingMediaStoreNames(): Set<String> {
        val resolver = appContext.contentResolver
        val relativePrefix = "${Environment.DIRECTORY_DOWNLOADS}/$SUB_DIRECTORY/"
        val relativeExact = "${Environment.DIRECTORY_DOWNLOADS}/$SUB_DIRECTORY"
        val names = mutableSetOf<String>()
        runCatching {
            resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
                arrayOf(relativePrefix, relativeExact),
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameIndex)
                        if (!name.isNullOrBlank()) {
                            names.add(name.lowercase(Locale.ROOT))
                        }
                    }
                }
            }
        }
        return names
    }

    @Suppress("DEPRECATION")
    private fun openWithLegacyDirectory(desiredName: String, mimeType: String): WebSharePendingUpload {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            SUB_DIRECTORY
        )
        if (!directory.exists() && !directory.mkdirs()) {
            error("Unable to create download directory")
        }
        val uniqueName = WebShareSecurity.resolveUniqueFileName(desiredName) { candidate ->
            File(directory, candidate).exists()
        }
        val target = File(directory, uniqueName)
        val folder = folderUri()
        return WebSharePendingUpload(
            finalName = uniqueName,
            output = FileOutputStream(target),
            publish = { success, bytesWritten ->
                if (success) {
                    val contentUri = runCatching {
                        FileProvider.getUriForFile(
                            appContext,
                            "${appContext.packageName}.fileprovider",
                            target
                        ).toString()
                    }.getOrNull()
                    ReceivedFileEntry(
                        id = UUID.randomUUID().toString(),
                        name = uniqueName,
                        size = bytesWritten,
                        mimeType = mimeType,
                        contentUri = contentUri,
                        folderUri = folder,
                        receivedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    target.delete()
                    null
                }
            }
        )
    }

    private fun resolveMimeType(fileName: String, providedMime: String): String {
        val cleaned = providedMime.trim()
        if (cleaned.isNotEmpty() && cleaned != "application/octet-stream") {
            return cleaned
        }
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isNotEmpty()) {
            val mapped = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            if (!mapped.isNullOrBlank()) return mapped
        }
        return "application/octet-stream"
    }

    companion object {
        const val SUB_DIRECTORY = "Koishi/WebShare"
        const val DISPLAY_PATH = "Download/Koishi/WebShare"
        private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

        fun openReceivedFile(context: Context, entry: ReceivedFileEntry): Boolean {
            val contentUri = entry.contentUri?.let { runCatching { it.toUri() }.getOrNull() }
            if (contentUri != null) {
                val mime = entry.mimeType.ifBlank { "*/*" }
                val fileIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val opened = runCatching {
                    context.startActivity(fileIntent)
                    true
                }.getOrDefault(false)
                if (opened) return true

                val genericIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val openedGeneric = runCatching {
                    context.startActivity(genericIntent)
                    true
                }.getOrDefault(false)
                if (openedGeneric) return true
            }
            return openFolder(context, entry.folderUri)
        }

        fun openFolder(context: Context, folderUriString: String): Boolean {
            val folderUri: Uri = runCatching { folderUriString.toUri() }.getOrNull()
                ?: return runCatching {
                    context.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                    true
                }.getOrDefault(false)
            val intents = listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(folderUri, DocumentsContract.Document.MIME_TYPE_DIR)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                Intent(Intent.ACTION_VIEW).apply {
                    data = folderUri
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
            )
            return intents.any { intent ->
                runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
            }
        }
    }
}
