package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.rendering.PDFRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

data class PdfMetadata(
    val title: String,
    val pageCount: Int,
    val defaultPageColorArgb: Int = Color.WHITE,
    val firstPageWidthPt: Float = 612f,
    val firstPageHeightPt: Float = 792f
)

data class RenderedPdfPage(
    val bitmap: Bitmap,
    val imageBitmap: ImageBitmap,
    val pageCount: Int,
    val aspectRatio: Float,
    val widthPt: Float,
    val heightPt: Float,
    val backgroundColorArgb: Int
)

/**
 * Thread-safe, hybrid PDF renderer.
 * Uses native PdfRenderer for unmodified PDFs and PDFBox PDFRenderer with AnnotationFilter
 * when the PDF already contains Book Reader sidecar annotations (preventing double-rendering).
 */
class PdfDocumentManager(private val context: Context) {

    private val renderMutex = Mutex()
    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 4L).toInt().coerceIn(20 * 1024, 80 * 1024)
    private val bitmapCache = object : LruCache<String, CachedPage>(maxCacheKb) {
        override fun sizeOf(key: String, value: CachedPage): Int {
            return value.bitmap.byteCount / 1024
        }
    }

    private data class CachedPage(
        val bitmap: Bitmap,
        val imageBitmap: ImageBitmap,
        val pageCount: Int,
        val aspectRatio: Float,
        val widthPt: Float,
        val heightPt: Float,
        val backgroundColorArgb: Int
    )

    private class NativeSession(
        val uriString: String,
        val pfd: ParcelFileDescriptor,
        val renderer: PdfRenderer
    ) {
        fun closeQuietly() {
            runCatching { renderer.close() }
            runCatching { pfd.close() }
        }
    }

    private class PdfBoxSession(
        val uriString: String,
        val document: PDDocument,
        val renderer: PDFRenderer
    ) {
        fun closeQuietly() {
            runCatching { document.close() }
        }
    }

    private var activeNativeSession: NativeSession? = null
    private var activePdfBoxSession: PdfBoxSession? = null

    private fun getOrOpenNativeSession(uriString: String, uri: Uri): NativeSession {
        val current = activeNativeSession
        if (current != null && current.uriString == uriString) {
            return current
        }
        current?.closeQuietly()
        activeNativeSession = null
        val pfd = openReadOnlyDescriptor(uri)
        val renderer = try {
            PdfRenderer(pfd)
        } catch (t: Throwable) {
            runCatching { pfd.close() }
            throw t
        }
        return NativeSession(uriString, pfd, renderer).also { activeNativeSession = it }
    }

    private fun getOrOpenPdfBoxSession(uriString: String, uri: Uri): PdfBoxSession {
        val current = activePdfBoxSession
        if (current != null && current.uriString == uriString) {
            return current
        }
        current?.closeQuietly()
        activePdfBoxSession = null
        PdfBoxRuntime.ensureInitialized(context)
        val doc = openInputStream(uri).use { input -> PDDocument.load(input) }
        val renderer = PDFRenderer(doc).apply {
            setAnnotationsFilter { ann ->
                !ann.annotationName.orEmpty().startsWith(PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX)
            }
        }
        return PdfBoxSession(uriString, doc, renderer).also { activePdfBoxSession = it }
    }

    private fun closeAllSessionsLocked() {
        activeNativeSession?.closeQuietly()
        activeNativeSession = null
        activePdfBoxSession?.closeQuietly()
        activePdfBoxSession = null
    }

    suspend fun inspectMetadata(uriString: String): Result<PdfMetadata> = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            runCatching {
                val uri = Uri.parse(uriString)
                val session = getOrOpenNativeSession(uriString, uri)
                val renderer = session.renderer
                val title = resolveDisplayName(uri)
                val count = renderer.pageCount
                var defaultColor = Color.WHITE
                var widthPt = 612f
                var heightPt = 792f
                if (count > 0) {
                    renderer.openPage(0).use { firstPage ->
                        widthPt = firstPage.width.toFloat().coerceAtLeast(100f)
                        heightPt = firstPage.height.toFloat().coerceAtLeast(100f)
                        val aspect = (widthPt / heightPt).coerceIn(0.4f, 2.2f)
                        val thumbW = 140
                        val thumbH = (thumbW / aspect).toInt().coerceAtLeast(1)
                        val thumb = Bitmap.createBitmap(thumbW, thumbH, Bitmap.Config.ARGB_8888)
                        try {
                            Canvas(thumb).drawColor(Color.WHITE)
                            firstPage.render(thumb, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            defaultColor = sampleEdgeBackgroundColor(thumb)
                        } finally {
                            thumb.recycle()
                        }
                    }
                }
                PdfMetadata(
                    title = title,
                    pageCount = count,
                    defaultPageColorArgb = defaultColor,
                    firstPageWidthPt = widthPt,
                    firstPageHeightPt = heightPt
                )
            }
        }
    }

    fun getCachedPage(
        uriString: String,
        pageIndex: Int,
        targetWidthPx: Int = 1240,
        filterSidecarAnnotations: Boolean = false,
        rotationDegrees: Int = 0
    ): RenderedPdfPage? {
        val clampedWidth = targetWidthPx.coerceIn(720, 1280)
        val normRot = normalizeRotation(rotationDegrees)
        val cacheKey = "$uriString|$pageIndex|$clampedWidth|$filterSidecarAnnotations|$normRot"
        val cached = bitmapCache.get(cacheKey) ?: return null
        if (cached.bitmap.isRecycled) return null
        return RenderedPdfPage(
            bitmap = cached.bitmap,
            imageBitmap = cached.imageBitmap,
            pageCount = cached.pageCount,
            aspectRatio = cached.aspectRatio,
            widthPt = cached.widthPt,
            heightPt = cached.heightPt,
            backgroundColorArgb = cached.backgroundColorArgb
        )
    }

    suspend fun renderPage(
        uriString: String,
        pageIndex: Int,
        targetWidthPx: Int = 1240,
        filterSidecarAnnotations: Boolean = false,
        rotationDegrees: Int = 0,
        detectBackgroundColor: Boolean = false
    ): Result<RenderedPdfPage> = withContext(Dispatchers.IO) {
        val clampedWidth = targetWidthPx.coerceIn(720, 1280)
        val normRot = normalizeRotation(rotationDegrees)
        val cacheKey = "$uriString|$pageIndex|$clampedWidth|$filterSidecarAnnotations|$normRot"
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.bitmap.isRecycled) {
                return@withContext Result.success(
                    RenderedPdfPage(
                        bitmap = cached.bitmap,
                        imageBitmap = cached.imageBitmap,
                        pageCount = cached.pageCount,
                        aspectRatio = cached.aspectRatio,
                        widthPt = cached.widthPt,
                        heightPt = cached.heightPt,
                        backgroundColorArgb = cached.backgroundColorArgb
                    )
                )
            }
        }

        currentCoroutineContext().ensureActive()

        renderMutex.withLock {
            currentCoroutineContext().ensureActive()
            bitmapCache.get(cacheKey)?.let { cached ->
                if (!cached.bitmap.isRecycled) {
                    return@withLock Result.success(
                        RenderedPdfPage(
                            bitmap = cached.bitmap,
                            imageBitmap = cached.imageBitmap,
                            pageCount = cached.pageCount,
                            aspectRatio = cached.aspectRatio,
                            widthPt = cached.widthPt,
                            heightPt = cached.heightPt,
                            backgroundColorArgb = cached.backgroundColorArgb
                        )
                    )
                }
            }

            runCatching {
                val uri = Uri.parse(uriString)
                val rendered = try {
                    if (filterSidecarAnnotations) {
                        renderWithPdfBoxFiltered(uriString, uri, pageIndex, clampedWidth, normRot, detectBackgroundColor)
                    } else {
                        renderWithNativePdfRenderer(uriString, uri, pageIndex, clampedWidth, normRot, detectBackgroundColor)
                    }
                } catch (firstErr: Throwable) {
                    // Reset possibly stale session and retry once cleanly
                    closeAllSessionsLocked()
                    if (filterSidecarAnnotations) {
                        renderWithPdfBoxFiltered(uriString, uri, pageIndex, clampedWidth, normRot, detectBackgroundColor)
                    } else {
                        renderWithNativePdfRenderer(uriString, uri, pageIndex, clampedWidth, normRot, detectBackgroundColor)
                    }
                }
                bitmapCache.put(
                    cacheKey,
                    CachedPage(
                        bitmap = rendered.bitmap,
                        imageBitmap = rendered.imageBitmap,
                        pageCount = rendered.pageCount,
                        aspectRatio = rendered.aspectRatio,
                        widthPt = rendered.widthPt,
                        heightPt = rendered.heightPt,
                        backgroundColorArgb = rendered.backgroundColorArgb
                    )
                )
                rendered
            }
        }
    }

    /**
     * Renders the requested PDF page at high resolution and crops the exact normalized display
     * rectangle using an offscreen Android Canvas so pasted snippets stay sharp when scaled.
     */
    suspend fun cropHighResRegion(
        uriString: String,
        pageIndex: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
        filterSidecarAnnotations: Boolean = false,
        rotationDegrees: Int = 0,
        highResWidthPx: Int = 1600
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        val safeLeft = min(normLeft, normRight).coerceIn(0f, 1f)
        val safeTop = min(normTop, normBottom).coerceIn(0f, 1f)
        val safeRight = max(normLeft, normRight).coerceIn(0f, 1f)
        val safeBottom = max(normTop, normBottom).coerceIn(0f, 1f)
        val normRot = normalizeRotation(rotationDegrees)

        // Fast path: reuse an already-cached rendered page bitmap when the cropped
        // region already has crisp pixel density, avoiding PDF re-render stalls & GC pauses.
        val keyPrefix = "$uriString|$pageIndex|"
        val keySuffix = "|$filterSidecarAnnotations|$normRot"
        val cachedEntry = bitmapCache.snapshot().entries
            .firstOrNull { (k, v) ->
                k.startsWith(keyPrefix) && k.endsWith(keySuffix) && !v.bitmap.isRecycled
            }?.value
        if (cachedEntry != null) {
            val estCropW = ((safeRight - safeLeft) * cachedEntry.bitmap.width).toInt()
            val estCropH = ((safeBottom - safeTop) * cachedEntry.bitmap.height).toInt()
            if (estCropW >= 240 && estCropH >= 120) {
                val fastCrop = runCatching {
                    cropBitmapWithOffscreenCanvas(
                        source = cachedEntry.bitmap,
                        normLeft = safeLeft,
                        normTop = safeTop,
                        normRight = safeRight,
                        normBottom = safeBottom
                    )
                }
                if (fastCrop.isSuccess) return@withContext fastCrop
            }
        }

        // High-res fallback for very small detail crops — release renderMutex immediately
        // after rendering so adjacent page scroll prefetches are never stalled.
        val renderedPage = renderMutex.withLock {
            runCatching {
                val uri = Uri.parse(uriString)
                val targetW = highResWidthPx.coerceIn(1080, 1600)
                try {
                    if (filterSidecarAnnotations) {
                        renderWithPdfBoxFiltered(uriString, uri, pageIndex, targetW, normRot, false)
                    } else {
                        renderWithNativePdfRenderer(uriString, uri, pageIndex, targetW, normRot, false)
                    }
                } catch (_: Throwable) {
                    closeAllSessionsLocked()
                    if (filterSidecarAnnotations) {
                        renderWithPdfBoxFiltered(uriString, uri, pageIndex, targetW, normRot, false)
                    } else {
                        renderWithNativePdfRenderer(uriString, uri, pageIndex, targetW, normRot, false)
                    }
                }
            }
        }

        renderedPage.mapCatching { fullPage ->
            try {
                cropBitmapWithOffscreenCanvas(
                    source = fullPage.bitmap,
                    normLeft = safeLeft,
                    normTop = safeTop,
                    normRight = safeRight,
                    normBottom = safeBottom
                )
            } finally {
                fullPage.bitmap.recycle()
            }
        }
    }

    private fun renderWithNativePdfRenderer(
        uriString: String,
        uri: Uri,
        pageIndex: Int,
        targetWidthPx: Int,
        rotationDegrees: Int,
        detectBackgroundColor: Boolean
    ): RenderedPdfPage {
        val renderer = getOrOpenNativeSession(uriString, uri).renderer
        val totalPages = renderer.pageCount
        require(totalPages > 0) { "PDF has no pages" }
        val safeIndex = pageIndex.coerceIn(0, totalPages - 1)
        renderer.openPage(safeIndex).use { page ->
            val widthPt = page.width.toFloat().coerceAtLeast(100f)
            val heightPt = page.height.toFloat().coerceAtLeast(100f)
            val baseAspect = widthPt / heightPt
            val isQuarterTurn = rotationDegrees == 90 || rotationDegrees == 270
            val displayAspect = if (isQuarterTurn) heightPt / widthPt else baseAspect
            val destWidth = targetWidthPx
            val destHeight = (destWidth / displayAspect).toInt().coerceAtLeast(1)

            val finalBitmap = Bitmap.createBitmap(destWidth, destHeight, Bitmap.Config.ARGB_8888)
            Canvas(finalBitmap).drawColor(Color.WHITE)

            val transform = if (rotationDegrees == 0) {
                null
            } else {
                val scale = if (isQuarterTurn) {
                    destWidth.toFloat() / heightPt
                } else {
                    destWidth.toFloat() / widthPt
                }
                Matrix().apply {
                    postScale(scale, scale)
                    postRotate(rotationDegrees.toFloat())
                    when (rotationDegrees) {
                        90 -> postTranslate(destWidth.toFloat(), 0f)
                        180 -> postTranslate(destWidth.toFloat(), destHeight.toFloat())
                        270 -> postTranslate(0f, destHeight.toFloat())
                    }
                }
            }

            page.render(finalBitmap, null, transform, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val bgColor = if (detectBackgroundColor) sampleEdgeBackgroundColor(finalBitmap) else Color.WHITE
            finalBitmap.prepareToDraw()
            return RenderedPdfPage(
                bitmap = finalBitmap,
                imageBitmap = finalBitmap.asImageBitmap(),
                pageCount = totalPages,
                aspectRatio = displayAspect,
                widthPt = widthPt,
                heightPt = heightPt,
                backgroundColorArgb = bgColor
            )
        }
    }

    private fun renderWithPdfBoxFiltered(
        uriString: String,
        uri: Uri,
        pageIndex: Int,
        targetWidthPx: Int,
        rotationDegrees: Int,
        detectBackgroundColor: Boolean
    ): RenderedPdfPage {
        val session = getOrOpenPdfBoxSession(uriString, uri)
        val document = session.document
        val totalPages = document.numberOfPages
        require(totalPages > 0) { "PDF has no pages" }
        val safeIndex = pageIndex.coerceIn(0, totalPages - 1)
        val page = document.getPage(safeIndex)
        val box = page.cropBox ?: page.mediaBox
        val rot = ((page.rotation % 360) + 360) % 360
        val visualW = (if (rot == 90 || rot == 270) box.height else box.width).coerceAtLeast(100f)
        val visualH = (if (rot == 90 || rot == 270) box.width else box.height).coerceAtLeast(100f)
        val baseAspect = visualW / visualH
        val scale = (targetWidthPx.toFloat() / visualW).coerceIn(0.5f, 3.0f)

        val rawBitmap = session.renderer.renderImage(safeIndex, scale)
        val bgColor = if (detectBackgroundColor) sampleEdgeBackgroundColor(rawBitmap) else Color.WHITE
        val finalBitmap = if (rotationDegrees != 0) {
            rotateBitmap(rawBitmap, rotationDegrees).also { rawBitmap.recycle() }
        } else {
            rawBitmap
        }
        finalBitmap.prepareToDraw()
        val displayAspect = if (rotationDegrees == 90 || rotationDegrees == 270) {
            visualH / visualW
        } else {
            baseAspect
        }
        return RenderedPdfPage(
            bitmap = finalBitmap,
            imageBitmap = finalBitmap.asImageBitmap(),
            pageCount = totalPages,
            aspectRatio = displayAspect,
            widthPt = visualW,
            heightPt = visualH,
            backgroundColorArgb = bgColor
        )
    }

    private fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun normalizeRotation(deg: Int): Int {
        val mod = ((deg % 360) + 360) % 360
        return when {
            mod < 45 || mod >= 315 -> 0
            mod < 135 -> 90
            mod < 225 -> 180
            else -> 270
        }
    }

    fun evictBook(uriString: String) {
        val snapshot = bitmapCache.snapshot()
        snapshot.keys.filter { it.startsWith("$uriString|") }.forEach { key ->
            bitmapCache.remove(key)
        }
        if (activeNativeSession?.uriString == uriString) {
            activeNativeSession?.closeQuietly()
            activeNativeSession = null
        }
        if (activePdfBoxSession?.uriString == uriString) {
            activePdfBoxSession?.closeQuietly()
            activePdfBoxSession = null
        }
    }

    private fun openReadOnlyDescriptor(uri: Uri): ParcelFileDescriptor {
        return when (uri.scheme) {
            "file" -> {
                val path = uri.path ?: throw FileNotFoundException("Empty file path")
                val file = File(path)
                if (!file.exists()) throw FileNotFoundException("PDF file not found")
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            }
            else -> {
                context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw FileNotFoundException("Unable to open PDF stream")
            }
        }
    }

    private fun openInputStream(uri: Uri): InputStream {
        return when (uri.scheme) {
            "file" -> {
                val path = uri.path ?: throw FileNotFoundException("Empty file path")
                FileInputStream(File(path))
            }
            else -> {
                context.contentResolver.openInputStream(uri)
                    ?: throw FileNotFoundException("Unable to open PDF input stream")
            }
        }
    }

    fun resolveDisplayName(uri: Uri): String {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val raw = cursor.getString(idx)
                        if (!raw.isNullOrBlank()) {
                            return raw.removeSuffix(".pdf").removeSuffix(".PDF")
                        }
                    }
                }
            }
        }
        val segment = uri.lastPathSegment?.substringAfterLast('/') ?: "Untitled PDF"
        return segment.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Untitled PDF" }
    }

    companion object {
        /**
         * Samples outer margin pixels of a rendered raw PDF page bitmap to detect the uploaded
         * book's true background page color (white, cream, pastel, dark, etc.) using quantized
         * mode clustering so text/headers in margins do not skew the result.
         */
        fun sampleEdgeBackgroundColor(bitmap: Bitmap): Int {
            val w = bitmap.width
            val h = bitmap.height
            if (w < 8 || h < 8) return Color.WHITE

            class Bucket(var count: Int = 0, var sumR: Long = 0, var sumG: Long = 0, var sumB: Long = 0)
            val buckets = HashMap<Int, Bucket>()

            fun recordPixel(x: Int, y: Int) {
                val px = bitmap.getPixel(x.coerceIn(0, w - 1), y.coerceIn(0, h - 1))
                val a = Color.alpha(px)
                if (a < 200) return
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
                val bucket = buckets.getOrPut(key) { Bucket() }
                bucket.count++
                bucket.sumR += r
                bucket.sumG += g
                bucket.sumB += b
            }

            val marginX = max(2, (w * 0.025f).toInt())
            val marginY = max(2, (h * 0.025f).toInt())
            val stepX = max(1, w / 28)
            val stepY = max(1, h / 28)

            val topYs = intArrayOf(min(h - 1, marginY / 2), min(h - 1, marginY))
            val bottomYs = intArrayOf(max(0, h - 1 - marginY / 2), max(0, h - 1 - marginY))
            val leftXs = intArrayOf(min(w - 1, marginX / 2), min(w - 1, marginX))
            val rightXs = intArrayOf(max(0, w - 1 - marginX / 2), max(0, w - 1 - marginX))

            var x = marginX
            while (x < w - marginX) {
                topYs.forEach { y -> recordPixel(x, y) }
                bottomYs.forEach { y -> recordPixel(x, y) }
                x += stepX
            }

            var y = marginY
            while (y < h - marginY) {
                leftXs.forEach { lx -> recordPixel(lx, y) }
                rightXs.forEach { rx -> recordPixel(rx, y) }
                y += stepY
            }

            val best = buckets.values.maxByOrNull { it.count } ?: return Color.WHITE
            if (best.count == 0) return Color.WHITE
            val avgR = (best.sumR / best.count).toInt().coerceIn(0, 255)
            val avgG = (best.sumG / best.count).toInt().coerceIn(0, 255)
            val avgB = (best.sumB / best.count).toInt().coerceIn(0, 255)
            return Color.rgb(avgR, avgG, avgB)
        }

        /**
         * Crops a normalized [0..1] rectangular region from a high-resolution rendered page bitmap
         * using an offscreen Android Canvas with bilinear filtering.
         */
        fun cropBitmapWithOffscreenCanvas(
            source: Bitmap,
            normLeft: Float,
            normTop: Float,
            normRight: Float,
            normBottom: Float
        ): Bitmap {
            val w = source.width.coerceAtLeast(1)
            val h = source.height.coerceAtLeast(1)
            val x0 = (min(normLeft, normRight).coerceIn(0f, 1f) * w).toInt().coerceIn(0, max(0, w - 1))
            val y0 = (min(normTop, normBottom).coerceIn(0f, 1f) * h).toInt().coerceIn(0, max(0, h - 1))
            val x1 = (max(normLeft, normRight).coerceIn(0f, 1f) * w).toInt().coerceIn(x0 + 1, w)
            val y1 = (max(normTop, normBottom).coerceIn(0f, 1f) * h).toInt().coerceIn(y0 + 1, h)
            val cropW = (x1 - x0).coerceAtLeast(4)
            val cropH = (y1 - y0).coerceAtLeast(4)
            val srcRight = (x0 + cropW).coerceAtMost(w)
            val srcBottom = (y0 + cropH).coerceAtMost(h)
            val actualW = (srcRight - x0).coerceAtLeast(1)
            val actualH = (srcBottom - y0).coerceAtLeast(1)
            if (actualW == cropW && actualH == cropH) {
                return Bitmap.createBitmap(source, x0, y0, actualW, actualH)
            }
            val srcRect = Rect(x0, y0, srcRight, srcBottom)
            val destRect = Rect(0, 0, cropW, cropH)
            val dest = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(dest)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, srcRect, destRect, paint)
            return dest
        }
    }
}
