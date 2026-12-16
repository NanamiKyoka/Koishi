package com.nanami.koishi.core.data.cache

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 一次性图片等临时资源的统一落盘位置，固定在 cacheDir/temp_images 内，
 * 与 filesDir 下的长效数据完全隔离，可被系统缓存回收机制清理。
 */
object TempImageStore {

    const val DIR_NAME = "temp_images"
    const val SHARED_PDFS_DIR_NAME = "shared_pdfs"
    const val SHARED_APKS_DIR_NAME = "shared_apks"

    private const val LEGACY_COIL_DIR_NAME = "image_cache"
    private val MANAGED_DIR_NAMES = listOf(DIR_NAME, SHARED_PDFS_DIR_NAME, SHARED_APKS_DIR_NAME)

    fun root(context: Context): File = ensureDir(context.cacheDir, DIR_NAME)

    fun sharedPdfsDir(context: Context): File = ensureDir(context.cacheDir, SHARED_PDFS_DIR_NAME)

    fun sharedApksDir(context: Context): File = ensureDir(context.cacheDir, SHARED_APKS_DIR_NAME)

    fun newFile(context: Context, prefix: String, extension: String): File =
        File(root(context), "${prefix}_${System.currentTimeMillis()}.$extension")

    fun pruneDirectory(
        dir: File,
        keepRecentCount: Int = 1,
        exclude: File? = null
    ) {
        if (!dir.exists() || !dir.isDirectory) return
        val excludedName = exclude?.name
        val candidates = dir.listFiles()
            ?.filter { excludedName == null || it.name != excludedName }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        candidates.drop(keepRecentCount.coerceAtLeast(0))
            .forEach { it.deleteRecursively() }
    }

    suspend fun purgeAll(context: Context) = withContext(Dispatchers.IO) {
        purgeAllIn(context.cacheDir)
    }

    suspend fun purgeOlderThan(context: Context, maxAgeMillis: Long) = withContext(Dispatchers.IO) {
        purgeOlderThanIn(context.cacheDir, maxAgeMillis)
    }

    suspend fun purgeLegacyDirs(context: Context) = withContext(Dispatchers.IO) {
        val legacy = File(context.cacheDir, LEGACY_COIL_DIR_NAME)
        if (legacy.exists()) legacy.deleteRecursively()
    }

    internal fun purgeAllIn(cacheDir: File?) {
        if (cacheDir == null || !cacheDir.exists()) return
        MANAGED_DIR_NAMES.forEach { dirName ->
            val dir = File(cacheDir, dirName)
            if (dir.exists()) dir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    internal fun purgeOlderThanIn(
        cacheDir: File?,
        maxAgeMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (cacheDir == null || !cacheDir.exists()) return
        val threshold = nowMillis - maxAgeMillis
        MANAGED_DIR_NAMES.forEach { dirName ->
            val dir = File(cacheDir, dirName)
            if (!dir.exists()) return@forEach
            dir.listFiles()?.forEach { file ->
                if (file.lastModified() < threshold) file.deleteRecursively()
            }
        }
    }

    private fun ensureDir(cacheDir: File, name: String): File =
        File(cacheDir, name).apply { if (!exists()) mkdirs() }
}
