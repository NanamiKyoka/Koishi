package com.nanami.koishi.core.data.cache

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TempCacheCleanupTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun purgeAllIn_clearsTempImagesAndShareDirsOnly() {
        val cacheDir = tempFolder.newFolder("cache")
        val tempImg = writeBytes(File(cacheDir, "${TempImageStore.DIR_NAME}/a.png"), 128)
        val sharedPdf = writeBytes(File(cacheDir, "${TempImageStore.SHARED_PDFS_DIR_NAME}/doc.pdf"), 256)
        val sharedApk = writeBytes(File(cacheDir, "${TempImageStore.SHARED_APKS_DIR_NAME}/app.apk"), 512)
        val updateApk = writeBytes(File(cacheDir, "updates/update.apk"), 1024)

        TempImageStore.purgeAllIn(cacheDir)

        assertFalse(tempImg.exists())
        assertFalse(sharedPdf.exists())
        assertFalse(sharedApk.exists())
        assertTrue(updateApk.exists())
    }

    @Test
    fun purgeOlderThanIn_removesExpiredFilesAcrossAllManagedDirs() {
        val cacheDir = tempFolder.newFolder("cache_age")
        val now = 10_000_000L
        val maxAge = 30 * 60 * 1000L

        val oldImg = writeBytes(File(cacheDir, "${TempImageStore.DIR_NAME}/old.png"), 10)
            .apply { setLastModified(now - maxAge - 1_000L) }
        val freshImg = writeBytes(File(cacheDir, "${TempImageStore.DIR_NAME}/fresh.png"), 10)
            .apply { setLastModified(now - 1_000L) }

        val oldPdf = writeBytes(File(cacheDir, "${TempImageStore.SHARED_PDFS_DIR_NAME}/old.pdf"), 10)
            .apply { setLastModified(now - maxAge - 5_000L) }
        val freshPdf = writeBytes(File(cacheDir, "${TempImageStore.SHARED_PDFS_DIR_NAME}/fresh.pdf"), 10)
            .apply { setLastModified(now - 5_000L) }

        val oldApk = writeBytes(File(cacheDir, "${TempImageStore.SHARED_APKS_DIR_NAME}/old.apk"), 10)
            .apply { setLastModified(now - maxAge - 5_000L) }
        val freshApk = writeBytes(File(cacheDir, "${TempImageStore.SHARED_APKS_DIR_NAME}/fresh.apk"), 10)
            .apply { setLastModified(now - 5_000L) }

        TempImageStore.purgeOlderThanIn(cacheDir, maxAgeMillis = maxAge, nowMillis = now)

        assertFalse(oldImg.exists())
        assertTrue(freshImg.exists())
        assertFalse(oldPdf.exists())
        assertTrue(freshPdf.exists())
        assertFalse(oldApk.exists())
        assertTrue(freshApk.exists())
    }

    @Test
    fun pruneDirectory_keepsMostRecentCopyAndExcludesTarget() {
        val dir = tempFolder.newFolder("shared_apks")
        val oldest = writeBytes(File(dir, "oldest.apk"), 10).apply { setLastModified(1_000L) }
        val middle = writeBytes(File(dir, "middle.apk"), 10).apply { setLastModified(2_000L) }
        val latest = writeBytes(File(dir, "latest.apk"), 10).apply { setLastModified(3_000L) }
        val nextTarget = File(dir, "next.apk")

        TempImageStore.pruneDirectory(dir, keepRecentCount = 1, exclude = nextTarget)

        assertFalse(oldest.exists())
        assertFalse(middle.exists())
        assertTrue(latest.exists())
    }

    @Test
    fun clearCacheIn_excludesUpdatesDirFromFreedBytes() {
        val cacheDir = tempFolder.newFolder("storage_cache")
        val updateFile = writeBytes(File(cacheDir, "updates/release.apk"), 4_000)
        val tempFile = writeBytes(File(cacheDir, "${TempImageStore.DIR_NAME}/img.png"), 1_200)
        val pdfFile = writeBytes(File(cacheDir, "${TempImageStore.SHARED_PDFS_DIR_NAME}/out.pdf"), 800)
        val strayFile = writeBytes(File(cacheDir, "misc.tmp"), 300)

        val freed = StorageUsage.clearCacheIn(cacheDir)

        assertEquals(2_300L, freed)
        assertTrue(updateFile.exists())
        assertFalse(tempFile.exists())
        assertFalse(pdfFile.exists())
        assertFalse(strayFile.exists())
    }

    private fun writeBytes(file: File, size: Int): File {
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(size) { 1 })
        return file
    }
}
