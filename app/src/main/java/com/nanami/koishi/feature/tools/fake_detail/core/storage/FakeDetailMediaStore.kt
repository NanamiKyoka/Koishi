package com.nanami.koishi.feature.tools.fake_detail.core.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.nanami.koishi.core.image.io.ImageIoUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class FakeDetailMediaStore(
    private val context: Context,
) {
    private val mediaDir: File
        get() = File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    suspend fun importUri(uri: Uri, maxDimension: Int = 1280, preserveAlpha: Boolean = true): Pair<String, Bitmap>? =
        withContext(Dispatchers.IO) {
            val bitmap = ImageIoUtil.decodeBitmap(context, uri, maxDimension) ?: return@withContext null
            val id = "fdm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val ext = if (preserveAlpha) "png" else "jpg"
            val file = File(mediaDir, "$id.$ext")
            val format = if (preserveAlpha) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val quality = if (preserveAlpha) 100 else 92
            val written = runCatching {
                FileOutputStream(file).use { out -> bitmap.compress(format, quality, out) }
            }.getOrDefault(false)
            if (!written) {
                file.delete()
                return@withContext null
            }
            id to bitmap
        }

    suspend fun loadBitmaps(ids: Collection<String>): Map<String, Bitmap> = withContext(Dispatchers.IO) {
        val result = LinkedHashMap<String, Bitmap>()
        ids.distinct().forEach { id ->
            val file = findFile(id) ?: return@forEach
            val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (bmp != null) {
                result[id] = bmp
            }
        }
        result
    }

    suspend fun pruneUnreferenced(referencedIds: Set<String>) = withContext(Dispatchers.IO) {
        val dir = mediaDir
        dir.listFiles()?.forEach { file ->
            val id = file.nameWithoutExtension
            if (id !in referencedIds) {
                file.delete()
            }
        }
    }

    private fun findFile(id: String): File? {
        val png = File(mediaDir, "$id.png")
        if (png.exists()) return png
        val jpg = File(mediaDir, "$id.jpg")
        if (jpg.exists()) return jpg
        return null
    }

    companion object {
        private const val DIR_NAME = "fake_detail_media"
    }
}
