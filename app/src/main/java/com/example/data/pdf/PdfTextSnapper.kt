package com.example.data.pdf

import android.content.Context
import android.net.Uri
import android.util.LruCache
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Normalized canonical bounding box (0f..1f, top-left origin) for an extracted PDF word.
 */
data class PdfWordBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val text: String,
    val lineIndex: Int
)

/**
 * Normalized canonical rectangle (0f..1f, top-left origin) produced after snapping a drag
 * selection to line-grouped text bounding boxes.
 */
data class SnappedTextRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Snaps a raw drag rectangle to cached word bounding boxes on the page:
 * 1. Finds all words intersecting the drag rectangle.
 * 2. Groups intersecting words by line number / Y-coordinate proximity.
 * 3. Merges each line's word boxes into a continuous rectangle wrapping the text line.
 * Falls back to the raw drag rectangle when no words intersect (e.g. blank pages or images).
 */
fun snapSelectionToTextBoxes(
    dragLeft: Float,
    dragTop: Float,
    dragRight: Float,
    dragBottom: Float,
    words: List<PdfWordBox>
): List<SnappedTextRect> {
    val dLeft = minOf(dragLeft, dragRight).coerceIn(0f, 1f)
    val dTop = minOf(dragTop, dragBottom).coerceIn(0f, 1f)
    val dRight = maxOf(dragLeft, dragRight).coerceIn(0f, 1f)
    val dBottom = maxOf(dragTop, dragBottom).coerceIn(0f, 1f)

    if (words.isEmpty()) {
        return listOf(SnappedTextRect(dLeft, dTop, dRight, dBottom))
    }

    val intersecting = words.filter { w ->
        w.right >= dLeft && w.left <= dRight && w.bottom >= dTop && w.top <= dBottom
    }
    if (intersecting.isEmpty()) {
        return listOf(SnappedTextRect(dLeft, dTop, dRight, dBottom))
    }

    // Sort top-to-bottom by vertical center, then left-to-right so same-line words group cleanly
    val sorted = intersecting.sortedWith(
        compareBy<PdfWordBox> { (it.top + it.bottom) * 0.5f }
            .thenBy { it.lineIndex }
            .thenBy { it.left }
    )

    data class LineAccumulator(
        var sumCenterY: Float,
        var sumHeight: Float,
        var count: Int,
        var lastLineIndex: Int,
        var minLeft: Float,
        var minTop: Float,
        var maxRight: Float,
        var maxBottom: Float
    ) {
        val avgCenterY: Float get() = sumCenterY / count
        val avgHeight: Float get() = sumHeight / count

        fun add(w: PdfWordBox) {
            val cy = (w.top + w.bottom) * 0.5f
            val h = (w.bottom - w.top).coerceAtLeast(0.002f)
            sumCenterY += cy
            sumHeight += h
            count++
            lastLineIndex = w.lineIndex
            minLeft = min(minLeft, w.left)
            minTop = min(minTop, w.top)
            maxRight = max(maxRight, w.right)
            maxBottom = max(maxBottom, w.bottom)
        }

        fun toRect(): SnappedTextRect = SnappedTextRect(
            left = minLeft.coerceIn(0f, 1f),
            top = minTop.coerceIn(0f, 1f),
            right = maxRight.coerceIn(0f, 1f),
            bottom = maxBottom.coerceIn(0f, 1f)
        )
    }

    val lines = mutableListOf<SnappedTextRect>()
    var current: LineAccumulator? = null

    for (word in sorted) {
        val wCenterY = (word.top + word.bottom) * 0.5f
        val wHeight = (word.bottom - word.top).coerceAtLeast(0.002f)
        val cur = current
        if (cur == null) {
            current = LineAccumulator(
                sumCenterY = wCenterY,
                sumHeight = wHeight,
                count = 1,
                lastLineIndex = word.lineIndex,
                minLeft = word.left,
                minTop = word.top,
                maxRight = word.right,
                maxBottom = word.bottom
            )
        } else {
            val yTol = max(wHeight, cur.avgHeight)
            val sameLine = (word.lineIndex == cur.lastLineIndex && abs(wCenterY - cur.avgCenterY) <= yTol * 0.9f) ||
                abs(wCenterY - cur.avgCenterY) <= yTol * 0.55f
            if (sameLine) {
                cur.add(word)
            } else {
                lines.add(cur.toRect())
                current = LineAccumulator(
                    sumCenterY = wCenterY,
                    sumHeight = wHeight,
                    count = 1,
                    lastLineIndex = word.lineIndex,
                    minLeft = word.left,
                    minTop = word.top,
                    maxRight = word.right,
                    maxBottom = word.bottom
                )
            }
        }
    }
    current?.let { lines.add(it.toRect()) }
    return lines
}

/**
 * Extracts and caches normalized word bounding boxes per PDF page using PDFBox's TextPosition
 * stream, keeping the active PDDocument session warm across page turns.
 */
class PdfPageWordExtractor(private val context: Context) {

    private val extractMutex = Mutex()
    private val wordCache = LruCache<String, List<PdfWordBox>>(96)

    private class DocSession(
        val uriString: String,
        val document: PDDocument
    ) {
        fun closeQuietly() {
            runCatching { document.close() }
        }
    }

    private var activeSession: DocSession? = null

    private fun getOrOpenSession(uriString: String, uri: Uri): DocSession {
        val current = activeSession
        if (current != null && current.uriString == uriString) {
            return current
        }
        current?.closeQuietly()
        activeSession = null
        PdfBoxRuntime.ensureInitialized(context)
        val doc = openInputStream(uri).use { input -> PDDocument.load(input) }
        return DocSession(uriString, doc).also { activeSession = it }
    }

