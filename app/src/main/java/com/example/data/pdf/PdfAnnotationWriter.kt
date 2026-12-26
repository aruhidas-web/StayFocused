package com.example.data.pdf

import android.content.Context
import android.graphics.Color
import android.net.Uri
import com.example.data.local.BlankPageEntity
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.WaveformEntity
import com.example.data.local.deserializeStrokePoints
import com.example.data.local.resolvedSeries
import com.example.ui.reader.WaveformLineStyle
import com.example.ui.reader.WaveformType
import com.example.ui.reader.sampleWaveformNormalizedPoints
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.MaskOpaqueRgb
import com.example.ui.theme.PenColor
import com.example.ui.theme.ShapeType
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationRubberStamp
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object PdfBoxRuntime {
    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }
}

class ReadOnlyPdfException(message: String, cause: Throwable? = null) : IOException(message, cause)

fun buildEditedPdfFilename(originalTitle: String?): String {
    val raw = originalTitle.orEmpty().trim()
    val withoutExt = if (raw.endsWith(".pdf", ignoreCase = true)) {
        raw.dropLast(4).trim()
    } else {
        raw
    }
    val sanitized = withoutExt
        .replace(Regex("[\\\\/:*?\"<>|]+"), "_")
        .trim()
        .trimEnd('.', '_')
    val base = sanitized.ifBlank { "document" }
    val stem = if (base.endsWith("_edited", ignoreCase = true)) base else "${base}_edited"
    return "$stem.pdf"
}

class PdfAnnotationWriter(private val context: Context) {

