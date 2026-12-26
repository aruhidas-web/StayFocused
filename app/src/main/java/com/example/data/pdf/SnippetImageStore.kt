package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Stores high-resolution cropped PDF image snippets in app-private storage
 * and caches decoded Compose [ImageBitmap] instances for smooth 60fps canvas rendering.
 */
class SnippetImageStore(private val context: Context) {

    private val snipsDir: File
        get() = File(context.filesDir, "snips").apply { if (!exists()) mkdirs() }

    private val cache = object : LruCache<String, CachedSnippetImage>(16 * 1024) {
        override fun sizeOf(key: String, value: CachedSnippetImage): Int {
            return (value.bitmap.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private data class CachedSnippetImage(
        val bitmap: Bitmap,
        val imageBitmap: ImageBitmap
    )

    suspend fun saveBitmap(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(snipsDir, "snip_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    "Failed to compress captured snippet bitmap"
                }
            }
            val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
            copy.prepareToDraw()
            cache.put(file.absolutePath, CachedSnippetImage(copy, copy.asImageBitmap()))
            file.absolutePath
        }
    }

    fun getCachedImageBitmap(path: String): ImageBitmap? {
        val entry = cache.get(path) ?: return null
        if (entry.bitmap.isRecycled) {
            cache.remove(path)
            return null
        }
        return entry.imageBitmap
    }

    fun loadImageBitmapSync(path: String): ImageBitmap? {
        getCachedImageBitmap(path)?.let { return it }
        val file = File(path)
        if (!file.exists()) return null
        val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        decoded.prepareToDraw()
        val img = decoded.asImageBitmap()
        cache.put(path, CachedSnippetImage(decoded, img))
        return img
    }

    suspend fun loadImageBitmap(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        loadImageBitmapSync(path)
    }

    fun deleteFileIfUnreferenced(path: String, remainingReferenceCount: Int) {
        if (remainingReferenceCount > 0) return
        cache.remove(path)
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == "snips") {
                file.delete()
            }
        }
    }
}
