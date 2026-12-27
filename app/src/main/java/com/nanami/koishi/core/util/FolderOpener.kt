package com.nanami.koishi.core.util

import android.app.Activity
import android.app.DownloadManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.os.Process
import android.provider.DocumentsContract
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File

internal data class FolderOpenAttempt(
    val action: String,
    val uri: String? = null,
    val mimeType: String? = null,
    val componentPackage: String? = null,
    val componentClass: String? = null,
    val grantReadPermission: Boolean = false
)

internal object FolderOpener {

    const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    const val MIME_TYPE_DIR = DocumentsContract.Document.MIME_TYPE_DIR

    private const val PRIMARY_PREFIX = "primary:"
    private const val DOCUMENTS_UI_FILES_ACTIVITY = "com.android.documentsui.files.FilesActivity"
    private val DOCUMENTS_UI_PACKAGES = listOf(
        "com.google.android.documentsui",
        "com.android.documentsui"
    )

    fun buildDownloadFolderUri(subDirectory: String): String {
        val documentId = buildExternalStorageDocumentId("${Environment.DIRECTORY_DOWNLOADS}/$subDirectory")
        return DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, documentId).toString()
    }

    fun open(context: Context, folderUriString: String): Boolean {
        val parsedUri = folderUriString.takeIf { it.isNotBlank() }
            ?.let { runCatching { it.toUri() }.getOrNull() }
        val relativePath = if (parsedUri != null) {
            extractPrimaryRelativePath(folderUriString)
        } else {
            null
        }
        if (relativePath != null) {
            ensurePrimaryDownloadDirectory(relativePath)
        }
        val holdsReadGrant = parsedUri != null && holdsReadUriPermission(context, parsedUri)
        val attempts = buildAttemptPlan(
            folderUriString = if (parsedUri != null) folderUriString else "",
            holdsReadGrant = holdsReadGrant
        )
        return attempts.any { attempt ->
            val intent = attempt.toIntent(parsedUri, context)
            runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }

    internal fun buildExternalStorageDocumentId(relativePath: String): String {
        val normalized = normalizeRelativePath(relativePath)
        return "$PRIMARY_PREFIX$normalized"
    }

    internal fun normalizeRelativePath(path: String): String = path
        .replace('\\', '/')
        .split('/')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("/")

    internal fun extractPrimaryRelativePath(folderUriString: String): String? {
        val prefix = "content://$EXTERNAL_STORAGE_AUTHORITY/"
        if (!folderUriString.startsWith(prefix)) return null
        val path = folderUriString.removePrefix(prefix)
            .substringBefore('?')
            .substringBefore('#')
        val docMarker = "/document/"
        val encodedId = when {
            path.contains(docMarker) -> path.substringAfterLast(docMarker)
            path.startsWith("document/") -> path.removePrefix("document/")
            path.startsWith("tree/") -> path.removePrefix("tree/")
            else -> return null
        }.substringBefore('/')
        if (encodedId.isEmpty()) return null
        val decodedId = decodePercentEncoded(encodedId) ?: return null
        if (!decodedId.startsWith(PRIMARY_PREFIX)) return null
        val relative = normalizeRelativePath(decodedId.removePrefix(PRIMARY_PREFIX))
        return relative.ifEmpty { null }
    }

    internal fun buildAttemptPlan(
        folderUriString: String,
        holdsReadGrant: Boolean
    ): List<FolderOpenAttempt> {
        val attempts = mutableListOf<FolderOpenAttempt>()
        if (folderUriString.isNotBlank()) {
            DOCUMENTS_UI_PACKAGES.forEach { pkg ->
                attempts += FolderOpenAttempt(
                    action = Intent.ACTION_VIEW,
                    uri = folderUriString,
                    mimeType = DocumentsContract.Document.MIME_TYPE_DIR,
                    componentPackage = pkg,
                    componentClass = DOCUMENTS_UI_FILES_ACTIVITY,
                    grantReadPermission = holdsReadGrant
                )
            }
            attempts += FolderOpenAttempt(
                action = Intent.ACTION_VIEW,
                uri = folderUriString,
                mimeType = DocumentsContract.Document.MIME_TYPE_DIR,
                grantReadPermission = holdsReadGrant
            )
            attempts += FolderOpenAttempt(
                action = Intent.ACTION_VIEW,
                uri = folderUriString,
                grantReadPermission = holdsReadGrant
            )
        }
        attempts += FolderOpenAttempt(action = DownloadManager.ACTION_VIEW_DOWNLOADS)
        return attempts
    }

    private fun FolderOpenAttempt.toIntent(parsedUri: Uri?, context: Context): Intent =
        Intent(action).apply {
            if (componentPackage != null && componentClass != null) {
                component = ComponentName(componentPackage, componentClass)
            }
            if (uri != null && parsedUri != null) {
                if (mimeType != null) {
                    setDataAndType(parsedUri, mimeType)
                } else {
                    data = parsedUri
                }
            }
            if (grantReadPermission) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

    private fun holdsReadUriPermission(context: Context, uri: Uri): Boolean =
        runCatching {
            context.checkUriPermission(
                uri,
                Process.myPid(),
                Process.myUid(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

    @Suppress("DEPRECATION")
    private fun ensurePrimaryDownloadDirectory(relativePath: String) {
        val downloadsDirName = Environment.DIRECTORY_DOWNLOADS
        val prefix = "$downloadsDirName/"
        if (!relativePath.startsWith(prefix)) return
        val subPath = relativePath.removePrefix(prefix)
        if (subPath.isEmpty() || subPath.split('/').any { it == ".." }) return
        val target = File(Environment.getExternalStoragePublicDirectory(downloadsDirName), subPath)
        if (!target.exists()) {
            runCatching { target.mkdirs() }
        }
    }

    private fun decodePercentEncoded(input: String): String? {
        val output = ByteArrayOutputStream(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '%') {
                if (i + 2 >= input.length) return null
                val hi = input[i + 1].digitToIntOrNull(16) ?: return null
                val lo = input[i + 2].digitToIntOrNull(16) ?: return null
                output.write((hi shl 4) or lo)
                i += 3
            } else {
                output.write(ch.toString().toByteArray(Charsets.UTF_8))
                i += 1
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