    suspend fun writeAnnotatedPdf(
        sourceUriString: String,
        destUriString: String,
        highlights: List<HighlightEntity>,
        shapes: List<ShapeEntity>,
        penStrokes: List<PenStrokeEntity>,
        notes: List<PageNoteEntity>,
        blankPages: List<BlankPageEntity> = emptyList(),
        textNotes: List<TextNoteEntity> = emptyList(),
        rotationDegrees: Int = 0,
        masks: List<MaskEntity> = emptyList(),
        snippedImages: List<SnippedImageEntity> = emptyList(),
        waveforms: List<WaveformEntity> = emptyList()
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            PdfBoxRuntime.ensureInitialized(context)

            val sourceUri = Uri.parse(sourceUriString)
            val destUri = Uri.parse(destUriString)
            val normAddedRot = ((rotationDegrees % 360) + 360) % 360

            // Buffer the modified PDF in memory before opening output stream so overwriting
            // the same URI never truncates the file while reading it.
            val (totalPagesAfterInsert, outputBytes) = openInputStream(sourceUri).use { input ->
                PDDocument.load(input).use { document ->
                    // 1. Insert any newly added blank pages in ascending visual pageIndex order
                    // so every visual pageIndex aligns 1-to-1 with document.getPage(pageIndex).
                    val sortedBlankPages = blankPages.sortedBy { it.pageIndex }
                    sortedBlankPages.forEach { bp ->
                        val pageW = bp.widthPt.coerceAtLeast(100f)
                        val pageH = bp.heightPt.coerceAtLeast(100f)
                        val newPage = PDPage(PDRectangle(pageW, pageH))
                        val targetIdx = bp.pageIndex.coerceIn(0, document.numberOfPages)
                        if (targetIdx >= document.numberOfPages) {
                            document.addPage(newPage)
                        } else {
                            val anchor = document.getPage(targetIdx)
                            document.pages.insertBefore(newPage, anchor)
                        }

                        // Fill the blank page with the uploaded book's sampled page color
                        val r = Color.red(bp.backgroundColorArgb)
                        val g = Color.green(bp.backgroundColorArgb)
                        val b = Color.blue(bp.backgroundColorArgb)
                        PDPageContentStream(document, newPage).use { cs ->
                            cs.setNonStrokingColor(r, g, b)
                            cs.addRect(0f, 0f, pageW, pageH)
                            cs.fill()
                        }
                    }

                    // 2. Write sidecar annotations onto each page (replacing previous sidecar entries)
                    val highlightsByPage = highlights.filter { it.snippetId == null }.groupBy { it.pageIndex }
                    val snippetHighlightsById = highlights.filter { it.snippetId != null }.groupBy { it.snippetId!! }
                    val masksByPage = masks.groupBy { it.pageIndex }
                    val shapesByPage = shapes.groupBy { it.pageIndex }
                    val strokesByPage = penStrokes.filter { it.snippetId == null }.groupBy { it.pageIndex }
                    val snippetStrokesById = penStrokes.filter { it.snippetId != null }.groupBy { it.snippetId!! }
                    val textNotesByPage = textNotes.filter { it.snippetId == null }.groupBy { it.pageIndex }
                    val snippetTextNotesById = textNotes.filter { it.snippetId != null }.groupBy { it.snippetId!! }
                    val notesByPage = notes.groupBy { it.pageIndex }
                    val snippetsByPage = snippedImages.groupBy { it.pageIndex }
                    val waveformsByPage = waveforms.groupBy { it.pageIndex }

                    for (pageIndex in 0 until document.numberOfPages) {
                        val page = document.getPage(pageIndex)
                        val existing = page.annotations.toMutableList()
                        existing.removeAll { ann ->
                            ann.annotationName.orEmpty().startsWith(SIDECAR_ANNOTATION_PREFIX)
                        }

                        val box = page.cropBox ?: page.mediaBox
                        val rotation = ((page.rotation % 360) + 360) % 360
                        val visualWidth = if (rotation == 90 || rotation == 270) box.height else box.width
                        val visualHeight = if (rotation == 90 || rotation == 270) box.width else box.height
                        val refSize = min(visualWidth, visualHeight).coerceAtLeast(100f)

                        val sortedWaveforms = waveformsByPage[pageIndex].orEmpty()
                            .sortedWith(compareBy<WaveformEntity> { it.zOrder }.thenBy { it.id })
                        val backWaveforms = sortedWaveforms.filter { it.zOrder < 0 }
                        val frontWaveforms = sortedWaveforms.filter { it.zOrder >= 0 }

                        backWaveforms.forEach { wf ->
                            existing.add(createWaveformAnnotation(document, box, rotation, refSize, wf))
                        }

                        highlightsByPage[pageIndex].orEmpty().forEach { h ->
                            existing.add(createHighlightAnnotation(document, box, rotation, h))
                        }

                        snippetsByPage[pageIndex].orEmpty().forEach { snippet ->
                            createSnippedImageAnnotation(
                                document = document,
                                box = box,
                                rotation = rotation,
                                visualHeight = visualHeight,
                                snippet = snippet,
                                groupedHighlights = snippetHighlightsById[snippet.id].orEmpty(),
                                groupedStrokes = snippetStrokesById[snippet.id].orEmpty(),
                                groupedTextNotes = snippetTextNotesById[snippet.id].orEmpty()
                            )?.let { existing.add(it) }
                        }

                        masksByPage[pageIndex].orEmpty().forEach { m ->
                            if (!m.isRevealed) {
                                existing.add(createMaskAnnotation(document, box, rotation, m))
                            }
                        }

                        shapesByPage[pageIndex].orEmpty().forEach { s ->
                            existing.add(createShapeAnnotation(document, box, rotation, refSize, s))
                        }

                        frontWaveforms.forEach { wf ->
                            existing.add(createWaveformAnnotation(document, box, rotation, refSize, wf))
                        }

                        strokesByPage[pageIndex].orEmpty().forEach { stroke ->
                            createPenStrokeAnnotation(document, box, rotation, refSize, stroke)?.let {
                                existing.add(it)
                            }
                        }

                        textNotesByPage[pageIndex].orEmpty().forEach { textNote ->
                            createTextNoteAnnotation(
                                document = document,
                                box = box,
                                rotation = rotation,
                                visualWidth = visualWidth,
                                visualHeight = visualHeight,
                                textNote = textNote
                            )?.let { existing.add(it) }
                        }

                        notesByPage[pageIndex].orEmpty().forEachIndexed { idx, note ->
                            existing.add(createPinnedNoteAnnotation(document, box, rotation, idx + 1, note))
                        }

                        page.annotations = existing

                        if (normAddedRot != 0) {
                            page.rotation = (rotation + normAddedRot) % 360
                        }
                    }

                    val finalCount = document.numberOfPages
                    val bytes = ByteArrayOutputStream().use { baos ->
                        document.save(baos)
                        baos.toByteArray()
                    }
                    finalCount to bytes
                }
            }

            val outputStream = try {
                openOutputStream(destUri)
            } catch (e: SecurityException) {
                throw ReadOnlyPdfException("Direct write permission denied for PDF.", e)
            } catch (e: UnsupportedOperationException) {
                throw ReadOnlyPdfException("Direct overwrite is not supported by this file provider.", e)
            } catch (e: IOException) {
                throw ReadOnlyPdfException("PDF cannot be overwritten directly.", e)
            }
            outputStream.use { out ->
                out.write(outputBytes)
                out.flush()
            }
            totalPagesAfterInsert
        }
    }

    private fun createHighlightAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        highlight: HighlightEntity
    ): PDAnnotationRubberStamp {
        val p1 = toPdfPoint(box, rotation, highlight.left, highlight.top)
        val p2 = toPdfPoint(box, rotation, highlight.right, highlight.bottom)
        val minX = min(p1.first, p2.first)
        val minY = min(p1.second, p2.second)
        val maxX = max(p1.first, p2.first)
        val maxY = max(p1.second, p2.second)
        val width = (maxX - minX).coerceAtLeast(2f)
        val height = (maxY - minY).coerceAtLeast(2f)
        val rect = PDRectangle(minX, minY, width, height)

        val hColor = HighlightColor.fromKey(highlight.colorKey)
        val (r, g, b) = hColor.rgbInt

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(width, height)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            val gs = PDExtendedGraphicsState().apply {
                nonStrokingAlphaConstant = 0.36f
            }
            cs.setGraphicsStateParameters(gs)
            cs.setNonStrokingColor(r, g, b)
            cs.addRect(0f, 0f, width, height)
            cs.fill()
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}hl_${highlight.id}"
            rectangle = rect
            isPrinted = true
            if (highlight.note.isNotBlank()) {
                contents = highlight.note
            }
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun createMaskAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        mask: MaskEntity
    ): PDAnnotationRubberStamp {
        val p1 = toPdfPoint(box, rotation, mask.left, mask.top)
        val p2 = toPdfPoint(box, rotation, mask.right, mask.bottom)
        val minX = min(p1.first, p2.first)
        val minY = min(p1.second, p2.second)
        val maxX = max(p1.first, p2.first)
        val maxY = max(p1.second, p2.second)
        val width = (maxX - minX).coerceAtLeast(2f)
        val height = (maxY - minY).coerceAtLeast(2f)
        val rect = PDRectangle(minX, minY, width, height)

        val (r, g, b) = MaskOpaqueRgb
        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(width, height)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            cs.setNonStrokingColor(r, g, b)
            cs.addRect(0f, 0f, width, height)
            cs.fill()
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}mask_${mask.id}"
            rectangle = rect
            isPrinted = true
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun createSnippedImageAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        visualHeight: Float,
        snippet: SnippedImageEntity,
        groupedHighlights: List<HighlightEntity>,
        groupedStrokes: List<PenStrokeEntity>,
        groupedTextNotes: List<TextNoteEntity>
    ): PDAnnotationRubberStamp? {
        val file = File(snippet.imagePath)
        if (!file.exists()) return null
        val pdImage = runCatching { PDImageXObject.createFromFile(file.absolutePath, document) }
            .getOrNull() ?: return null

        val p1 = toPdfPoint(box, rotation, snippet.left, snippet.top)
        val p2 = toPdfPoint(box, rotation, snippet.right, snippet.bottom)
        val centerX = (p1.first + p2.first) * 0.5f
        val centerY = (p1.second + p2.second) * 0.5f
        val imgW = abs(p2.first - p1.first).coerceAtLeast(4f)
        val imgH = abs(p2.second - p1.second).coerceAtLeast(4f)
        val halfW = imgW * 0.5f
        val halfH = imgH * 0.5f

        val rotRad = -Math.toRadians(snippet.rotationDegrees.toDouble())
        val hasRotation = abs(snippet.rotationDegrees) > 0.01f
        val rotHalfW = if (hasRotation) {
            (halfW * abs(cos(rotRad)) + halfH * abs(sin(rotRad))).toFloat()
        } else {
            halfW
        }
        val rotHalfH = if (hasRotation) {
            (halfW * abs(sin(rotRad)) + halfH * abs(cos(rotRad))).toFloat()
        } else {
            halfH
        }

        val pad = 8f
        val minX = centerX - rotHalfW - pad
        val minY = centerY - rotHalfH - pad
        val width = (rotHalfW * 2f + pad * 2f).coerceAtLeast(8f)
        val height = (rotHalfH * 2f + pad * 2f).coerceAtLeast(8f)
        val rect = PDRectangle(minX, minY, width, height)

        val localCx = centerX - minX
        val localCy = centerY - minY
        val left = localCx - halfW
        val bottom = localCy - halfH

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(width, height)
            resources = PDResources()
        }

        PDPageContentStream(document, appearanceStream).use { cs ->
            if (hasRotation) {
                cs.transform(Matrix.getTranslateInstance(localCx, localCy))
                cs.transform(Matrix.getRotateInstance(rotRad, 0f, 0f))
                cs.transform(Matrix.getTranslateInstance(-localCx, -localCy))
            }

            // 1. Pasted high-resolution image snippet
            cs.drawImage(pdImage, left, bottom, imgW, imgH)

            // 2. Grouped highlights layered directly above the image
            groupedHighlights.forEach { h ->
                val hColor = HighlightColor.fromKey(h.colorKey)
                val (r, g, b) = hColor.rgbInt
                val hlX = left + h.left.coerceIn(0f, 1f) * imgW
                val hlY = bottom + (1f - h.bottom.coerceIn(0f, 1f)) * imgH
                val hlW = ((h.right - h.left).coerceAtLeast(0.005f)) * imgW
                val hlH = ((h.bottom - h.top).coerceAtLeast(0.005f)) * imgH
                cs.saveGraphicsState()
                val gs = PDExtendedGraphicsState().apply {
                    nonStrokingAlphaConstant = 0.38f
                }
                cs.setGraphicsStateParameters(gs)
                cs.setNonStrokingColor(r, g, b)
                cs.addRect(hlX, hlY, hlW, hlH)
                cs.fill()
                cs.restoreGraphicsState()
            }

            // 3. Grouped freehand pen strokes layered above the image
            val snippetRefSize = min(imgW, imgH).coerceAtLeast(40f)
            groupedStrokes.forEach { stroke ->
                val pts = deserializeStrokePoints(stroke.pointsSerialized)
                if (pts.isEmpty()) return@forEach
                val penColor = PenColor.fromKey(stroke.colorKey)
                val (r, g, b) = penColor.rgbInt
                val strokeWidthPt = (stroke.strokeWidthNorm * snippetRefSize).coerceIn(0.8f, 12f)
                cs.saveGraphicsState()
                cs.setStrokingColor(r, g, b)
                cs.setLineWidth(strokeWidthPt)
                cs.setLineCapStyle(1)
                cs.setLineJoinStyle(1)
                val first = pts.first()
                cs.moveTo(left + first.first * imgW, bottom + (1f - first.second) * imgH)
                if (pts.size == 1) {
                    cs.lineTo(left + first.first * imgW + 0.5f, bottom + (1f - first.second) * imgH + 0.5f)
                } else {
                    for (i in 1 until pts.size) {
                        val pt = pts[i]
                        cs.lineTo(left + pt.first * imgW, bottom + (1f - pt.second) * imgH)
                    }
                }
                cs.stroke()
                cs.restoreGraphicsState()
            }

            // 4. Grouped text notes layered above the image
            val font = PDType1Font.HELVETICA
            groupedTextNotes.forEach { tn ->
                val sanitized = sanitizeForType1Font(tn.text.trim())
                if (sanitized.isBlank()) return@forEach
                val fontSizePt = (tn.fontSizeNorm * visualHeight).coerceIn(7f, 36f)
                val lineHeightPt = fontSizePt * 1.32f
                val maxW = ((1f - tn.x.coerceIn(0.01f, 0.90f)) * imgW).coerceAtLeast(36f)
                val lines = wrapParagraphs(sanitized, font, fontSizePt, maxW)
                if (lines.isEmpty()) return@forEach
                val (r, g, b) = PenColor.fromKey(tn.colorKey).rgbInt
                val startX = left + tn.x.coerceIn(0.01f, 0.94f) * imgW
                val startY = bottom + (1f - tn.y.coerceIn(0.01f, 0.94f)) * imgH - fontSizePt * 0.85f
                cs.saveGraphicsState()
                cs.setNonStrokingColor(r, g, b)
                cs.beginText()
                cs.setFont(font, fontSizePt)
                lines.forEachIndexed { idx, line ->
                    if (idx == 0) {
                        cs.newLineAtOffset(startX, startY)
                    } else {
                        cs.newLineAtOffset(0f, -lineHeightPt)
                    }
                    cs.showText(line)
                }
                cs.endText()
                cs.restoreGraphicsState()
            }
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}snip_${snippet.id}"
            rectangle = rect
            isPrinted = true
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun createShapeAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        refSize: Float,
        shape: ShapeEntity
    ): PDAnnotationRubberStamp {
        val pStart = toPdfPoint(box, rotation, shape.startX, shape.startY)
        val pEnd = toPdfPoint(box, rotation, shape.endX, shape.endY)
        val strokeWidthPt = (shape.strokeWidthNorm * refSize).coerceIn(1f, 14f)
        val pad = strokeWidthPt * 3f + 8f

        val centerX = (pStart.first + pEnd.first) * 0.5f
        val centerY = (pStart.second + pEnd.second) * 0.5f
        val halfW = abs(pEnd.first - pStart.first) * 0.5f
        val halfH = abs(pEnd.second - pStart.second) * 0.5f
        val shapeRotRad = -Math.toRadians(shape.rotationDegrees.toDouble())
        val hasShapeRotation = abs(shape.rotationDegrees) > 0.01f
        val rotHalfW = if (hasShapeRotation) {
            (halfW * abs(cos(shapeRotRad)) + halfH * abs(sin(shapeRotRad))).toFloat()
        } else {
            halfW
        }
        val rotHalfH = if (hasShapeRotation) {
            (halfW * abs(sin(shapeRotRad)) + halfH * abs(cos(shapeRotRad))).toFloat()
        } else {
            halfH
        }

        val minX = centerX - rotHalfW - pad
        val minY = centerY - rotHalfH - pad
        val maxX = centerX + rotHalfW + pad
        val maxY = centerY + rotHalfH + pad
        val width = (maxX - minX).coerceAtLeast(6f)
        val height = (maxY - minY).coerceAtLeast(6f)
        val rect = PDRectangle(minX, minY, width, height)

        val sx = pStart.first - minX
        val sy = pStart.second - minY
        val ex = pEnd.first - minX
        val ey = pEnd.second - minY
        val localCx = centerX - minX
        val localCy = centerY - minY

        val left = min(sx, ex)
        val bottom = min(sy, ey)
        val shapeW = (max(sx, ex) - left).coerceAtLeast(1f)
        val shapeH = (max(sy, ey) - bottom).coerceAtLeast(1f)

        val penColor = PenColor.fromKey(shape.colorKey)
        val (r, g, b) = penColor.rgbInt

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(width, height)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            if (hasShapeRotation) {
                cs.transform(Matrix.getTranslateInstance(localCx, localCy))
                cs.transform(Matrix.getRotateInstance(shapeRotRad, 0f, 0f))
                cs.transform(Matrix.getTranslateInstance(-localCx, -localCy))
            }
            cs.setStrokingColor(r, g, b)
            cs.setLineWidth(strokeWidthPt)
            cs.setLineCapStyle(1)
            cs.setLineJoinStyle(1)

            when (ShapeType.fromKey(shape.shapeType)) {
                ShapeType.RECTANGLE -> {
                    cs.addRect(left, bottom, shapeW, shapeH)
                    cs.stroke()
                }
                ShapeType.CIRCLE -> {
                    val rx = shapeW / 2f
                    val ry = shapeH / 2f
                    val cx = left + rx
                    val cy = bottom + ry
                    val k = 0.55228475f
                    val ox = rx * k
                    val oy = ry * k
                    cs.moveTo(cx - rx, cy)
                    cs.curveTo(cx - rx, cy + oy, cx - ox, cy + ry, cx, cy + ry)
                    cs.curveTo(cx + ox, cy + ry, cx + rx, cy + oy, cx + rx, cy)
                    cs.curveTo(cx + rx, cy - oy, cx + ox, cy - ry, cx, cy - ry)
                    cs.curveTo(cx - ox, cy - ry, cx - rx, cy - oy, cx - rx, cy)
                    cs.closePath()
                    cs.stroke()
                }
                ShapeType.TRIANGLE -> {
                    val topY = bottom + shapeH
                    val midX = left + shapeW / 2f
                    cs.moveTo(midX, topY)
                    cs.lineTo(left + shapeW, bottom)
                    cs.lineTo(left, bottom)
                    cs.closePath()
                    cs.stroke()
                }
                ShapeType.LINE -> {
                    cs.moveTo(sx, sy)
                    cs.lineTo(ex, ey)
                    cs.stroke()
                }
                ShapeType.DASHED_LINE -> {
                    val dashOn = (strokeWidthPt * 3.0f).coerceIn(4f, 18f)
                    val dashOff = (strokeWidthPt * 2.6f).coerceIn(3f, 15f)
                    cs.setLineDashPattern(floatArrayOf(dashOn, dashOff), 0f)
                    cs.moveTo(sx, sy)
                    cs.lineTo(ex, ey)
                    cs.stroke()
                }
                ShapeType.ARROW -> {
                    cs.moveTo(sx, sy)
                    cs.lineTo(ex, ey)
                    val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                    val headLen = (strokeWidthPt * 4.2f).coerceIn(8f, 22f).toDouble()
                    val wingAngle = Math.toRadians(28.0)
                    val w1x = (ex - headLen * cos(angle - wingAngle)).toFloat()
                    val w1y = (ey - headLen * sin(angle - wingAngle)).toFloat()
                    val w2x = (ex - headLen * cos(angle + wingAngle)).toFloat()
                    val w2y = (ey - headLen * sin(angle + wingAngle)).toFloat()
                    cs.moveTo(w1x, w1y)
                    cs.lineTo(ex, ey)
                    cs.lineTo(w2x, w2y)
                    cs.stroke()
                }
            }
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}sh_${shape.id}"
            rectangle = rect
            isPrinted = true
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun createWaveformAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        refSize: Float,
        waveform: WaveformEntity
    ): PDAnnotationRubberStamp {
        val allSeries = waveform.resolvedSeries()
        val visibleSeries = allSeries.filter { it.isVisible }
        val refSeries = visibleSeries.ifEmpty { allSeries }
        val maxStrokeWidthPt = refSeries.maxOfOrNull { (it.strokeWidthNorm * refSize).coerceIn(1.0f, 12f) } ?: 2.0f

        val p1 = toPdfPoint(box, rotation, waveform.left, waveform.top)
        val p2 = toPdfPoint(box, rotation, waveform.right, waveform.bottom)
        val pad = maxStrokeWidthPt * 3f + 8f

        val centerX = (p1.first + p2.first) * 0.5f
        val centerY = (p1.second + p2.second) * 0.5f
        val boxW = abs(p2.first - p1.first).coerceAtLeast(8f)
        val boxH = abs(p2.second - p1.second).coerceAtLeast(8f)
        val halfW = boxW * 0.5f
        val halfH = boxH * 0.5f

        val rotRad = -Math.toRadians(waveform.rotationDegrees.toDouble())
        val hasRotation = abs(waveform.rotationDegrees) > 0.01f
        val rotHalfW = if (hasRotation) {
            (halfW * abs(cos(rotRad)) + halfH * abs(sin(rotRad))).toFloat()
        } else {
            halfW
        }
        val rotHalfH = if (hasRotation) {
            (halfW * abs(sin(rotRad)) + halfH * abs(cos(rotRad))).toFloat()
        } else {
            halfH
        }

        val minX = centerX - rotHalfW - pad
        val minY = centerY - rotHalfH - pad
        val width = (rotHalfW * 2f + pad * 2f).coerceAtLeast(10f)
        val height = (rotHalfH * 2f + pad * 2f).coerceAtLeast(10f)
        val rect = PDRectangle(minX, minY, width, height)

        val localCx = centerX - minX
        val localCy = centerY - minY
        val left = localCx - halfW
        val bottom = localCy - halfH
        val padX = (boxW * 0.04f).coerceIn(2f, 12f)
        val innerLeft = left + padX
        val innerW = (boxW - padX * 2f).coerceAtLeast(2f)

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(width, height)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            if (hasRotation) {
                cs.transform(Matrix.getTranslateInstance(localCx, localCy))
                cs.transform(Matrix.getRotateInstance(rotRad, 0f, 0f))
                cs.transform(Matrix.getTranslateInstance(-localCx, -localCy))
            }

            if (waveform.showAxes) {
                val axisWidth = max(0.6f, maxStrokeWidthPt * 0.42f).coerceAtMost(1.8f)
                val arrowLen = (min(boxW, boxH).coerceAtLeast(20f) * 0.055f).coerceIn(3f, 8f)
                cs.saveGraphicsState()
                cs.setStrokingColor(115, 110, 102)
                cs.setLineWidth(axisWidth)
                cs.setLineCapStyle(1)

                // X-axis
                cs.moveTo(left + 1.5f, localCy)
                cs.lineTo(left + boxW - 1.5f, localCy)
                // X-axis arrowhead
                cs.moveTo(left + boxW - 1.5f - arrowLen, localCy + arrowLen * 0.55f)
                cs.lineTo(left + boxW - 1.5f, localCy)
                cs.lineTo(left + boxW - 1.5f - arrowLen, localCy - arrowLen * 0.55f)

                // Y-axis
                cs.moveTo(innerLeft, bottom + 1.5f)
                cs.lineTo(innerLeft, bottom + boxH - 1.5f)
                // Y-axis arrowhead (top)
                cs.moveTo(innerLeft - arrowLen * 0.55f, bottom + boxH - 1.5f - arrowLen)
                cs.lineTo(innerLeft, bottom + boxH - 1.5f)
                cs.lineTo(innerLeft + arrowLen * 0.55f, bottom + boxH - 1.5f - arrowLen)

                // Cycle tick marks based on max cycles among waves on this axis
                val axisCycles = (refSeries.maxOfOrNull { it.cycles } ?: 2f).coerceIn(1f, 6f)
                val tickCount = axisCycles.toInt().coerceAtLeast(1)
                val tickHalfH = (boxH * 0.032f).coerceIn(2f, 5f)
                for (i in 1..tickCount) {
                    val fracX = i.toFloat() / axisCycles
                    if (fracX <= 0.99f) {
                        val tx = innerLeft + fracX * innerW
                        cs.moveTo(tx, localCy - tickHalfH)
                        cs.lineTo(tx, localCy + tickHalfH)
                    }
                }
                cs.stroke()
                cs.restoreGraphicsState()
            }

            visibleSeries.forEach { seriesItem ->
                val wfType = WaveformType.fromKey(seriesItem.waveformType)
                val penColor = PenColor.fromKey(seriesItem.colorKey)
                val (r, g, b) = penColor.rgbInt
                val lineStyle = WaveformLineStyle.fromKey(seriesItem.lineStyle)
                val strokeWidthPt = (seriesItem.strokeWidthNorm * refSize).coerceIn(1.0f, 12f)
                val pts = sampleWaveformNormalizedPoints(
                    type = wfType,
                    cycles = seriesItem.cycles,
                    phaseDegrees = seriesItem.phaseDegrees,
                    amplitude = seriesItem.amplitude,
                    smoothSamples = 240
                )
                if (pts.size >= 2) {
                    cs.saveGraphicsState()
                    cs.setStrokingColor(r, g, b)
                    cs.setLineWidth(strokeWidthPt)
                    cs.setLineCapStyle(1)
                    cs.setLineJoinStyle(1)
                    if (lineStyle == WaveformLineStyle.DASHED) {
                        val dashOn = (strokeWidthPt * 3.2f).coerceIn(4f, 16f)
                        val dashOff = (strokeWidthPt * 2.1f).coerceIn(3f, 11f)
                        cs.setLineDashPattern(floatArrayOf(dashOn, dashOff), 0f)
                    }
                    val first = pts[0]
                    cs.moveTo(innerLeft + first.first * innerW, bottom + (1f - first.second) * boxH)
                    for (i in 1 until pts.size) {
                        val pt = pts[i]
                        cs.lineTo(innerLeft + pt.first * innerW, bottom + (1f - pt.second) * boxH)
                    }
                    cs.stroke()
                    cs.restoreGraphicsState()
                }
            }
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}wf_${waveform.id}"
            rectangle = rect
            isPrinted = true
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun createPenStrokeAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        refSize: Float,
        stroke: PenStrokeEntity
    ): PDAnnotationRubberStamp? {
        val normPoints = deserializeStrokePoints(stroke.pointsSerialized)
        if (normPoints.isEmpty()) return null

        val pdfPoints = normPoints.map { (nx, ny) -> toPdfPoint(box, rotation, nx, ny) }
        val strokeWidthPt = (stroke.strokeWidthNorm * refSize).coerceIn(1f, 16f)
        val pad = strokeWidthPt * 2f + 2f

        val minX = pdfPoints.minOf { it.first } - pad
        val minY = pdfPoints.minOf { it.second } - pad
        val maxX = pdfPoints.maxOf { it.first } + pad
        val maxY = pdfPoints.maxOf { it.second } + pad
        val width = (maxX - minX).coerceAtLeast(4f)
        val height = (maxY - minY).coerceAtLeast(4f)
        val rect = PDRectangle(minX, minY, width, height)

        val penColor = PenColor.fromKey(stroke.colorKey)
        val (r, g, b) = penColor.rgbInt

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(width, height)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            cs.setStrokingColor(r, g, b)
            cs.setLineWidth(strokeWidthPt)
            cs.setLineCapStyle(1)
            cs.setLineJoinStyle(1)

            val first = pdfPoints.first()
            cs.moveTo(first.first - minX, first.second - minY)
            if (pdfPoints.size == 1) {
                cs.lineTo(first.first - minX + 0.5f, first.second - minY + 0.5f)
            } else {
                for (i in 1 until pdfPoints.size) {
                    val pt = pdfPoints[i]
                    cs.lineTo(pt.first - minX, pt.second - minY)
                }
            }
            cs.stroke()
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}pen_${stroke.id}"
            rectangle = rect
            isPrinted = true
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun createTextNoteAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        visualWidth: Float,
        visualHeight: Float,
        textNote: TextNoteEntity
    ): PDAnnotationRubberStamp? {
        val sanitized = sanitizeForType1Font(textNote.text.trim())
        if (sanitized.isBlank()) return null

        val font = PDType1Font.HELVETICA
        val fontSizePt = (textNote.fontSizeNorm * visualHeight).coerceIn(9f, 44f)
        val lineHeightPt = fontSizePt * 1.32f
        val pad = 6f
        val maxBlockWidth = ((1f - textNote.x.coerceIn(0.02f, 0.90f)) * visualWidth - 12f)
            .coerceAtLeast(96f)

        val wrappedLines = wrapParagraphs(sanitized, font, fontSizePt, maxBlockWidth - pad * 2f)
        if (wrappedLines.isEmpty()) return null

        val maxLineWidth = wrappedLines.maxOfOrNull { line ->
            (font.getStringWidth(line) / 1000f * fontSizePt)
        }?.coerceAtLeast(24f) ?: 24f

        val blockW = (maxLineWidth + pad * 2f).coerceAtLeast(28f)
        val blockH = (wrappedLines.size * lineHeightPt + pad * 2f).coerceAtLeast(fontSizePt + pad * 2f)

        val anchor = toPdfPoint(box, rotation, textNote.x, textNote.y)
        val llx = anchor.first.coerceIn(box.lowerLeftX, (box.upperRightX - blockW).coerceAtLeast(box.lowerLeftX))
        val lly = (anchor.second - blockH).coerceIn(box.lowerLeftY, (box.upperRightY - blockH).coerceAtLeast(box.lowerLeftY))
        val rect = PDRectangle(llx, lly, blockW, blockH)

        val penColor = PenColor.fromKey(textNote.colorKey)
        val (r, g, b) = penColor.rgbInt

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(blockW, blockH)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            cs.setNonStrokingColor(r, g, b)
            cs.beginText()
            cs.setFont(font, fontSizePt)
            var baselineY = blockH - pad - fontSizePt * 0.85f
            wrappedLines.forEachIndexed { idx, line ->
                if (idx == 0) {
                    cs.newLineAtOffset(pad, baselineY)
                } else {
                    cs.newLineAtOffset(0f, -lineHeightPt)
                }
                cs.showText(line)
                baselineY -= lineHeightPt
            }
            cs.endText()
        }

        return PDAnnotationRubberStamp().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}txt_${textNote.id}"
            rectangle = rect
            isPrinted = true
            contents = textNote.text
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun wrapParagraphs(
        text: String,
        font: PDType1Font,
        fontSizePt: Float,
        maxWidthPt: Float
    ): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { rawLine ->
            val trimmed = rawLine.trimEnd()
            if (trimmed.isEmpty()) {
                result.add("")
                return@forEach
            }
            val words = trimmed.split(Regex("\\s+"))
            var current = ""
            words.forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                val wPt = (font.getStringWidth(candidate) / 1000f) * fontSizePt
                if (wPt <= maxWidthPt || current.isEmpty()) {
                    current = candidate
                } else {
                    result.add(current)
                    current = word
                }
            }
            if (current.isNotEmpty()) {
                result.add(current)
            }
        }
        return result
    }

    private fun sanitizeForType1Font(raw: String): String {
        val normalized = raw
            .replace('\u2018', '\'')
            .replace('\u2019', '\'')
            .replace('\u201C', '"')
            .replace('\u201D', '"')
            .replace('\u2013', '-')
            .replace('\u2014', '-')
            .replace("\u2026", "...")
        val sb = StringBuilder(normalized.length)
        for (ch in normalized) {
            when {
                ch == '\n' -> sb.append(ch)
                ch.code in 32..126 || ch.code in 160..255 -> sb.append(ch)
                ch.isWhitespace() -> sb.append(' ')
                else -> sb.append('?')
            }
        }
        return sb.toString()
    }

    private fun createPinnedNoteAnnotation(
        document: PDDocument,
        box: PDRectangle,
        rotation: Int,
        indexNumber: Int,
        note: PageNoteEntity
    ): PDAnnotationText {
        val (px, py) = toPdfPoint(box, rotation, note.x, note.y)
        val size = 18f
        val rect = PDRectangle(px - size / 2f, py - size / 2f, size, size)

        val appearanceStream = PDAppearanceStream(document).apply {
            bBox = PDRectangle(size, size)
            resources = PDResources()
        }
        PDPageContentStream(document, appearanceStream).use { cs ->
            val r = size / 2f
            val k = 0.55228475f * r
            cs.setNonStrokingColor(158, 71, 42)
            cs.moveTo(0f, r)
            cs.curveTo(0f, r + k, r - k, size, r, size)
            cs.curveTo(r + k, size, size, r + k, size, r)
            cs.curveTo(size, r - k, r + k, 0f, r, 0f)
            cs.curveTo(r - k, 0f, 0f, r - k, 0f, r)
            cs.closePath()
            cs.fill()

            cs.setStrokingColor(244, 236, 216)
            cs.setLineWidth(1.5f)
            cs.moveTo(0.75f, r)
            cs.curveTo(0.75f, r + k * 0.9f, r - k * 0.9f, size - 0.75f, r, size - 0.75f)
            cs.curveTo(r + k * 0.9f, size - 0.75f, size - 0.75f, r + k * 0.9f, size - 0.75f, r)
            cs.curveTo(size - 0.75f, r - k * 0.9f, r + k * 0.9f, 0.75f, r, 0.75f)
            cs.curveTo(r - k * 0.9f, 0.75f, 0.75f, r - k * 0.9f, 0.75f, r)
            cs.closePath()
            cs.stroke()
        }

        return PDAnnotationText().apply {
            annotationName = "${SIDECAR_ANNOTATION_PREFIX}note_${note.id}"
            rectangle = rect
            isPrinted = true
            contents = "#$indexNumber: ${note.text}"
            setAppearance(PDAppearanceDictionary().apply {
                setNormalAppearance(appearanceStream)
            })
        }
    }

    private fun toPdfPoint(
        box: PDRectangle,
        rotation: Int,
        nx: Float,
        ny: Float
    ): Pair<Float, Float> {
        val x = nx.coerceIn(0f, 1f)
        val y = ny.coerceIn(0f, 1f)
        return when (rotation) {
            90 -> Pair(
                box.lowerLeftX + y * box.width,
                box.lowerLeftY + x * box.height
            )
            180 -> Pair(
                box.lowerLeftX + (1f - x) * box.width,
                box.lowerLeftY + y * box.height
            )
            270 -> Pair(
                box.lowerLeftX + (1f - y) * box.width,
                box.lowerLeftY + (1f - x) * box.height
            )
            else -> Pair(
                box.lowerLeftX + x * box.width,
                box.lowerLeftY + (1f - y) * box.height
            )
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
                    ?: throw FileNotFoundException("Cannot read PDF stream")
            }
        }
    }

    private fun openOutputStream(uri: Uri): OutputStream {
        return when (uri.scheme) {
            "file" -> {
                val path = uri.path ?: throw FileNotFoundException("Empty file path")
                val targetFile = File(path)
                if (targetFile.exists() && !targetFile.canWrite()) {
                    throw ReadOnlyPdfException("File is read-only: ${targetFile.name}")
                }
                FileOutputStream(targetFile, false)
            }
            else -> {
                try {
                    context.contentResolver.openOutputStream(uri, "wt")
                        ?: throw ReadOnlyPdfException("Cannot open PDF for writing")
                } catch (_: IllegalArgumentException) {
                    context.contentResolver.openOutputStream(uri, "w")
                        ?: throw ReadOnlyPdfException("Cannot open PDF for writing")
                }
            }
        }
    }

    companion object {
        const val SIDECAR_ANNOTATION_PREFIX = "bookreader_sidecar_"
    }
}
