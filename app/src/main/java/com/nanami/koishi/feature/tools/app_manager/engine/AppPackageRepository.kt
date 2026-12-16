package com.nanami.koishi.feature.tools.app_manager.engine

import android.content.ContentValues
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.drawable.toBitmap
import com.nanami.koishi.core.data.cache.TempImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class AppFilterType {
    USER,
    SYSTEM,
    ALL
}

enum class AppSortOrder {
    NAME,
    SIZE_DESC,
    LAST_UPDATE_DESC,
    FIRST_INSTALL_DESC
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isLaunchable: Boolean,
    val totalApkSizeBytes: Long,
    val baseApkPath: String,
    val splitApkPaths: List<String>,
    val targetSdk: Int,
    val minSdk: Int,
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long
) {
    val isSplitApk: Boolean
        get() = splitApkPaths.isNotEmpty()
}

@Immutable
data class AppDetailInfo(
    val summary: InstalledAppInfo,
    val sha1Signatures: List<String>,
    val sha256Signatures: List<String>,
    val requestedPermissions: List<String>
)

sealed interface ApkExportResult {
    data class SavedToDownloads(
        val fileName: String,
        val relativePath: String,
        val isSplitArchive: Boolean
    ) : ApkExportResult

    data class ReadyToShare(
        val file: File,
        val fileName: String,
        val mimeType: String
    ) : ApkExportResult
}

object AppPackageLogic {

    private const val BUFFER_SIZE = 64 * 1024
    private const val MAX_SEGMENT_LENGTH = 48

    fun filterAndSort(
        apps: List<InstalledAppInfo>,
        query: String,
        filterType: AppFilterType,
        sortOrder: AppSortOrder
    ): List<InstalledAppInfo> {
        val trimmedQuery = query.trim()
        val filtered = apps.asSequence()
            .filter { app ->
                when (filterType) {
                    AppFilterType.USER -> !app.isSystemApp
                    AppFilterType.SYSTEM -> app.isSystemApp
                    AppFilterType.ALL -> true
                }
            }
            .filter { app ->
                if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    app.appName.contains(trimmedQuery, ignoreCase = true) ||
                        app.packageName.contains(trimmedQuery, ignoreCase = true)
                }
            }

        val comparator = when (sortOrder) {
            AppSortOrder.NAME -> compareBy<InstalledAppInfo>(
                { it.appName.lowercase(Locale.ROOT) },
                { it.packageName }
            )

            AppSortOrder.SIZE_DESC -> compareByDescending<InstalledAppInfo> { it.totalApkSizeBytes }
                .thenBy { it.appName.lowercase(Locale.ROOT) }

            AppSortOrder.LAST_UPDATE_DESC -> compareByDescending<InstalledAppInfo> { it.lastUpdateTimeMs }
                .thenBy { it.appName.lowercase(Locale.ROOT) }

            AppSortOrder.FIRST_INSTALL_DESC -> compareByDescending<InstalledAppInfo> { it.firstInstallTimeMs }
                .thenBy { it.appName.lowercase(Locale.ROOT) }
        }

