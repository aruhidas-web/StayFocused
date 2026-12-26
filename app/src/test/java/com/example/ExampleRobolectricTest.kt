package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BlankPageEntity
import com.example.data.local.BookEntity
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SidecarDatabase
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.WaveformEntity
import com.example.data.local.resolvedSeries
import com.example.data.local.rotatePointCanonicalToDisplay
import com.example.data.local.rotatePointDisplayToCanonical
import com.example.data.local.scrollOrientationForRotation
import com.example.data.local.serializeStrokePoints
import com.example.data.local.toDisplayOrientation
import com.example.data.local.withSeries
import com.example.data.pdf.PdfAnnotationWriter
import com.example.data.pdf.PdfBoxRuntime
import com.example.data.pdf.PdfDocumentManager
import com.example.data.pdf.PdfOutlineExtractor
import com.example.data.pdf.PdfPageWordExtractor
import com.example.data.pdf.PdfWordBox
import com.example.data.pdf.ReadOnlyPdfException
import com.example.data.pdf.SnippetImageStore
import com.example.data.pdf.buildEditedPdfFilename
import com.example.data.pdf.mapSourcePageToVisualPage
import com.example.data.pdf.snapSelectionToTextBoxes
import com.example.ui.reader.WaveformLineStyle
import com.example.ui.reader.WaveformType
import com.example.ui.reader.evaluateWaveformValue
import com.example.ui.reader.sampleWaveformNormalizedPoints
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.PenColor
import com.example.ui.theme.ShapeType
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitWidthDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: SidecarDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SidecarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appNameAndPalettesMatchSpecification() {
        assertEquals("Readora", context.getString(R.string.app_name))
        assertEquals(7, HighlightColor.entries.size)
        assertEquals(10, PenColor.entries.size)
        assertEquals(6, ShapeType.entries.size)
    }

    @Test
    fun sidecarStoresAllMarkupTypesAndCascadesOnDelete() = runTest {
        val dao = db.bookSidecarDao()
        val uri = "content://com.example.provider/document/book.pdf"
        dao.upsertBook(
            BookEntity(
                uriString = uri,
                title = "Meditations",
                pageCount = 120,
                lastReadPage = 4
            )
        )
        dao.insertHighlight(
            HighlightEntity(
                bookUri = uri,
                pageIndex = 4,
                left = 0.1f,
                top = 0.2f,
                right = 0.8f,
                bottom = 0.25f,
                colorKey = HighlightColor.LAVENDER.key,
                note = "Key thesis"
            )
        )
        dao.insertShape(
            ShapeEntity(
                bookUri = uri,
                pageIndex = 4,
                shapeType = ShapeType.TRIANGLE.key,
                startX = 0.2f,
                startY = 0.3f,
                endX = 0.6f,
                endY = 0.6f,
                colorKey = PenColor.COBALT.key
            )
        )
        dao.insertPenStroke(
            PenStrokeEntity(
                bookUri = uri,
                pageIndex = 4,
                pointsSerialized = serializeStrokePoints(listOf(0.1f to 0.1f, 0.3f to 0.3f)),
                colorKey = PenColor.CRIMSON.key,
                strokeWidthNorm = 0.0055f
            )
        )
        dao.insertTextNote(
            TextNoteEntity(
                bookUri = uri,
                pageIndex = 4,
                x = 0.15f,
                y = 0.45f,
                text = "Stoic summary",
                colorKey = PenColor.ESPRESSO.key
            )
        )
        dao.insertNote(
            PageNoteEntity(
                bookUri = uri,
                pageIndex = 4,
                x = 0.85f,
                y = 0.3f,
                text = "Revisit paragraph 2"
            )
        )

        val shelf = dao.observeBooksWithCounts().first()
        assertEquals(1, shelf.size)
        assertEquals(1, shelf[0].highlightCount)
        assertEquals(1, shelf[0].shapeCount)
        assertEquals(1, shelf[0].penStrokeCount)
        assertEquals(1, shelf[0].textNoteCount)
        assertEquals(1, shelf[0].noteCount)

        dao.deleteBook(uri)
        assertTrue(dao.observeHighlightsForBook(uri).first().isEmpty())
        assertTrue(dao.observeShapesForBook(uri).first().isEmpty())
        assertTrue(dao.observePenStrokesForBook(uri).first().isEmpty())
        assertTrue(dao.observeTextNotesForBook(uri).first().isEmpty())
        assertTrue(dao.observeNotesForBook(uri).first().isEmpty())
    }

    @Test
    fun insertingAndRemovingBlankPageShiftsAllSidecarIndicesCleanly() = runTest {
        val dao = db.bookSidecarDao()
        val uri = "content://com.example.provider/document/shifted.pdf"
        val bookCream = Color.rgb(247, 238, 215)
        dao.upsertBook(
            BookEntity(
                uriString = uri,
                title = "Collected Essays",
                pageCount = 5,
                sourcePageCount = 5,
                defaultPageColorArgb = bookCream
            )
        )
        dao.insertHighlight(
            HighlightEntity(bookUri = uri, pageIndex = 1, left = 0.1f, top = 0.1f, right = 0.4f, bottom = 0.2f, colorKey = HighlightColor.AMBER.key)
        )
        dao.insertTextNote(
            TextNoteEntity(bookUri = uri, pageIndex = 2, x = 0.2f, y = 0.2f, text = "Chapter 3 note", colorKey = PenColor.ESPRESSO.key)
        )
        dao.insertPenStroke(
            PenStrokeEntity(bookUri = uri, pageIndex = 2, pointsSerialized = "0.1,0.1;0.4,0.4", colorKey = PenColor.COBALT.key, strokeWidthNorm = 0.005f)
        )

        // Insert blank page after page 0 (at index 1) -> pages 1 and 2 must shift to 2 and 3
        val insertedAt = dao.insertBlankPageAt(
            bookUri = uri,
            insertAtIndex = 1,
            aspectRatio = 0.7727f,
            widthPt = 612f,
            heightPt = 792f,
            backgroundColorArgb = bookCream
        )
        assertEquals(1, insertedAt)
        assertEquals(6, dao.getBook(uri)?.pageCount)
        assertEquals(2, dao.getHighlightsForBookOnce(uri).single().pageIndex)
        assertEquals(3, dao.getTextNotesForBookOnce(uri).single().pageIndex)
        assertEquals(3, dao.getPenStrokesForBookOnce(uri).single().pageIndex)

        val blank = dao.getBlankPagesForBookOnce(uri).single()
        assertEquals(bookCream, blank.backgroundColorArgb)

        // Write a note onto the blank page, then remove the blank page -> restores original indices
        dao.insertTextNote(
            TextNoteEntity(bookUri = uri, pageIndex = 1, x = 0.1f, y = 0.1f, text = "Temp note", colorKey = PenColor.ESPRESSO.key)
        )
        dao.removeBlankPage(blank)
        assertEquals(5, dao.getBook(uri)?.pageCount)
        assertTrue(dao.getBlankPagesForBookOnce(uri).isEmpty())
        assertEquals(1, dao.getHighlightsForBookOnce(uri).single().pageIndex)
        assertEquals(2, dao.getTextNotesForBookOnce(uri).single().pageIndex)
        assertEquals(2, dao.getPenStrokesForBookOnce(uri).single().pageIndex)
    }

    @Test
    fun edgeBackgroundColorSamplerDetectsUploadedBookPaperColor() {
        val creamColor = Color.rgb(244, 232, 204)
        val darkInk = Color.rgb(30, 25, 22)
        val bitmap = Bitmap.createBitmap(200, 260, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(creamColor)
        // Paint dark ink in the center of the page — margin sampler must ignore it
        for (x in 30 until 170) {
            for (y in 40 until 220) {
                bitmap.setPixel(x, y, darkInk)
            }
        }

        val sampled = PdfDocumentManager.sampleEdgeBackgroundColor(bitmap)
        assertTrue(kotlin.math.abs(Color.red(sampled) - Color.red(creamColor)) <= 4)
        assertTrue(kotlin.math.abs(Color.green(sampled) - Color.green(creamColor)) <= 4)
        assertTrue(kotlin.math.abs(Color.blue(sampled) - Color.blue(creamColor)) <= 4)
        bitmap.recycle()
    }

    @Test
    fun pdfAnnotationWriterWritesAndReplacesWithoutDuplicating() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_save_target.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            doc.save(tempPdf)
        }

        val uriStr = Uri.fromFile(tempPdf).toString()
        val writer = PdfAnnotationWriter(context)

        val highlights = listOf(
            HighlightEntity(id = 1, bookUri = uriStr, pageIndex = 0, left = 0.1f, top = 0.1f, right = 0.5f, bottom = 0.2f, colorKey = HighlightColor.SKY.key)
        )
        val shapes = listOf(
            ShapeEntity(id = 2, bookUri = uriStr, pageIndex = 0, shapeType = ShapeType.ARROW.key, startX = 0.2f, startY = 0.4f, endX = 0.7f, endY = 0.6f, colorKey = PenColor.FOREST.key)
        )
        val strokes = listOf(
            PenStrokeEntity(id = 3, bookUri = uriStr, pageIndex = 0, pointsSerialized = "0.1,0.7;0.3,0.75;0.5,0.7", colorKey = PenColor.PLUM.key, strokeWidthNorm = 0.005f)
        )
        val notes = listOf(
            PageNoteEntity(id = 4, bookUri = uriStr, pageIndex = 0, x = 0.8f, y = 0.8f, text = "Margin check")
        )

        // First Save (overwrite original)
        val firstSave = writer.writeAnnotatedPdf(uriStr, uriStr, highlights, shapes, strokes, notes)
        assertTrue(firstSave.exceptionOrNull()?.stackTraceToString() ?: "ok", firstSave.isSuccess)

        // Second Save (overwrite original again — must replace cleanly, not duplicate)
        val secondSave = writer.writeAnnotatedPdf(uriStr, uriStr, highlights, shapes, strokes, notes)
        assertTrue(secondSave.exceptionOrNull()?.stackTraceToString() ?: "ok", secondSave.isSuccess)

        PdfBoxRuntime.ensureInitialized(context)
        PDDocument.load(tempPdf).use { loaded ->
            val anns = loaded.getPage(0).annotations
            assertEquals(4, anns.size)
            assertTrue(anns.all { it.annotationName.startsWith(PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX) })
        }
        tempPdf.delete()
    }

    @Test
    fun pdfAnnotationWriterInsertsColoredBlankPageWithPenAndTextNotes() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val sourcePdf = File(context.cacheDir, "test_blank_source.pdf")
        val destPdf = File(context.cacheDir, "test_blank_dest.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(540f, 760f)))
            doc.addPage(PDPage(PDRectangle(540f, 760f)))
            doc.save(sourcePdf)
        }

        val bookPaperColor = Color.rgb(242, 231, 205)
        val blankPage = BlankPageEntity(
            id = 10,
            bookUri = Uri.fromFile(sourcePdf).toString(),
            pageIndex = 1,
            aspectRatio = 540f / 760f,
            widthPt = 540f,
            heightPt = 760f,
            backgroundColorArgb = bookPaperColor
        )
        val penOnBlank = PenStrokeEntity(
            id = 20,
            bookUri = Uri.fromFile(sourcePdf).toString(),
            pageIndex = 1,
            pointsSerialized = "0.15,0.20;0.45,0.25;0.75,0.20",
            colorKey = PenColor.SIENNA.key,
            strokeWidthNorm = 0.0055f
        )
        val textOnBlank = TextNoteEntity(
            id = 21,
            bookUri = Uri.fromFile(sourcePdf).toString(),
            pageIndex = 1,
            x = 0.12f,
            y = 0.35f,
            text = "Key reflections from Chapter 1 — written on a matching book-colored blank page.",
            colorKey = PenColor.ESPRESSO.key,
            fontSizeNorm = 0.025f
        )

        val writer = PdfAnnotationWriter(context)
        val saveResult = writer.writeAnnotatedPdf(
            sourceUriString = Uri.fromFile(sourcePdf).toString(),
            destUriString = Uri.fromFile(destPdf).toString(),
            highlights = emptyList(),
            shapes = emptyList(),
            penStrokes = listOf(penOnBlank),
            notes = emptyList(),
            blankPages = listOf(blankPage),
            textNotes = listOf(textOnBlank)
        )
        assertTrue(saveResult.exceptionOrNull()?.stackTraceToString() ?: "ok", saveResult.isSuccess)
        assertEquals(3, saveResult.getOrNull())

        PDDocument.load(destPdf).use { loaded ->
            assertEquals(3, loaded.numberOfPages)
            val inserted = loaded.getPage(1)
            assertEquals(540f, inserted.mediaBox.width, 0.5f)
            assertEquals(760f, inserted.mediaBox.height, 0.5f)
            assertTrue(inserted.hasContents())

            val names = inserted.annotations.map { it.annotationName }
            assertEquals(2, names.size)
            assertTrue(names.any { it.startsWith("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}pen_") })
            assertTrue(names.any { it.startsWith("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}txt_") })
        }

        sourcePdf.delete()
        destPdf.delete()
    }

    @Test
    fun outlineExtractorReadsEmbeddedAndTextHeadingsAndMapsBlankPages() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val embeddedPdf = File(context.cacheDir, "test_embedded_outline.pdf")
        PDDocument().use { doc ->
            val p0 = PDPage()
            val p1 = PDPage()
            val p2 = PDPage()
            doc.addPage(p0)
            doc.addPage(p1)
            doc.addPage(p2)

            val outline = PDDocumentOutline()
            val ch1 = PDOutlineItem().apply {
                title = "Chapter 1: Foundations"
                destination = PDPageFitWidthDestination().apply { page = p0 }
            }
            val sub1 = PDOutlineItem().apply {
                title = "1.1 Warm Paper"
                destination = PDPageFitWidthDestination().apply { page = p1 }
            }
            ch1.addLast(sub1)
            val ch2 = PDOutlineItem().apply {
                title = "Chapter 2: Practice"
                destination = PDPageFitWidthDestination().apply { page = p2 }
            }
            outline.addLast(ch1)
            outline.addLast(ch2)
            doc.documentCatalog.documentOutline = outline
            doc.save(embeddedPdf)
        }

        val extractor = PdfOutlineExtractor(context)
        val embeddedResult = extractor.extractOutline(Uri.fromFile(embeddedPdf).toString())
        assertTrue(embeddedResult.isSuccess)
        val chapters = embeddedResult.getOrThrow()
        assertEquals(2, chapters.size)
        assertEquals("Chapter 1: Foundations", chapters[0].title)
        assertEquals(0, chapters[0].sourcePageIndex)
        assertEquals(1, chapters[0].children.size)
        assertEquals("1.1 Warm Paper", chapters[0].children[0].title)
        assertEquals(1, chapters[0].children[0].sourcePageIndex)
        assertEquals(2, chapters[1].sourcePageIndex)

        // Blank page inserted at index 1 shifts sourcePageIndex 1 -> visual 2 and 2 -> visual 3
        val blankPages = listOf(
            BlankPageEntity(id = 1, bookUri = "u", pageIndex = 1)
        )
        assertEquals(0, mapSourcePageToVisualPage(0, blankPages))
        assertEquals(2, mapSourcePageToVisualPage(1, blankPages))
        assertEquals(3, mapSourcePageToVisualPage(2, blankPages))

        // Text-heading fallback when PDF has no outline tree
        val textOutlinePdf = File(context.cacheDir, "test_text_outline.pdf")
        PDDocument().use { doc ->
            val p0 = PDPage()
            val p1 = PDPage()
            doc.addPage(p0)
            doc.addPage(p1)
            PDPageContentStream(doc, p0).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA_BOLD, 16f)
                cs.newLineAtOffset(60f, 700f)
                cs.showText("Chapter 1: Introduction")
                cs.newLineAtOffset(0f, -24f)
                cs.setFont(PDType1Font.HELVETICA, 12f)
                cs.showText("1.1 Core Goals")
                cs.endText()
            }
            PDPageContentStream(doc, p1).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA_BOLD, 16f)
                cs.newLineAtOffset(60f, 700f)
                cs.showText("Chapter 2: Summary")
                cs.endText()
            }
            doc.save(textOutlinePdf)
        }

        val fallbackResult = extractor.extractOutline(Uri.fromFile(textOutlinePdf).toString())
        assertTrue(fallbackResult.isSuccess)
        val fallbackChapters = fallbackResult.getOrThrow()
        assertEquals(2, fallbackChapters.size)
        assertEquals("Chapter 1: Introduction", fallbackChapters[0].title)
        assertEquals(1, fallbackChapters[0].children.size)
        assertEquals("1.1 Core Goals", fallbackChapters[0].children[0].title)
        assertEquals(1, fallbackChapters[1].sourcePageIndex)

        embeddedPdf.delete()
        textOutlinePdf.delete()
    }

    @Test
    fun rotationCoordinateTransformsRoundTripForAllRightAngles() {
        val angles = listOf(0, 90, 180, 270)
        val sampleX = 0.23f
        val sampleY = 0.67f
        for (deg in angles) {
            val (dx, dy) = rotatePointCanonicalToDisplay(sampleX, sampleY, deg)
            val (cx, cy) = rotatePointDisplayToCanonical(dx, dy, deg)
            assertEquals(sampleX, cx, 0.0001f)
            assertEquals(sampleY, cy, 0.0001f)
        }

        val hl = HighlightEntity(
            id = 1,
            bookUri = "u",
            pageIndex = 0,
            left = 0.1f,
            top = 0.2f,
            right = 0.4f,
            bottom = 0.3f,
            colorKey = HighlightColor.AMBER.key
        )
        val rotatedHl = hl.toDisplayOrientation(90)
        // 90° CW maps (left=0.1, top=0.2) -> (0.8, 0.1) and (0.4, 0.3) -> (0.7, 0.4)
        assertEquals(0.7f, rotatedHl.left, 0.001f)
        assertEquals(0.1f, rotatedHl.top, 0.001f)
        assertEquals(0.8f, rotatedHl.right, 0.001f)
        assertEquals(0.4f, rotatedHl.bottom, 0.001f)
    }

    @Test
    fun pdfAnnotationWriterBakesRotationAndDaoTransformsSidecar() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val dao = db.bookSidecarDao()
        val tempPdf = File(context.cacheDir, "test_rotate_save.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()
        dao.upsertBook(
            BookEntity(
                uriString = uriStr,
                title = "Rotated Doc",
                pageCount = 1,
                rotationDegrees = 90
            )
        )
        dao.insertTextNote(
            TextNoteEntity(
                bookUri = uriStr,
                pageIndex = 0,
                x = 0.2f,
                y = 0.1f,
                text = "Side note",
                colorKey = PenColor.ESPRESSO.key
            )
        )

        val writer = PdfAnnotationWriter(context)
        val result = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = emptyList(),
            shapes = emptyList(),
            penStrokes = emptyList(),
            notes = emptyList(),
            rotationDegrees = 90
        )
        assertTrue(result.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            assertEquals(90, loaded.getPage(0).rotation)
        }

        dao.bakeRotationIntoSidecarAnnotations(uriStr, 90)
        val savedNote = dao.getTextNotesForBookOnce(uriStr).single()
        // (0.2, 0.1) rotated 90° CW -> (1 - 0.1 = 0.9, 0.2)
        assertEquals(0.9f, savedNote.x, 0.001f)
        assertEquals(0.2f, savedNote.y, 0.001f)

        tempPdf.delete()
    }

    @Test
    fun scrollOrientationRotatesWithPdfAngle() {
        val deg0 = scrollOrientationForRotation(0)
        assertEquals(false, deg0.isHorizontal)
        assertEquals(false, deg0.reverseLayout)

        val deg90 = scrollOrientationForRotation(90)
        assertEquals(true, deg90.isHorizontal)
        assertEquals(true, deg90.reverseLayout)

        val deg180 = scrollOrientationForRotation(180)
        assertEquals(false, deg180.isHorizontal)
        assertEquals(true, deg180.reverseLayout)

        val deg270 = scrollOrientationForRotation(270)
        assertEquals(true, deg270.isHorizontal)
        assertEquals(false, deg270.reverseLayout)

        assertEquals(deg0, scrollOrientationForRotation(360))
    }

    @Test
    fun maskEntityPersistsTogglesOpacityShiftsAndRotatesCleanly() = runTest {
        val dao = db.bookSidecarDao()
        val uri = "content://com.example.provider/document/study.pdf"
        dao.upsertBook(
            BookEntity(
                uriString = uri,
                title = "Neuroscience Notes",
                pageCount = 10,
                sourcePageCount = 10
            )
        )

        val maskId = dao.insertMask(
            MaskEntity(
                bookUri = uri,
                pageIndex = 2,
                left = 0.1f,
                top = 0.2f,
                right = 0.4f,
                bottom = 0.3f,
                isRevealed = false
            )
        )

        val inserted = dao.getMasksForBookOnce(uri).single()
        assertEquals(maskId, inserted.id)
        assertEquals(false, inserted.isRevealed)

        val shelf = dao.observeBooksWithCounts().first()
        assertEquals(1, shelf.single().maskCount)

        // Simulate mouse click / tap toggling opacity to 0% (isRevealed = true) and back
        dao.updateMask(inserted.copy(isRevealed = !inserted.isRevealed))
        val revealed = dao.getMasksForBookOnce(uri).single()
        assertEquals(true, revealed.isRevealed)

        dao.updateMask(revealed.copy(isRevealed = !revealed.isRevealed))
        val coveredAgain = dao.getMasksForBookOnce(uri).single()
        assertEquals(false, coveredAgain.isRevealed)

        // Blank page inserted before page 2 must shift mask to page 3
        dao.insertBlankPageAt(
            bookUri = uri,
            insertAtIndex = 1,
            aspectRatio = 0.7727f,
            widthPt = 612f,
            heightPt = 792f,
            backgroundColorArgb = Color.WHITE
        )
        assertEquals(3, dao.getMasksForBookOnce(uri).single().pageIndex)

        // 90° clockwise rotation coordinate transform
        val rotatedMask = coveredAgain.toDisplayOrientation(90)
        assertEquals(0.7f, rotatedMask.left, 0.001f)
        assertEquals(0.1f, rotatedMask.top, 0.001f)
        assertEquals(0.8f, rotatedMask.right, 0.001f)
        assertEquals(0.4f, rotatedMask.bottom, 0.001f)

        // Delete a single selected mask while keeping others
        val secondMaskId = dao.insertMask(
            MaskEntity(
                bookUri = uri,
                pageIndex = 3,
                left = 0.5f,
                top = 0.5f,
                right = 0.8f,
                bottom = 0.6f,
                isRevealed = false
            )
        )
        val shiftedMask = dao.getMasksForBookOnce(uri).first { it.id == maskId }
        dao.deleteMask(shiftedMask.id)
        val remaining = dao.getMasksForBookOnce(uri)
        assertEquals(1, remaining.size)
        assertEquals(secondMaskId, remaining.single().id)

        // Delete book cascades masks
        dao.deleteBook(uri)
        assertTrue(dao.getMasksForBookOnce(uri).isEmpty())
    }

    @Test
    fun pdfAnnotationWriterBakesCoveredMasksAndOmitsRevealedTransparentMasks() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_mask_bake.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()

        val coveredMask = MaskEntity(
            id = 1,
            bookUri = uriStr,
            pageIndex = 0,
            left = 0.1f,
            top = 0.2f,
            right = 0.5f,
            bottom = 0.26f,
            isRevealed = false
        )
        val revealedMask = MaskEntity(
            id = 2,
            bookUri = uriStr,
            pageIndex = 0,
            left = 0.1f,
            top = 0.4f,
            right = 0.5f,
            bottom = 0.46f,
            isRevealed = true
        )

        val writer = PdfAnnotationWriter(context)
        val result = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = emptyList(),
            shapes = emptyList(),
            penStrokes = emptyList(),
            notes = emptyList(),
            masks = listOf(coveredMask, revealedMask)
        )
        assertTrue(result.exceptionOrNull()?.stackTraceToString() ?: "ok", result.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            val names = loaded.getPage(0).annotations.map { it.annotationName }
            assertEquals(1, names.size)
            assertEquals("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}mask_1", names.single())
        }
        tempPdf.delete()
    }

    @Test
    fun deserializeAndRotateStrokePointsMatchesDisplayRotation() {
        val raw = serializeStrokePoints(listOf(0.2f to 0.3f, 0.7f to 0.8f))
        val rotated90 = com.example.data.local.deserializeAndRotateStrokePoints(raw, 90)
        assertEquals(2, rotated90.size)
        // (0.2, 0.3) rotated 90° CW -> (1 - 0.3 = 0.7, 0.2)
        assertEquals(0.7f, rotated90[0].first, 0.001f)
        assertEquals(0.2f, rotated90[0].second, 0.001f)
        // (0.7, 0.8) rotated 90° CW -> (1 - 0.8 = 0.2, 0.7)
        assertEquals(0.2f, rotated90[1].first, 0.001f)
        assertEquals(0.7f, rotated90[1].second, 0.001f)

        val unrotated = com.example.data.local.deserializeAndRotateStrokePoints(raw, 0)
        assertEquals(0.2f, unrotated[0].first, 0.001f)
        assertEquals(0.3f, unrotated[0].second, 0.001f)
    }

    @Test
    fun snapSelectionToTextBoxesGroupsByLineAndFallsBackOnEmptyArea() {
        val words = listOf(
            PdfWordBox(0.10f, 0.20f, 0.22f, 0.24f, "Edge", lineIndex = 0),
            PdfWordBox(0.24f, 0.20f, 0.36f, 0.24f, "style", lineIndex = 0),
            PdfWordBox(0.38f, 0.20f, 0.52f, 0.24f, "snapping", lineIndex = 0),
            PdfWordBox(0.10f, 0.27f, 0.28f, 0.31f, "continues", lineIndex = 1),
            PdfWordBox(0.30f, 0.27f, 0.45f, 0.31f, "cleanly", lineIndex = 1),
            PdfWordBox(0.70f, 0.27f, 0.85f, 0.31f, "ignored", lineIndex = 1)
        )

        // Drag crosses "style snapping" on line 0 and "continues" on line 1
        val snapped = snapSelectionToTextBoxes(
            dragLeft = 0.26f,
            dragTop = 0.21f,
            dragRight = 0.40f,
            dragBottom = 0.29f,
            words = words
        )
        assertEquals(2, snapped.size)
        // Line 0 merges "style" (0.24..0.36) and "snapping" (0.38..0.52)
        assertEquals(0.24f, snapped[0].left, 0.0001f)
        assertEquals(0.20f, snapped[0].top, 0.0001f)
        assertEquals(0.52f, snapped[0].right, 0.0001f)
        assertEquals(0.24f, snapped[0].bottom, 0.0001f)
        // Line 1 merges "continues" (0.10..0.28) and "cleanly" (0.30..0.45)
        assertEquals(0.10f, snapped[1].left, 0.0001f)
        assertEquals(0.27f, snapped[1].top, 0.0001f)
        assertEquals(0.45f, snapped[1].right, 0.0001f)
        assertEquals(0.31f, snapped[1].bottom, 0.0001f)

        // Drag in empty margin falls back to raw drag coordinates
        val fallback = snapSelectionToTextBoxes(
            dragLeft = 0.60f,
            dragTop = 0.70f,
            dragRight = 0.80f,
            dragBottom = 0.76f,
            words = words
        )
        assertEquals(1, fallback.size)
        assertEquals(0.60f, fallback[0].left, 0.0001f)
        assertEquals(0.70f, fallback[0].top, 0.0001f)
        assertEquals(0.80f, fallback[0].right, 0.0001f)
        assertEquals(0.76f, fallback[0].bottom, 0.0001f)
    }

    @Test
    fun pdfPageWordExtractorCachesWordsAndSnapsRealPdfLines() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_word_snap.pdf")
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle(600f, 800f))
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 14f)
                // Bottom-left PDF y=700 -> top-left normalized y ~= (800 - 700) / 800 = 0.125
                cs.newLineAtOffset(60f, 700f)
                cs.showText("First line of text")
                // y=660 -> top-left normalized y ~= (800 - 660) / 800 = 0.175
                cs.newLineAtOffset(0f, -40f)
                cs.showText("Second line below")
                cs.endText()
            }
            doc.save(tempPdf)
        }

        val uriStr = Uri.fromFile(tempPdf).toString()
        val extractor = PdfPageWordExtractor(context)
        val extractResult = extractor.extractWords(uriStr, 0)
        assertTrue(extractResult.exceptionOrNull()?.stackTraceToString() ?: "ok", extractResult.isSuccess)
        val extracted = extractResult.getOrThrow()
        assertEquals(7, extracted.size)
        assertEquals(listOf("First", "line", "of", "text", "Second", "line", "below"), extracted.map { it.text })

        // Verify cache hit
        val cached = extractor.getCachedWords(uriStr, 0)
        assertEquals(extracted, cached)

        // Loose drag covering the right side of line 1 and left side of line 2 should snap cleanly into 2 lines
        val snapped = snapSelectionToTextBoxes(
            dragLeft = 0.12f,
            dragTop = 0.11f,
            dragRight = 0.24f,
            dragBottom = 0.18f,
            words = extracted
        )
        assertEquals(2, snapped.size)
        assertTrue(snapped[0].top < snapped[1].top)
        assertTrue(snapped[0].right > snapped[0].left)
        assertTrue(snapped[1].right > snapped[1].left)

        extractor.evictBook(uriStr)
        assertEquals(null, extractor.getCachedWords(uriStr, 0))
        tempPdf.delete()
    }

    @Test
    fun readerPreferencesTracksWelcomeStorageChoicesCleanly() = runTest {
        val prefs = com.example.data.preferences.ReaderPreferencesRepository(context)

        // Initially not completed and no workspace mode/folder set
        assertEquals(false, prefs.hasCompletedWelcome.first())
        assertEquals(null, prefs.libraryFolderUri.first())
        assertEquals(null, prefs.workspaceMode.first())

        // 1. Scan a Library Folder
        val folderUri = "content://com.android.externalstorage.documents/tree/primary%3ABooks"
        prefs.completeWelcomeWithFolder(folderUri)
        assertEquals(true, prefs.hasCompletedWelcome.first())
        assertEquals(folderUri, prefs.libraryFolderUri.first())
        assertEquals(
            com.example.data.preferences.WorkspaceMode.LIBRARY_FOLDER,
            prefs.workspaceMode.first()
        )

        // 2. Open Specific Book
        prefs.completeWelcomeWithBook()
        assertEquals(true, prefs.hasCompletedWelcome.first())
        assertEquals(
            com.example.data.preferences.WorkspaceMode.SELECTED_BOOK,
            prefs.workspaceMode.first()
        )

        // 3. Empty Workspace clears any saved folder URI and sets EMPTY_WORKSPACE
        prefs.completeWelcomeEmptyWorkspace()
        assertEquals(true, prefs.hasCompletedWelcome.first())
        assertEquals(null, prefs.libraryFolderUri.first())
        assertEquals(
            com.example.data.preferences.WorkspaceMode.EMPTY_WORKSPACE,
            prefs.workspaceMode.first()
        )
    }

    @Test
    fun isPdfUriValidatesExtensionAndMagicHeaderForDragAndDrop() {
        val pdfFile = File(context.cacheDir, "dropped_book.pdf")
        pdfFile.writeBytes("%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".toByteArray())

        val headerOnlyFile = File(context.cacheDir, "dropped_no_ext")
        headerOnlyFile.writeBytes("%PDF-1.7\n".toByteArray())

        val textFile = File(context.cacheDir, "dropped_notes.txt")
        textFile.writeText("Plain text document, not a PDF.")

        assertEquals(true, com.example.ui.common.isPdfUri(context, Uri.fromFile(pdfFile)))
        assertEquals(true, com.example.ui.common.isPdfUri(context, Uri.fromFile(headerOnlyFile)))
        assertEquals(false, com.example.ui.common.isPdfUri(context, Uri.fromFile(textFile)))

        pdfFile.delete()
        headerOnlyFile.delete()
        textFile.delete()
    }

    @Test
    fun pdfDocumentManagerCachesRenderedImageBitmapSynchronously() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_cache_hit.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()
        val manager = PdfDocumentManager(context)

        assertEquals(null, manager.getCachedPage(uriStr, pageIndex = 0, targetWidthPx = 900))

        val renderResult = manager.renderPage(
            uriString = uriStr,
            pageIndex = 0,
            targetWidthPx = 900,
            filterSidecarAnnotations = true,
            rotationDegrees = 0
        )
        assertTrue(renderResult.exceptionOrNull()?.stackTraceToString() ?: "ok", renderResult.isSuccess)

        val cached = manager.getCachedPage(
            uriString = uriStr,
            pageIndex = 0,
            targetWidthPx = 900,
            filterSidecarAnnotations = true,
            rotationDegrees = 0
        )
        assertTrue(cached != null)
        assertEquals(600f / 800f, cached!!.aspectRatio, 0.01f)
        assertTrue(cached.imageBitmap.width > 0)

        manager.evictBook(uriStr)
        assertEquals(
            null,
            manager.getCachedPage(
                uriString = uriStr,
                pageIndex = 0,
                targetWidthPx = 900,
                filterSidecarAnnotations = true,
                rotationDegrees = 0
            )
        )
        tempPdf.delete()
    }

    @Test
    fun shapeRotationPersistsNormalizesAndBakesIntoPdf() = runTest {
        val dao = db.bookSidecarDao()
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_rotated_shape.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()

        dao.upsertBook(
            BookEntity(
                uriString = uriStr,
                title = "Geometry Notes",
                pageCount = 1,
                sourcePageCount = 1
            )
        )

        assertEquals(0f, com.example.data.local.normalizeShapeRotationDegrees(360f), 0.001f)
        assertEquals(345f, com.example.data.local.normalizeShapeRotationDegrees(-15f), 0.001f)
        assertEquals(45f, com.example.data.local.normalizeShapeRotationDegrees(405f), 0.001f)

        val shapeId = dao.insertShape(
            ShapeEntity(
                bookUri = uriStr,
                pageIndex = 0,
                shapeType = ShapeType.RECTANGLE.key,
                startX = 0.25f,
                startY = 0.30f,
                endX = 0.65f,
                endY = 0.45f,
                colorKey = PenColor.COBALT.key,
                rotationDegrees = 45f
            )
        )
        val stored = dao.getShapesForBookOnce(uriStr).single()
        assertEquals(shapeId, stored.id)
        assertEquals(45f, stored.rotationDegrees, 0.001f)

        // Update rotation angle and verify persistence + display orientation preservation
        val updated = stored.copy(rotationDegrees = com.example.data.local.normalizeShapeRotationDegrees(stored.rotationDegrees + 15f))
        dao.updateShape(updated)
        val reloaded = dao.getShapesForBookOnce(uriStr).single()
        assertEquals(60f, reloaded.rotationDegrees, 0.001f)
        assertEquals(60f, reloaded.toDisplayOrientation(90).rotationDegrees, 0.001f)

        // Bake rotated shape into PDF and ensure annotation bounding box expands cleanly without clipping
        val writer = PdfAnnotationWriter(context)
        val unrotatedShape = reloaded.copy(id = 100, rotationDegrees = 0f)
        val rotatedShape = reloaded.copy(id = 101, rotationDegrees = 45f)
        val saveResult = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = emptyList(),
            shapes = listOf(unrotatedShape, rotatedShape),
            penStrokes = emptyList(),
            notes = emptyList()
        )
        assertTrue(saveResult.exceptionOrNull()?.stackTraceToString() ?: "ok", saveResult.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            val anns = loaded.getPage(0).annotations
            assertEquals(2, anns.size)
            val unrotAnn = anns.first { it.annotationName == "${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}sh_100" }
            val rotAnn = anns.first { it.annotationName == "${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}sh_101" }
            // A wide rectangle rotated 45° must have a taller bounding box than its unrotated box
            assertTrue(rotAnn.rectangle.height > unrotAnn.rectangle.height)
        }

        tempPdf.delete()
    }

    @Test
    fun offscreenCanvasCropCapturesExactNormalizedRegionAndColors() {
        val source = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.WHITE)
        val accentBlue = Color.rgb(34, 102, 204)
        // Paint bottom-right quadrant (x: 200..399, y: 200..399) in accentBlue
        for (x in 200 until 400) {
            for (y in 200 until 400) {
                source.setPixel(x, y, accentBlue)
            }
        }

        val cropped = PdfDocumentManager.cropBitmapWithOffscreenCanvas(
            source = source,
            normLeft = 0.5f,
            normTop = 0.5f,
            normRight = 1.0f,
            normBottom = 1.0f
        )
        assertEquals(200, cropped.width)
        assertEquals(200, cropped.height)
        assertEquals(accentBlue, cropped.getPixel(100, 100))

        source.recycle()
        cropped.recycle()
    }

    @Test
    fun snippedImagePersistsTransformsGroupedAnnotationsAndCascadesDelete() = runTest {
        val dao = db.bookSidecarDao()
        val uri = "content://com.example.provider/document/snip_study.pdf"
        dao.upsertBook(
            BookEntity(
                uriString = uri,
                title = "Anatomy Atlas",
                pageCount = 4,
                sourcePageCount = 4
            )
        )

        val snippetId = dao.insertSnippedImage(
            SnippedImageEntity(
                bookUri = uri,
                pageIndex = 1,
                imagePath = "/tmp/snip_test.png",
                left = 0.2f,
                top = 0.25f,
                right = 0.6f,
                bottom = 0.55f,
                aspectRatio = 1.33f,
                rotationDegrees = 0f,
                aspectLocked = true
            )
        )

        // Attach grouped highlight, pen stroke, and text note in snippet-local coordinates [0..1]
        dao.insertHighlight(
            HighlightEntity(
                bookUri = uri,
                pageIndex = 1,
                left = 0.1f,
                top = 0.2f,
                right = 0.8f,
                bottom = 0.35f,
                colorKey = HighlightColor.AMBER.key,
                snippetId = snippetId
            )
        )
        dao.insertPenStroke(
            PenStrokeEntity(
                bookUri = uri,
                pageIndex = 1,
                pointsSerialized = serializeStrokePoints(listOf(0.15f to 0.25f, 0.75f to 0.65f)),
                colorKey = PenColor.CRIMSON.key,
                strokeWidthNorm = 0.01f,
                snippetId = snippetId
            )
        )
        dao.insertTextNote(
            TextNoteEntity(
                bookUri = uri,
                pageIndex = 1,
                x = 0.2f,
                y = 0.7f,
                text = "Aorta label",
                colorKey = PenColor.ESPRESSO.key,
                snippetId = snippetId
            )
        )

        // Also add a page-level text note (snippetId = null) that must survive snippet deletion
        dao.insertTextNote(
            TextNoteEntity(
                bookUri = uri,
                pageIndex = 1,
                x = 0.05f,
                y = 0.05f,
                text = "Page header note",
                colorKey = PenColor.COBALT.key,
                snippetId = null
            )
        )

        val shelf = dao.observeBooksWithCounts().first()
        assertEquals(1, shelf.single().snippedImageCount)

        // Transform snippet (move, resize, rotate, unlock aspect)
        val stored = dao.getSnippedImagesForBookOnce(uri).single()
        val transformed = stored.copy(
            left = 0.3f,
            top = 0.35f,
            right = 0.75f,
            bottom = 0.70f,
            rotationDegrees = 30f,
            aspectLocked = false
        )
        dao.updateSnippedImage(transformed)
        val reloaded = dao.getSnippedImagesForBookOnce(uri).single()
        assertEquals(0.3f, reloaded.left, 0.0001f)
        assertEquals(30f, reloaded.rotationDegrees, 0.001f)
        assertEquals(false, reloaded.aspectLocked)

        // Grouped annotations preserve snippet-local coordinates across page rotation
        val groupedHighlight = dao.getHighlightsForBookOnce(uri).single()
        val rotatedGrouped = groupedHighlight.toDisplayOrientation(90)
        assertEquals(groupedHighlight.left, rotatedGrouped.left, 0.0001f)
        assertEquals(groupedHighlight.top, rotatedGrouped.top, 0.0001f)

        // Deleting snippet removes all grouped annotations while keeping page-level annotations intact
        dao.deleteSnippedImageWithAnnotations(snippetId)
        assertTrue(dao.getSnippedImagesForBookOnce(uri).isEmpty())
        assertTrue(dao.getHighlightsForBookOnce(uri).isEmpty())
        assertTrue(dao.getPenStrokesForBookOnce(uri).isEmpty())
        val remainingTextNotes = dao.getTextNotesForBookOnce(uri)
        assertEquals(1, remainingTextNotes.size)
        assertEquals("Page header note", remainingTextNotes.single().text)
    }

    @Test
    fun pdfAnnotationWriterBakesRotatedSnippetAndGroupedAnnotationsWithoutDuplicates() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_snippet_bake.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()

        // Create a real snippet PNG via SnippetImageStore
        val store = SnippetImageStore(context)
        val snipBitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(210, 235, 248))
        }
        val snipPath = store.saveBitmap(snipBitmap).getOrThrow()
        snipBitmap.recycle()

        val snippet = SnippedImageEntity(
            id = 50,
            bookUri = uriStr,
            pageIndex = 0,
            imagePath = snipPath,
            left = 0.2f,
            top = 0.25f,
            right = 0.65f,
            bottom = 0.50f,
            aspectRatio = 1.5f,
            rotationDegrees = 25f
        )
        val groupedHighlight = HighlightEntity(
            id = 51,
            bookUri = uriStr,
            pageIndex = 0,
            left = 0.1f,
            top = 0.2f,
            right = 0.8f,
            bottom = 0.4f,
            colorKey = HighlightColor.AMBER.key,
            snippetId = snippet.id
        )
        val groupedPen = PenStrokeEntity(
            id = 52,
            bookUri = uriStr,
            pageIndex = 0,
            pointsSerialized = serializeStrokePoints(listOf(0.1f to 0.1f, 0.9f to 0.9f)),
            colorKey = PenColor.CRIMSON.key,
            strokeWidthNorm = 0.01f,
            snippetId = snippet.id
        )
        val groupedText = TextNoteEntity(
            id = 53,
            bookUri = uriStr,
            pageIndex = 0,
            x = 0.15f,
            y = 0.55f,
            text = "Callout",
            colorKey = PenColor.ESPRESSO.key,
            snippetId = snippet.id
        )
        val pageLevelNote = TextNoteEntity(
            id = 54,
            bookUri = uriStr,
            pageIndex = 0,
            x = 0.1f,
            y = 0.1f,
            text = "Page note",
            colorKey = PenColor.COBALT.key,
            snippetId = null
        )

        val writer = PdfAnnotationWriter(context)
        val result = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = listOf(groupedHighlight),
            shapes = emptyList(),
            penStrokes = listOf(groupedPen),
            notes = emptyList(),
            textNotes = listOf(groupedText, pageLevelNote),
            snippedImages = listOf(snippet)
        )
        assertTrue(result.exceptionOrNull()?.stackTraceToString() ?: "ok", result.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            val names = loaded.getPage(0).annotations.map { it.annotationName }
            // Expect exactly 2 annotations: 1 composite snippet (containing its grouped highlight/pen/text) + 1 page-level text note
            assertEquals(2, names.size)
            assertTrue(names.contains("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}snip_50"))
            assertTrue(names.contains("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}txt_54"))
        }

        store.deleteFileIfUnreferenced(snipPath, 0)
        tempPdf.delete()
    }

    @Test
    fun viewportCenterPasteTargetsVisibleScreenCenterInsteadOfPageOneTop() {
        // User scrolled down so page 3 fills the visible viewport (offset = -300, height = 1200, viewport = 0..1000 -> center = 500)
        val verticalTarget = com.example.ui.reader.computeViewportCenterPasteTarget(
            visibleItems = listOf(
                com.example.ui.reader.VisiblePageSlotMetrics(index = 3, offset = -300, size = 1200),
                com.example.ui.reader.VisiblePageSlotMetrics(index = 4, offset = 914, size = 1200)
            ),
            viewportStartOffset = 0,
            viewportEndOffset = 1000,
            fallbackPageIndex = 0,
            isHorizontal = false,
            reverseLayout = false
        )
        assertEquals(3, verticalTarget.pageIndex)
        assertEquals(0.5f, verticalTarget.displayCenterX, 0.001f)
        // (500 - (-300)) / 1200 = 800 / 1200 = 0.6667
        assertEquals(800f / 1200f, verticalTarget.displayCenterY, 0.001f)

        // Reversed layout (180 deg) inverts main-axis fraction
        val reversedTarget = com.example.ui.reader.computeViewportCenterPasteTarget(
            visibleItems = listOf(
                com.example.ui.reader.VisiblePageSlotMetrics(index = 2, offset = -300, size = 1200)
            ),
            viewportStartOffset = 0,
            viewportEndOffset = 1000,
            fallbackPageIndex = 0,
            isHorizontal = false,
            reverseLayout = true
        )
        assertEquals(2, reversedTarget.pageIndex)
        assertEquals(1f - (800f / 1200f), reversedTarget.displayCenterY, 0.001f)

        // Horizontal layout (90 deg) targets horizontal center fraction
        val horizontalTarget = com.example.ui.reader.computeViewportCenterPasteTarget(
            visibleItems = listOf(
                com.example.ui.reader.VisiblePageSlotMetrics(index = 5, offset = -200, size = 1000)
            ),
            viewportStartOffset = 0,
            viewportEndOffset = 800,
            fallbackPageIndex = 0,
            isHorizontal = true,
            reverseLayout = false
        )
        assertEquals(5, horizontalTarget.pageIndex)
        // center = 400 -> (400 - (-200)) / 1000 = 0.6
        assertEquals(0.6f, horizontalTarget.displayCenterX, 0.001f)
        assertEquals(0.5f, horizontalTarget.displayCenterY, 0.001f)
    }

    @Test
    fun movingSnippetToAnotherPageMovesGroupedAnnotationsAtomically() = runTest {
        val dao = db.bookSidecarDao()
        val bookUri = "content://books/cross-page-snippet.pdf"
        dao.upsertBook(BookEntity(uriString = bookUri, title = "CrossPage", pageCount = 4))

        val snippetId = dao.insertSnippedImage(
            SnippedImageEntity(
                bookUri = bookUri,
                pageIndex = 1,
                imagePath = "/tmp/snip_move.png",
                left = 0.2f,
                top = 0.7f,
                right = 0.6f,
                bottom = 0.9f,
                aspectRatio = 1.5f
            )
        )
        dao.insertHighlight(
            HighlightEntity(
                bookUri = bookUri,
                pageIndex = 1,
                left = 0.1f,
                top = 0.2f,
                right = 0.7f,
                bottom = 0.4f,
                colorKey = HighlightColor.AMBER.key,
                snippetId = snippetId
            )
        )
        dao.insertHighlight(
            HighlightEntity(
                bookUri = bookUri,
                pageIndex = 1,
                left = 0.1f,
                top = 0.1f,
                right = 0.3f,
                bottom = 0.15f,
                colorKey = HighlightColor.SAGE.key,
                snippetId = null
            )
        )
        dao.insertPenStroke(
            PenStrokeEntity(
                bookUri = bookUri,
                pageIndex = 1,
                pointsSerialized = serializeStrokePoints(listOf(0.1f to 0.1f, 0.8f to 0.8f)),
                colorKey = PenColor.CRIMSON.key,
                strokeWidthNorm = 0.01f,
                snippetId = snippetId
            )
        )
        dao.insertTextNote(
            TextNoteEntity(
                bookUri = bookUri,
                pageIndex = 1,
                x = 0.2f,
                y = 0.3f,
                text = "Attached label",
                colorKey = PenColor.ESPRESSO.key,
                snippetId = snippetId
            )
        )

        val stored = dao.getSnippedImagesForBookOnce(bookUri).single()
        dao.moveSnippedImageWithAnnotationsToPage(
            snippet = stored.copy(top = 0.1f, bottom = 0.3f),
            targetPageIndex = 2
        )

        val movedSnippet = dao.getSnippedImagesForBookOnce(bookUri).single()
        assertEquals(2, movedSnippet.pageIndex)
        assertEquals(0.1f, movedSnippet.top, 0.0001f)
        assertEquals(0.3f, movedSnippet.bottom, 0.0001f)

        val highlights = dao.getHighlightsForBookOnce(bookUri)
        assertEquals(2, highlights.first { it.snippetId == snippetId }.pageIndex)
        assertEquals(1, highlights.first { it.snippetId == null }.pageIndex)

        val strokes = dao.getPenStrokesForBookOnce(bookUri)
        assertEquals(2, strokes.single().pageIndex)

        val texts = dao.getTextNotesForBookOnce(bookUri)
        assertEquals(2, texts.single().pageIndex)
    }

    @Test
    fun arrowKeyPrecisionNudgeRespectsPageRotationAndShiftMultiplier() {
        // 0 deg: display right (+0.005, 0) -> canonical (+0.005, 0)
        val (dx0, dy0) = com.example.ui.reader.computeCanonicalNudgeDelta(0.005f, 0f, 0)
        assertEquals(0.005f, dx0, 0.0001f)
        assertEquals(0f, dy0, 0.0001f)

        // 0 deg Shift+Down: (0, +0.025) -> canonical (0, +0.025)
        val (dxShift, dyShift) = com.example.ui.reader.computeCanonicalNudgeDelta(0f, 0.025f, 0)
        assertEquals(0f, dxShift, 0.0001f)
        assertEquals(0.025f, dyShift, 0.0001f)

        // 90 deg clockwise display: moving display-down (+y) corresponds to canonical (-x)
        val (dx90, dy90) = com.example.ui.reader.computeCanonicalNudgeDelta(0f, 0.025f, 90)
        val (dx90Rev, dy90Rev) = com.example.ui.reader.computeCanonicalNudgeDelta(0f, -0.025f, 90)
        assertEquals(-dx90, dx90Rev, 0.0001f)
        assertEquals(-dy90, dy90Rev, 0.0001f)
        assertEquals(0.025f, kotlin.math.hypot(dx90, dy90), 0.0001f)

        // 180 deg: display-right (+0.01, 0) -> canonical (-0.01, 0)
        val (dx180, dy180) = com.example.ui.reader.computeCanonicalNudgeDelta(0.01f, 0f, 180)
        assertEquals(-0.01f, dx180, 0.0001f)
        assertEquals(0f, dy180, 0.0001f)
    }

    @Test
    fun waveformMathEvaluatesAllSevenPresetsPhaseShiftAndAmplitude() {
        // Sine(phase=90°) must match Cosine(phase=0°) across the cycle
        for (i in 0..8) {
            val u = i / 8f
            val sine90 = evaluateWaveformValue(WaveformType.SINE, u, cycles = 2f, phaseDegrees = 90f, amplitude = 0.8f)
            val cos0 = evaluateWaveformValue(WaveformType.COSINE, u, cycles = 2f, phaseDegrees = 0f, amplitude = 0.8f)
            assertEquals(cos0, sine90, 0.001f)
        }

        // Amplitude scaling at peak (u = 0.25 of 1 cycle -> sin(pi/2) = 1.0)
        assertEquals(0.5f, evaluateWaveformValue(WaveformType.SINE, 0.25f, 1f, 0f, 0.5f), 0.001f)
        assertEquals(1.0f, evaluateWaveformValue(WaveformType.TRIANGLE, 0.25f, 1f, 0f, 1.0f), 0.001f)
        assertEquals(-1.0f, evaluateWaveformValue(WaveformType.TRIANGLE, 0.75f, 1f, 0f, 1.0f), 0.001f)

        // Square wave high in first half, low in second half
        assertEquals(0.75f, evaluateWaveformValue(WaveformType.SQUARE, 0.2f, 1f, 0f, 0.75f), 0.001f)
        assertEquals(-0.75f, evaluateWaveformValue(WaveformType.SQUARE, 0.7f, 1f, 0f, 0.75f), 0.001f)

        // Sawtooth ramps linearly from -A to +A across a cycle
        assertEquals(-1.0f, evaluateWaveformValue(WaveformType.SAWTOOTH, 0.0f, 1f, 0f, 1.0f), 0.001f)
        assertEquals(0.0f, evaluateWaveformValue(WaveformType.SAWTOOTH, 0.5f, 1f, 0f, 1.0f), 0.001f)

        // Half-wave & Full-wave rectified sine
        assertEquals(0.9f, evaluateWaveformValue(WaveformType.HALF_RECTIFIED, 0.25f, 1f, 0f, 0.9f), 0.001f)
        assertEquals(0.0f, evaluateWaveformValue(WaveformType.HALF_RECTIFIED, 0.75f, 1f, 0f, 0.9f), 0.001f)
        assertEquals(0.9f, evaluateWaveformValue(WaveformType.FULL_RECTIFIED, 0.75f, 1f, 0f, 0.9f), 0.001f)

        // Normalized sampling stays strictly inside [0, 1] for all 7 presets
        WaveformType.entries.forEach { preset ->
            val pts = sampleWaveformNormalizedPoints(preset, cycles = 2.5f, phaseDegrees = 45f, amplitude = 0.85f)
            assertTrue("Expected non-empty samples for $preset", pts.size >= 4)
            assertTrue(pts.all { (x, y) -> x in 0f..1f && y in 0f..1f })
        }
    }

    @Test
    fun waveformEntityPersistsZOrderLayeringShiftsWithBlankPagesAndCascadesDelete() = runTest {
        val dao = db.bookSidecarDao()
        val uri = "content://com.example.provider/document/signals.pdf"
        dao.upsertBook(
            BookEntity(
                uriString = uri,
                title = "Signals & Systems",
                pageCount = 5,
                sourcePageCount = 5
            )
        )

        val wf1Id = dao.insertWaveform(
            WaveformEntity(
                bookUri = uri,
                pageIndex = 2,
                waveformType = WaveformType.SINE.key,
                left = 0.15f,
                top = 0.25f,
                right = 0.75f,
                bottom = 0.45f,
                amplitude = 0.85f,
                cycles = 2.0f,
                phaseDegrees = 30f,
                colorKey = PenColor.COBALT.key,
                strokeWidthNorm = 0.0045f,
                lineStyle = WaveformLineStyle.SOLID.key,
                showAxes = true,
                rotationDegrees = 0f,
                zOrder = 0
            )
        )
        val wf2Id = dao.insertWaveform(
            WaveformEntity(
                bookUri = uri,
                pageIndex = 2,
                waveformType = WaveformType.SQUARE.key,
                left = 0.2f,
                top = 0.3f,
                right = 0.8f,
                bottom = 0.5f,
                amplitude = 0.7f,
                cycles = 3.0f,
                phaseDegrees = 0f,
                colorKey = PenColor.CRIMSON.key,
                strokeWidthNorm = 0.007f,
                lineStyle = WaveformLineStyle.DASHED.key,
                showAxes = false,
                rotationDegrees = 15f,
                zOrder = 1
            )
        )

        val shelf = dao.observeBooksWithCounts().first()
        assertEquals(2, shelf.single().waveformCount)

        // Bring wf1 to front above wf2, then send wf2 to back (< 0)
        val maxZ = dao.getMaxWaveformZOrder(uri, 2) ?: 0
        val wf1 = dao.getWaveformsForBookOnce(uri).first { it.id == wf1Id }
        dao.updateWaveform(wf1.copy(zOrder = maxZ + 1))
        val minZ = dao.getMinWaveformZOrder(uri, 2) ?: 0
        val wf2 = dao.getWaveformsForBookOnce(uri).first { it.id == wf2Id }
        dao.updateWaveform(wf2.copy(zOrder = minOf(minZ - 1, -1)))

        val ordered = dao.getWaveformsForBookOnce(uri)
        assertEquals(wf2Id, ordered.first().id)
        assertTrue(ordered.first().zOrder < 0)
        assertEquals(wf1Id, ordered.last().id)
        assertTrue(ordered.last().zOrder > 0)

        // Inserting a blank page before page 2 shifts waveforms to page 3
        dao.insertBlankPageAt(
            bookUri = uri,
            insertAtIndex = 1,
            aspectRatio = 0.7727f,
            widthPt = 612f,
            heightPt = 792f,
            backgroundColorArgb = Color.WHITE
        )
        assertTrue(dao.getWaveformsForBookOnce(uri).all { it.pageIndex == 3 })

        // Rotation display transform preserves box dimensions and rotates center/angle
        val rotated = wf2.toDisplayOrientation(90)
        assertEquals(105f, rotated.rotationDegrees, 0.001f)

        // Deleting book cascades waveforms
        dao.deleteBook(uri)
        assertTrue(dao.getWaveformsForBookOnce(uri).isEmpty())
    }

    @Test
    fun pdfAnnotationWriterBakesVectorWaveformsWithLayerOrder() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_waveform_bake.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()

        val backWave = WaveformEntity(
            id = 201,
            bookUri = uriStr,
            pageIndex = 0,
            waveformType = WaveformType.SAWTOOTH.key,
            left = 0.15f,
            top = 0.2f,
            right = 0.75f,
            bottom = 0.4f,
            amplitude = 0.8f,
            cycles = 3.0f,
            phaseDegrees = 45f,
            colorKey = PenColor.SIENNA.key,
            strokeWidthNorm = 0.005f,
            lineStyle = WaveformLineStyle.DASHED.key,
            showAxes = true,
            rotationDegrees = 20f,
            zOrder = -1
        )
        val frontWave = WaveformEntity(
            id = 202,
            bookUri = uriStr,
            pageIndex = 0,
            waveformType = WaveformType.FULL_RECTIFIED.key,
            left = 0.2f,
            top = 0.5f,
            right = 0.8f,
            bottom = 0.7f,
            amplitude = 0.9f,
            cycles = 2.0f,
            phaseDegrees = 0f,
            colorKey = PenColor.COBALT.key,
            strokeWidthNorm = 0.005f,
            lineStyle = WaveformLineStyle.SOLID.key,
            showAxes = true,
            rotationDegrees = 0f,
            zOrder = 2
        )
        val topPenStroke = PenStrokeEntity(
            id = 203,
            bookUri = uriStr,
            pageIndex = 0,
            pointsSerialized = serializeStrokePoints(listOf(0.25f to 0.55f, 0.65f to 0.65f)),
            colorKey = PenColor.CRIMSON.key,
            strokeWidthNorm = 0.006f
        )

        val writer = PdfAnnotationWriter(context)
        val result = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = emptyList(),
            shapes = emptyList(),
            penStrokes = listOf(topPenStroke),
            notes = emptyList(),
            waveforms = listOf(frontWave, backWave)
        )
        assertTrue(result.exceptionOrNull()?.stackTraceToString() ?: "ok", result.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            val names = loaded.getPage(0).annotations.map { it.annotationName }
            assertEquals(3, names.size)
            val backIdx = names.indexOf("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}wf_201")
            val frontIdx = names.indexOf("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}wf_202")
            val penIdx = names.indexOf("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}pen_203")
            assertTrue(backIdx >= 0 && frontIdx >= 0 && penIdx >= 0)
            // Back wave renders below front wave, and pen stroke renders on top of both
            assertTrue(backIdx < frontIdx)
            assertTrue(frontIdx < penIdx)
        }
        tempPdf.delete()
    }

    @Test
    fun waveformNumericInputValidationAndClampingEnforcesLimits() {
        // Amplitude (0 to 100%)
        assertEquals(0f, com.example.ui.reader.clampWaveformAmplitudePercent(-10f), 0.001f)
        assertEquals(100f, com.example.ui.reader.clampWaveformAmplitudePercent(145f), 0.001f)
        assertEquals("100", com.example.ui.reader.sanitizeWaveformNumericText("150", allowDecimal = false, maxValue = 100f))
        assertEquals("42", com.example.ui.reader.sanitizeWaveformNumericText("4a2", allowDecimal = false, maxValue = 100f))
        assertEquals("100", com.example.ui.reader.sanitizeWaveformNumericText("4a2.9", allowDecimal = false, maxValue = 100f))
        // Zero amplitude evaluates flat along X-axis
        assertEquals(0f, evaluateWaveformValue(WaveformType.SINE, 0.25f, cycles = 2f, phaseDegrees = 0f, amplitude = 0f), 0.0001f)

        // Cycles (1 to 6, decimals like 1.5 allowed)
        assertEquals(1f, com.example.ui.reader.clampWaveformCycles(0.2f), 0.001f)
        assertEquals(1.5f, com.example.ui.reader.clampWaveformCycles(1.5f), 0.001f)
        assertEquals(6f, com.example.ui.reader.clampWaveformCycles(9.5f), 0.001f)
        assertEquals("1.5", com.example.ui.reader.sanitizeWaveformNumericText("1.5", allowDecimal = true, maxValue = 6f))
        assertEquals("6", com.example.ui.reader.sanitizeWaveformNumericText("8.4", allowDecimal = true, maxValue = 6f))

        // Phase (0 to 360 deg)
        assertEquals(0f, com.example.ui.reader.clampWaveformPhaseDegrees(-30f), 0.001f)
        assertEquals(360f, com.example.ui.reader.clampWaveformPhaseDegrees(420f), 0.001f)
        assertEquals("360", com.example.ui.reader.sanitizeWaveformNumericText("480", allowDecimal = false, maxValue = 360f))
        assertEquals("120", com.example.ui.reader.sanitizeWaveformNumericText("120", allowDecimal = false, maxValue = 360f))
    }

    @Test
    fun multiWaveAxisSerializationVisibilityAndIndividualRemoval() = runTest {
        val dao = db.bookSidecarDao()
        val uri = "content://com.example.provider/document/threephase.pdf"
        dao.upsertBook(
            BookEntity(
                uriString = uri,
                title = "Three-Phase AC",
                pageCount = 2,
                sourcePageCount = 2
            )
        )

        val base = WaveformEntity(
            bookUri = uri,
            pageIndex = 0,
            waveformType = WaveformType.SINE.key,
            left = 0.1f,
            top = 0.2f,
            right = 0.85f,
            bottom = 0.5f,
            amplitude = 0.9f,
            cycles = 2.0f,
            phaseDegrees = 0f,
            colorKey = PenColor.COBALT.key,
            strokeWidthNorm = 0.0055f,
            lineStyle = WaveformLineStyle.SOLID.key,
            showAxes = true
        )
        // Legacy entity with empty seriesSerialized resolves cleanly to 1 wave
        assertEquals(1, base.resolvedSeries().size)

        val threePhase = listOf(
            com.example.data.local.WaveformSeriesSpec(
                waveformType = WaveformType.SINE.key,
                amplitude = 0.9f,
                cycles = 2.0f,
                phaseDegrees = 0f,
                colorKey = PenColor.COBALT.key,
                lineStyle = WaveformLineStyle.SOLID.key,
                isVisible = true
            ),
            com.example.data.local.WaveformSeriesSpec(
                waveformType = WaveformType.SINE.key,
                amplitude = 0.8f,
                cycles = 1.5f,
                phaseDegrees = 120f,
                colorKey = PenColor.CRIMSON.key,
                lineStyle = WaveformLineStyle.DASHED.key,
                isVisible = false
            ),
            com.example.data.local.WaveformSeriesSpec(
                waveformType = WaveformType.SQUARE.key,
                amplitude = 1.2f, // should clamp to 1.0f
                cycles = 9.0f,    // should clamp to 6.0f
                phaseDegrees = 500f, // should clamp to 360.0f
                colorKey = PenColor.FOREST.key,
                lineStyle = WaveformLineStyle.SOLID.key,
                isVisible = true
            )
        )

        val id = dao.insertWaveform(base.withSeries(threePhase))
        val loaded = dao.getWaveformsForBookOnce(uri).single { it.id == id }
        val resolved = loaded.resolvedSeries()
        assertEquals(3, resolved.size)
        assertEquals(0f, resolved[0].phaseDegrees, 0.01f)
        assertEquals(true, resolved[0].isVisible)
        assertEquals(120f, resolved[1].phaseDegrees, 0.01f)
        assertEquals(1.5f, resolved[1].cycles, 0.01f)
        assertEquals(WaveformLineStyle.DASHED.key, resolved[1].lineStyle)
        assertEquals(false, resolved[1].isVisible)
        // Clamping verified on wave 3
        assertEquals(WaveformType.SQUARE.key, resolved[2].waveformType)
        assertEquals(1.0f, resolved[2].amplitude, 0.01f)
        assertEquals(6.0f, resolved[2].cycles, 0.01f)
        assertEquals(360f, resolved[2].phaseDegrees, 0.01f)

        // Removing individual wave 2 preserves the axis container with 2 waves
        val remaining = resolved.toMutableList().apply { removeAt(1) }
        dao.updateWaveform(loaded.withSeries(remaining))
        val afterRemove = dao.getWaveformsForBookOnce(uri).single { it.id == id }
        assertEquals(2, afterRemove.resolvedSeries().size)
        assertEquals(WaveformType.SQUARE.key, afterRemove.resolvedSeries()[1].waveformType)
    }

    @Test
    fun pdfAnnotationWriterBakesMultiWaveAxisContainer() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_multi_waveform_bake.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()

        val multiAxis = WaveformEntity(
            id = 301,
            bookUri = uriStr,
            pageIndex = 0,
            left = 0.12f,
            top = 0.25f,
            right = 0.88f,
            bottom = 0.55f,
            showAxes = true,
            rotationDegrees = 15f
        ).withSeries(
            listOf(
                com.example.data.local.WaveformSeriesSpec(
                    waveformType = WaveformType.SINE.key,
                    amplitude = 0.9f,
                    cycles = 2.0f,
                    phaseDegrees = 0f,
                    colorKey = PenColor.COBALT.key,
                    lineStyle = WaveformLineStyle.SOLID.key,
                    isVisible = true
                ),
                com.example.data.local.WaveformSeriesSpec(
                    waveformType = WaveformType.SINE.key,
                    amplitude = 0.9f,
                    cycles = 2.0f,
                    phaseDegrees = 120f,
                    colorKey = PenColor.CRIMSON.key,
                    lineStyle = WaveformLineStyle.DASHED.key,
                    isVisible = true
                ),
                com.example.data.local.WaveformSeriesSpec(
                    waveformType = WaveformType.TRIANGLE.key,
                    amplitude = 0.5f,
                    cycles = 3.0f,
                    phaseDegrees = 240f,
                    colorKey = PenColor.FOREST.key,
                    lineStyle = WaveformLineStyle.SOLID.key,
                    isVisible = false
                )
            )
        )

        val writer = PdfAnnotationWriter(context)
        val result = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = emptyList(),
            shapes = emptyList(),
            penStrokes = emptyList(),
            notes = emptyList(),
            waveforms = listOf(multiAxis)
        )
        assertTrue(result.exceptionOrNull()?.stackTraceToString() ?: "ok", result.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            val anns = loaded.getPage(0).annotations
            assertEquals(1, anns.size)
            assertEquals("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}wf_301", anns.single().annotationName)
            assertTrue(anns.single().normalAppearanceStream.contentStream.length > 0)
            assertTrue(anns.single().isPrinted)
        }
        tempPdf.delete()
    }

    @Test
    fun editedPdfFilenameAppendsEditedSuffixCleanly() {
        assertEquals("Lecture 1_edited.pdf", buildEditedPdfFilename("Lecture 1.pdf"))
        assertEquals("Signals_edited.pdf", buildEditedPdfFilename("Signals"))
        assertEquals("Notes_edited.pdf", buildEditedPdfFilename("Notes_edited.pdf"))
        assertEquals("document_edited.pdf", buildEditedPdfFilename(""))
        assertEquals("document_edited.pdf", buildEditedPdfFilename(null))
        assertEquals("Ch1_Intro_edited.pdf", buildEditedPdfFilename("Ch1:Intro?.pdf"))
    }

    @Test
    fun pdfAnnotationWriterSaveAsKeepsOriginalUntouchedAndDetectsReadOnlyTarget() = runTest {
        PdfBoxRuntime.ensureInitialized(context)
        val originalPdf = File(context.cacheDir, "test_save_as_original.pdf")
        val copyPdf = File(context.cacheDir, "test_save_as_original_edited.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(originalPdf)
        }
        val originalBytesBefore = originalPdf.readBytes()
        val origUri = Uri.fromFile(originalPdf).toString()
        val copyUri = Uri.fromFile(copyPdf).toString()

        val textNote = TextNoteEntity(
            id = 501,
            bookUri = origUri,
            pageIndex = 0,
            x = 0.2f,
            y = 0.3f,
            text = "Saved to copy only",
            colorKey = PenColor.COBALT.key
        )
        val writer = PdfAnnotationWriter(context)

        // Save As to a new copy leaves the original file untouched and marks exported annotations printable
        val saveAsResult = writer.writeAnnotatedPdf(
            sourceUriString = origUri,
            destUriString = copyUri,
            highlights = emptyList(),
            shapes = emptyList(),
            penStrokes = emptyList(),
            notes = emptyList(),
            textNotes = listOf(textNote)
        )
        assertTrue(saveAsResult.exceptionOrNull()?.stackTraceToString() ?: "ok", saveAsResult.isSuccess)
        assertTrue(originalBytesBefore.contentEquals(originalPdf.readBytes()))

        PDDocument.load(copyPdf).use { loadedCopy ->
            val anns = loadedCopy.getPage(0).annotations
            assertEquals(1, anns.size)
            assertTrue(anns.single().isPrinted)
        }

        // Overwriting a read-only target returns ReadOnlyPdfException so UI auto-triggers Save As
        val readOnlyPdf = File(context.cacheDir, "test_readonly_target.pdf")
        originalPdf.copyTo(readOnlyPdf, overwrite = true)
        val madeReadOnly = readOnlyPdf.setWritable(false)
        try {
            if (madeReadOnly && !readOnlyPdf.canWrite()) {
                val readOnlyUri = Uri.fromFile(readOnlyPdf).toString()
                val overwriteResult = writer.writeAnnotatedPdf(
                    sourceUriString = readOnlyUri,
                    destUriString = readOnlyUri,
                    highlights = emptyList(),
                    shapes = emptyList(),
                    penStrokes = emptyList(),
                    notes = emptyList(),
                    textNotes = listOf(textNote)
                )
                assertTrue(overwriteResult.isFailure)
                assertTrue(
                    "Expected ReadOnlyPdfException but got ${overwriteResult.exceptionOrNull()}",
                    overwriteResult.exceptionOrNull() is ReadOnlyPdfException
                )
            }
        } finally {
            readOnlyPdf.setWritable(true)
            readOnlyPdf.delete()
            originalPdf.delete()
            copyPdf.delete()
        }
    }

    @Test
    fun eraserToPenInstantSwitchingWorksWithoutSecondClick() {
        val app = context.applicationContext as android.app.Application
        val uri = "content://com.example.provider/document/tool_switch.pdf"
        val vm = com.example.ui.reader.ReaderViewModel(app, uri)
        val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate)
        val collectJob = scope.launch { vm.uiState.collect {} }

        fun awaitState(predicate: (com.example.ui.reader.ReaderUiState) -> Boolean): com.example.ui.reader.ReaderUiState {
            val deadline = System.currentTimeMillis() + 5000L
            while (System.currentTimeMillis() < deadline) {
                mainLooper.idle()
                val cur = vm.uiState.value
                if (predicate(cur)) return cur
                Thread.sleep(15L)
            }
            mainLooper.idle()
            return vm.uiState.value
        }

        try {
            // Configure Pen color & size, then activate Eraser
            vm.setToolMode(com.example.ui.reader.ReaderToolMode.PEN)
            vm.selectPenColor(PenColor.COBALT)
            vm.selectPenSize(com.example.ui.theme.PenStrokeSize.BOLD)
            vm.setToolMode(com.example.ui.reader.ReaderToolMode.ERASER)
            val eraserState = awaitState { it.toolMode == com.example.ui.reader.ReaderToolMode.ERASER }

            assertEquals(com.example.ui.reader.ReaderToolMode.ERASER, eraserState.toolMode)
            assertTrue(eraserState.isPenEraserActive)

            // Clicking Pen while Eraser is active must IMMEDIATELY deactivate Eraser and restore Pen settings
            vm.setToolMode(com.example.ui.reader.ReaderToolMode.PEN)
            val penState = awaitState { it.toolMode == com.example.ui.reader.ReaderToolMode.PEN }

            assertEquals(com.example.ui.reader.ReaderToolMode.PEN, penState.toolMode)
            assertEquals(false, penState.isPenEraserActive)
            assertEquals(PenColor.COBALT, penState.selectedPenColor)
            assertEquals(com.example.ui.theme.PenStrokeSize.BOLD, penState.selectedPenSize)

            // Switching from Eraser directly to another tool (e.g. Highlight) immediately deactivates Eraser
            vm.setToolMode(com.example.ui.reader.ReaderToolMode.ERASER)
            awaitState { it.toolMode == com.example.ui.reader.ReaderToolMode.ERASER }
            vm.setToolMode(com.example.ui.reader.ReaderToolMode.HIGHLIGHT)
            val highlightState = awaitState { it.toolMode == com.example.ui.reader.ReaderToolMode.HIGHLIGHT }
            assertEquals(com.example.ui.reader.ReaderToolMode.HIGHLIGHT, highlightState.toolMode)
            assertEquals(false, highlightState.isPenEraserActive)

            // Selecting a pen stroke size or color while Eraser is active also switches immediately back to Pen
            vm.setToolMode(com.example.ui.reader.ReaderToolMode.ERASER)
            awaitState { it.toolMode == com.example.ui.reader.ReaderToolMode.ERASER }
            vm.selectPenSize(com.example.ui.theme.PenStrokeSize.FINE)
            val finePenState = awaitState {
                it.toolMode == com.example.ui.reader.ReaderToolMode.PEN &&
                    it.selectedPenSize == com.example.ui.theme.PenStrokeSize.FINE
            }
            assertEquals(com.example.ui.reader.ReaderToolMode.PEN, finePenState.toolMode)
            assertEquals(false, finePenState.isPenEraserActive)

            vm.setToolMode(com.example.ui.reader.ReaderToolMode.ERASER)
            awaitState { it.toolMode == com.example.ui.reader.ReaderToolMode.ERASER }
            vm.selectPenColor(PenColor.CRIMSON)
            val crimsonPenState = awaitState {
                it.toolMode == com.example.ui.reader.ReaderToolMode.PEN &&
                    it.selectedPenColor == PenColor.CRIMSON
            }
            assertEquals(com.example.ui.reader.ReaderToolMode.PEN, crimsonPenState.toolMode)
            assertEquals(false, crimsonPenState.isPenEraserActive)
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun waveformPointsCacheMemoizesPackedVerticesAndUsesBalancedResolution() {
        val sampleCount = com.example.ui.reader.recommendedWaveformSampleCount(cycles = 2f)
        assertTrue(sampleCount in 72..144)
        assertEquals(72, com.example.ui.reader.recommendedWaveformSampleCount(cycles = 1f))
        assertEquals(144, com.example.ui.reader.recommendedWaveformSampleCount(cycles = 6f))

        val first = com.example.ui.reader.sampleWaveformPackedPoints(
            type = WaveformType.SINE,
            amplitude = 0.8f,
            cycles = 2f,
            phaseDegrees = 45f,
            smoothSamples = sampleCount
        )
        val second = com.example.ui.reader.sampleWaveformPackedPoints(
            type = WaveformType.SINE,
            amplitude = 0.8f,
            cycles = 2f,
            phaseDegrees = 45f,
            smoothSamples = sampleCount
        )
        // Exact same cached FloatArray instance returned without recomputing trig
        assertTrue(first === second)
        assertEquals((sampleCount + 1) * 2, first.size)
        assertEquals(0f, first[0], 0.0001f)
        assertEquals(1f, first[first.size - 2], 0.0001f)
    }

    @Test
    fun snippetImageStoreEvictsAndDeletesUnreferencedFilesCleanly() = runTest {
        val store = SnippetImageStore(context)
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(42, 120, 195))

        val savedPath = store.saveBitmap(bitmap).getOrThrow()
        bitmap.recycle()

        val savedFile = File(savedPath)
        assertTrue(savedFile.exists())
        assertTrue(store.getCachedImageBitmap(savedPath) != null)

        // While still referenced, file and cache entry must remain intact
        store.deleteFileIfUnreferenced(savedPath, remainingReferenceCount = 1)
        assertTrue(savedFile.exists())
        assertTrue(store.getCachedImageBitmap(savedPath) != null)

        // Once unreferenced, both in-memory ImageBitmap cache entry and PNG file are freed
        store.deleteFileIfUnreferenced(savedPath, remainingReferenceCount = 0)
        assertEquals(null, store.getCachedImageBitmap(savedPath))
        assertEquals(false, savedFile.exists())
    }

    @Test
    fun dashedLineShapePersistsRotatesAndBakesDashPatternIntoPdf() = runTest {
        assertEquals(ShapeType.DASHED_LINE, ShapeType.fromKey("DASHED_LINE"))
        assertTrue(ShapeType.DASHED_LINE.isLinear)
        assertEquals(false, ShapeType.RECTANGLE.isLinear)

        val dao = db.bookSidecarDao()
        PdfBoxRuntime.ensureInitialized(context)
        val tempPdf = File(context.cacheDir, "test_dashed_line_shape.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle(600f, 800f)))
            doc.save(tempPdf)
        }
        val uriStr = Uri.fromFile(tempPdf).toString()

        dao.upsertBook(
            BookEntity(
                uriString = uriStr,
                title = "Dashed Line Test",
                pageCount = 1,
                sourcePageCount = 1
            )
        )
        val shapeId = dao.insertShape(
            ShapeEntity(
                bookUri = uriStr,
                pageIndex = 0,
                shapeType = ShapeType.DASHED_LINE.key,
                startX = 0.15f,
                startY = 0.40f,
                endX = 0.85f,
                endY = 0.40f,
                colorKey = PenColor.COBALT.key,
                rotationDegrees = 30f
            )
        )

        val stored = dao.getShapesForBookOnce(uriStr).single()
        assertEquals(shapeId, stored.id)
        assertEquals(ShapeType.DASHED_LINE.key, stored.shapeType)
        assertEquals(30f, stored.toDisplayOrientation(90).rotationDegrees, 0.001f)

        val writer = PdfAnnotationWriter(context)
        val saveResult = writer.writeAnnotatedPdf(
            sourceUriString = uriStr,
            destUriString = uriStr,
            highlights = emptyList(),
            shapes = listOf(stored),
            penStrokes = emptyList(),
            notes = emptyList()
        )
        assertTrue(saveResult.exceptionOrNull()?.stackTraceToString() ?: "ok", saveResult.isSuccess)

        PDDocument.load(tempPdf).use { loaded ->
            val ann = loaded.getPage(0).annotations.single()
            assertEquals("${PdfAnnotationWriter.SIDECAR_ANNOTATION_PREFIX}sh_$shapeId", ann.annotationName)
            assertTrue(ann.isPrinted)
            val streamBytes = ann.normalAppearanceStream.contents.use { it.readBytes() }
            val streamText = String(streamBytes, Charsets.ISO_8859_1)
            // Verify PDF line dash pattern operator ("[...] 0 d") was written into the appearance stream
            assertTrue("Expected dash pattern operator in PDF stream: $streamText", streamText.contains("] 0 d"))
        }

        tempPdf.delete()
    }
}