    fun getCachedWords(uriString: String, sourcePageIndex: Int): List<PdfWordBox>? {
        return wordCache.get("$uriString|$sourcePageIndex")
    }

    suspend fun extractWords(
        uriString: String,
        sourcePageIndex: Int
    ): Result<List<PdfWordBox>> = withContext(Dispatchers.IO) {
        val cacheKey = "$uriString|$sourcePageIndex"
        wordCache.get(cacheKey)?.let { cached ->
            return@withContext Result.success(cached)
        }

        currentCoroutineContext().ensureActive()

        extractMutex.withLock {
            currentCoroutineContext().ensureActive()
            wordCache.get(cacheKey)?.let { cached ->
                return@withLock Result.success(cached)
            }

            runCatching {
                val uri = Uri.parse(uriString)
                val extracted = try {
                    extractFromSession(uriString, uri, sourcePageIndex)
                } catch (_: Throwable) {
                    activeSession?.closeQuietly()
                    activeSession = null
                    extractFromSession(uriString, uri, sourcePageIndex)
                }
                wordCache.put(cacheKey, extracted)
                extracted
            }
        }
    }

    private fun extractFromSession(
        uriString: String,
        uri: Uri,
        sourcePageIndex: Int
    ): List<PdfWordBox> {
        val doc = getOrOpenSession(uriString, uri).document
        if (doc.numberOfPages <= 0 || sourcePageIndex !in 0 until doc.numberOfPages) {
            return emptyList()
        }
        val stripper = WordBoxTextStripper().apply {
            sortByPosition = true
            startPage = sourcePageIndex + 1
            endPage = sourcePageIndex + 1
        }
        stripper.getText(doc)
        return stripper.words
    }

    fun evictBook(uriString: String) {
        val keys = wordCache.snapshot().keys.filter { it.startsWith("$uriString|") }
        keys.forEach { wordCache.remove(it) }
        if (activeSession?.uriString == uriString) {
            activeSession?.closeQuietly()
            activeSession = null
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
                    ?: throw FileNotFoundException("Cannot open PDF stream")
            }
        }
    }
}

private class WordBoxTextStripper : PDFTextStripper() {

    val words = mutableListOf<PdfWordBox>()
    private var lineIndex = 0
    private var currentWordLeft = 0f
    private var currentWordTop = 0f
    private var currentWordRight = 0f
    private var currentWordBottom = 0f
    private var lastTpRight = 0f
    private var lastTpY = 0f
    private var hasOpenWord = false
    private val wordText = StringBuilder()

    private fun flushWord() {
        if (!hasOpenWord) return
        val text = wordText.toString().trim()
        if (text.isNotEmpty() && currentWordRight > currentWordLeft && currentWordBottom > currentWordTop) {
            words.add(
                PdfWordBox(
                    left = currentWordLeft.coerceIn(0f, 1f),
                    top = currentWordTop.coerceIn(0f, 1f),
                    right = currentWordRight.coerceIn(0f, 1f),
                    bottom = currentWordBottom.coerceIn(0f, 1f),
                    text = text,
                    lineIndex = lineIndex
                )
            )
        }
        wordText.setLength(0)
        hasOpenWord = false
    }

    override fun writeLineSeparator() {
        flushWord()
        lineIndex++
        super.writeLineSeparator()
    }

    override fun writeWordSeparator() {
        flushWord()
        super.writeWordSeparator()
    }

    override fun writePageEnd() {
        flushWord()
        super.writePageEnd()
    }

    override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
        if (textPositions.isNullOrEmpty()) return
        val page = currentPage ?: return
        val box = page.cropBox ?: page.mediaBox
        val rot = ((page.rotation % 360) + 360) % 360
        val visualW = (if (rot == 90 || rot == 270) box.height else box.width).coerceAtLeast(1f)
        val visualH = (if (rot == 90 || rot == 270) box.width else box.height).coerceAtLeast(1f)

        for (tp in textPositions) {
            val ch = tp.unicode
            if (ch.isNullOrBlank()) {
                flushWord()
                continue
            }

            val rawX = tp.xDirAdj
            val rawW = tp.widthDirAdj.coerceAtLeast(0.5f)
            val rawY = tp.yDirAdj
            val charH = max(tp.heightDir, tp.fontSizeInPt * 0.85f).coerceAtLeast(4f)
            val spaceW = tp.widthOfSpace.takeIf { it > 0.5f } ?: (charH * 0.28f)

            if (hasOpenWord) {
                val hGap = rawX - lastTpRight
                val vShift = abs(rawY - lastTpY)
                if (vShift > charH * 0.60f) {
                    flushWord()
                    lineIndex++
                } else if (hGap > spaceW * 0.42f || hGap < -rawW * 0.6f) {
                    flushWord()
                }
            }

            val cLeft = (rawX / visualW).coerceIn(0f, 1f)
            val cRight = ((rawX + rawW) / visualW).coerceIn(0f, 1f)
            val cTop = ((rawY - charH * 0.90f) / visualH).coerceIn(0f, 1f)
            val cBottom = ((rawY + charH * 0.25f) / visualH).coerceIn(0f, 1f)

            if (!hasOpenWord) {
                currentWordLeft = cLeft
                currentWordTop = cTop
                currentWordRight = cRight
                currentWordBottom = cBottom
                hasOpenWord = true
            } else {
                currentWordLeft = min(currentWordLeft, cLeft)
                currentWordTop = min(currentWordTop, cTop)
                currentWordRight = max(currentWordRight, cRight)
                currentWordBottom = max(currentWordBottom, cBottom)
            }
            wordText.append(ch)
            lastTpRight = rawX + rawW
            lastTpY = rawY
        }
    }
}