        return filtered.sortedWith(comparator).toList()
    }

    fun sanitizeFileNameSegment(raw: String, fallback: String = "app"): String {
        val cleaned = buildString(raw.length) {
            for (ch in raw.trim()) {
                when {
                    ch.isISOControl() -> Unit
                    ch in "\\/:*?\"<>|" -> append('_')
                    ch.isWhitespace() -> append('_')
                    else -> append(ch)
                }
            }
        }
            .replace(Regex("_+"), "_")
            .trim('_', '.')
            .take(MAX_SEGMENT_LENGTH)
            .trim('_', '.')

        return cleaned.ifBlank { fallback }
    }

    fun buildExportFileName(
        appName: String,
        versionName: String,
        packageName: String,
        isSplit: Boolean
    ): String {
        val fallbackName = sanitizeFileNameSegment(packageName, "app")
        val safeApp = sanitizeFileNameSegment(appName, fallbackName)
        val safeVersion = sanitizeFileNameSegment(versionName, "1.0")
        val suffix = if (isSplit) "_splits.zip" else ".apk"
        return "${safeApp}_${safeVersion}$suffix"
    }

    fun packageSplitApksToZip(
        baseApk: File,
        splitApks: List<File>,
        outputStream: OutputStream,
        onProgress: (Float) -> Unit = {}
    ) {
        val sourceEntries = buildList {
            add("base.apk" to baseApk)
            val usedNames = hashSetOf("base.apk")
            splitApks.forEachIndexed { index, splitFile ->
                val rawName = splitFile.name.takeIf { it.isNotBlank() } ?: "split_$index.apk"
                var entryName = rawName
                if (!usedNames.add(entryName)) {
                    val base = rawName.substringBeforeLast('.', rawName)
                    val ext = rawName.substringAfterLast('.', "")
                    var suffix = 1
                    do {
                        entryName = if (ext.isEmpty()) "${base}_$suffix" else "${base}_$suffix.$ext"
                        suffix += 1
                    } while (!usedNames.add(entryName))
                }
                add(entryName to splitFile)
            }
        }

        val totalBytes = sourceEntries.sumOf { (_, file) -> file.length().coerceAtLeast(1L) }.coerceAtLeast(1L)
        var writtenBytes = 0L
        val buffer = ByteArray(BUFFER_SIZE)

        ZipOutputStream(outputStream).use { zip ->
            zip.setLevel(Deflater.NO_COMPRESSION)
            sourceEntries.forEach { (entryName, file) ->
                zip.putNextEntry(ZipEntry(entryName))
                FileInputStream(file).use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        zip.write(buffer, 0, read)
                        writtenBytes += read
                        onProgress((writtenBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
                zip.closeEntry()
            }
        }
        onProgress(1f)
    }

    fun copyFileWithProgress(
        sourceFile: File,
        outputStream: OutputStream,
        onProgress: (Float) -> Unit = {}
    ) {
        val totalBytes = sourceFile.length().coerceAtLeast(1L)
        var copiedBytes = 0L
        val buffer = ByteArray(BUFFER_SIZE)
        FileInputStream(sourceFile).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                outputStream.write(buffer, 0, read)
                copiedBytes += read
                onProgress((copiedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
            }
        }
        outputStream.flush()
        onProgress(1f)
    }

    fun formatSignatureDigest(certBytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
        return digest.joinToString(":") { byte ->
            String.format(Locale.US, "%02X", byte.toInt() and 0xFF)
        }
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }
}

class AppPackageRepository(private val context: Context) {

    private val iconCache = LruCache<String, ImageBitmap>(ICON_CACHE_SIZE)

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = getInstalledPackagesCompat(pm)
        packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            val basePath = appInfo.sourceDir.orEmpty()
            val splitPaths = appInfo.splitSourceDirs?.filter { it.isNotBlank() } ?: emptyList()
            val totalSize = calculateTotalApkSize(basePath, splitPaths)
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: pkg.packageName
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val launchable = pm.getLaunchIntentForPackage(pkg.packageName) != null

            InstalledAppInfo(
                packageName = pkg.packageName,
                appName = label,
                versionName = pkg.versionName?.takeIf { it.isNotBlank() } ?: "-",
                versionCode = PackageInfoCompat.getLongVersionCode(pkg),
                isSystemApp = isSystem,
                isLaunchable = launchable,
                totalApkSizeBytes = totalSize,
                baseApkPath = basePath,
                splitApkPaths = splitPaths,
                targetSdk = appInfo.targetSdkVersion,
                minSdk = appInfo.minSdkVersion,
                firstInstallTimeMs = pkg.firstInstallTime,
                lastUpdateTimeMs = pkg.lastUpdateTime
            )
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX).asImageBitmap()
                iconCache.put(packageName, bitmap)
                bitmap
            }.getOrNull()
        }
    }

    suspend fun loadAppDetail(summary: InstalledAppInfo): AppDetailInfo = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val pkg = getPackageDetailCompat(pm, summary.packageName)
        val certs = extractSignatureBytes(pkg)
        val sha1List = certs.map { AppPackageLogic.formatSignatureDigest(it, "SHA-1") }.distinct()
        val sha256List = certs.map { AppPackageLogic.formatSignatureDigest(it, "SHA-256") }.distinct()
        val permissions = pkg?.requestedPermissions
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.sorted()
            ?: emptyList()

        AppDetailInfo(
            summary = summary,
            sha1Signatures = sha1List,
            sha256Signatures = sha256List,
            requestedPermissions = permissions
        )
    }

    suspend fun exportApkToDownloads(
        app: InstalledAppInfo,
        onProgress: (Float) -> Unit
    ): Result<ApkExportResult.SavedToDownloads> = withContext(Dispatchers.IO) {
        runCatching {
            val baseFile = File(app.baseApkPath)
            require(baseFile.exists() && baseFile.isFile) { "Base APK file unavailable" }
            val splitFiles = app.splitApkPaths.map(::File).filter { it.exists() && it.isFile }
            val isSplitArchive = splitFiles.isNotEmpty()
            val fileName = AppPackageLogic.buildExportFileName(
                appName = app.appName,
                versionName = app.versionName,
                packageName = app.packageName,
                isSplit = isSplitArchive
            )
            val mimeType = if (isSplitArchive) MIME_ZIP else MIME_APK

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                exportViaMediaStore(
                    fileName = fileName,
                    mimeType = mimeType,
                    baseFile = baseFile,
                    splitFiles = splitFiles,
                    onProgress = onProgress
                )
            } else {
                exportViaLegacyDownloads(
                    fileName = fileName,
                    baseFile = baseFile,
                    splitFiles = splitFiles,
                    onProgress = onProgress
                )
            }

            ApkExportResult.SavedToDownloads(
                fileName = fileName,
                relativePath = "$DOWNLOAD_RELATIVE_DIR/$fileName",
                isSplitArchive = isSplitArchive
            )
        }
    }

    suspend fun prepareApkForShare(
        app: InstalledAppInfo,
        onProgress: (Float) -> Unit
    ): Result<ApkExportResult.ReadyToShare> = withContext(Dispatchers.IO) {
        runCatching {
            val baseFile = File(app.baseApkPath)
            require(baseFile.exists() && baseFile.isFile) { "Base APK file unavailable" }
            val splitFiles = app.splitApkPaths.map(::File).filter { it.exists() && it.isFile }
            val isSplitArchive = splitFiles.isNotEmpty()
            val fileName = AppPackageLogic.buildExportFileName(
                appName = app.appName,
                versionName = app.versionName,
                packageName = app.packageName,
                isSplit = isSplitArchive
            )
            val shareDir = TempImageStore.sharedApksDir(context)
            val targetFile = File(shareDir, fileName)
            TempImageStore.pruneDirectory(shareDir, keepRecentCount = 1, exclude = targetFile)

            try {
                FileOutputStream(targetFile).use { out ->
                    writeApkPayload(baseFile, splitFiles, out, onProgress)
                }
            } catch (t: Throwable) {
                targetFile.delete()
                throw t
            }

            ApkExportResult.ReadyToShare(
                file = targetFile,
                fileName = fileName,
                mimeType = if (isSplitArchive) MIME_ZIP else MIME_APK
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun exportViaMediaStore(
        fileName: String,
        mimeType: String,
        baseFile: File,
        splitFiles: List<File>,
        onProgress: (Float) -> Unit
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, DOWNLOAD_RELATIVE_DIR)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create download destination")

        try {
            val stream = resolver.openOutputStream(uri)
                ?: error("Unable to open download output stream")
            stream.use { out ->
                writeApkPayload(baseFile, splitFiles, out, onProgress)
            }
            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, publishValues, null, null)
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }

    @Suppress("DEPRECATION")
    private fun exportViaLegacyDownloads(
        fileName: String,
        baseFile: File,
        splitFiles: List<File>,
        onProgress: (Float) -> Unit
    ) {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Koishi/APK"
        )
        if (!dir.exists() && !dir.mkdirs()) {
            error("Unable to create download directory")
        }
        val target = uniqueFile(dir, fileName)
        try {
            FileOutputStream(target).use { out ->
                writeApkPayload(baseFile, splitFiles, out, onProgress)
            }
        } catch (t: Throwable) {
            target.delete()
            throw t
        }
    }

    private fun writeApkPayload(
        baseFile: File,
        splitFiles: List<File>,
        outputStream: OutputStream,
        onProgress: (Float) -> Unit
    ) {
        if (splitFiles.isEmpty()) {
            AppPackageLogic.copyFileWithProgress(baseFile, outputStream, onProgress)
        } else {
            AppPackageLogic.packageSplitApksToZip(baseFile, splitFiles, outputStream, onProgress)
        }
    }

    private fun uniqueFile(directory: File, displayName: String): File {
        val baseName = displayName.substringBeforeLast('.', displayName)
        val extension = displayName.substringAfterLast('.', "")
        var candidate = File(directory, displayName)
        var index = 1
        while (candidate.exists()) {
            val nextName = if (extension.isEmpty()) {
                "$baseName ($index)"
            } else {
                "$baseName ($index).$extension"
            }
            candidate = File(directory, nextName)
            index += 1
        }
        return candidate
    }

    private fun calculateTotalApkSize(basePath: String, splitPaths: List<String>): Long {
        var total = 0L
        if (basePath.isNotBlank()) {
            total += File(basePath).length().coerceAtLeast(0L)
        }
        splitPaths.forEach { path ->
            total += File(path).length().coerceAtLeast(0L)
        }
        return total
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackagesCompat(pm: PackageManager): List<PackageInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
        } else {
            pm.getInstalledPackages(0)
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageDetailCompat(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES.toLong() or
                    PackageManager.GET_PERMISSIONS.toLong()
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_PERMISSIONS
                )
            } else {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES or PackageManager.GET_PERMISSIONS
                )
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractSignatureBytes(pkg: PackageInfo?): List<ByteArray> {
        if (pkg == null) return emptyList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkg.signingInfo ?: return emptyList()
            val signatures = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            return signatures?.map { it.toByteArray() } ?: emptyList()
        }
        return pkg.signatures?.map { it.toByteArray() } ?: emptyList()
    }

    companion object {
        private const val ICON_CACHE_SIZE = 120
        private const val ICON_SIZE_PX = 96
        private const val DOWNLOAD_RELATIVE_DIR = "Download/Koishi/APK"
        private const val MIME_APK = "application/vnd.android.package-archive"
        private const val MIME_ZIP = "application/zip"
    }
}
