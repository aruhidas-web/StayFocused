package com.example.data.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitWidthDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Creates a compact, high-readability 5-page sample PDF inside app-private storage on first launch
 * with embedded chapters and subchapters so users can explore reading, outline navigation,
 * region highlighting, drawing, and blank pages right away.
 */
class SampleBookProvisioner(private val context: Context) {

    data class SampleBookInfo(
        val uriString: String,
        val title: String,
        val pageCount: Int
    )

    suspend fun ensureSamplePdfExists(): SampleBookInfo = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "samples").apply { mkdirs() }
        val file = File(dir, "notes_on_deep_reading.pdf")
        if (!file.exists() || file.length() == 0L) {
            generateSamplePdf(file)
        }
        SampleBookInfo(
            uriString = Uri.fromFile(file).toString(),
            title = "Notes on Deep Reading",
            pageCount = PAGE_COUNT
        )
    }

    private fun generateSamplePdf(outputFile: File) {
        val document = PdfDocument()
        val pageWidth = 612
        val pageHeight = 792
        val marginX = 64f
        val contentWidth = (pageWidth - marginX * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 26, 22)
            textSize = 26f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 72, 46)
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(44, 34, 30)
            textSize = 14.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(44, 34, 30)
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 93, 79)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(200, 184, 156)
            strokeWidth = 1f
        }

        val chapters = listOf(
            ChapterPage(
                chapterLabel = "CHAPTER I  •  THE QUIET PAGE",
                outlineTitle = "I. The Quiet Page",
                title = "Notes on Deep Reading",
                subtitle = "A short field guide to calm attention, tactile marginalia, and distraction-free study.",
                sections = listOf(
                    SectionBlock(
                        heading = "1.1 Warm Paper & Contrast",
                        body = "When a reading surface sheds its chrome—toolbars, notification badges, and bright glare—the mind settles into a steadier rhythm. Warm paper tones soften contrast while preserving sharp letterforms, making longer sessions gentler on the eyes."
                    ),
                    SectionBlock(
                        heading = "1.2 Protecting Original Files",
                        body = "True marginalia belongs to the reader, not the publisher. By storing highlights, drawings, text blocks, and blank study pages in a local sidecar database, your original PDF stays untouched until you choose Save or Save As."
                    )
                )
            ),
            ChapterPage(
                chapterLabel = "CHAPTER II  •  THE ART OF MARGINALIA",
                outlineTitle = "II. The Art of Marginalia",
                title = "Marking What Matters",
                subtitle = "Why selective highlights, shapes, and brief notes outperform passive rereading.",
                sections = listOf(
                    SectionBlock(
                        heading = "2.1 Intentional Color Coding",
                        body = "Use the seven highlight colors with intention. Warm Amber marks core claims or definitions; Sage marks supporting evidence; Terracotta and Sky highlight open questions or cross-references worth revisiting later."
                    ),
                    SectionBlock(
                        heading = "2.2 Adding Study Pages",
                        body = "When a dense chapter needs extra room for derivations or summaries, insert a blank page right after the current sheet. It matches the book's paper color so your handwritten pen strokes and typed notes feel native to the volume."
                    )
                )
            ),
            ChapterPage(
                chapterLabel = "CHAPTER III  •  SIDECAR ARCHITECTURE",
                outlineTitle = "III. Sidecar Architecture",
                title = "Keeping Originals Untouched",
                subtitle = "How normalized coordinates and optional PDF baking work together.",
                sections = listOf(
                    SectionBlock(
                        heading = "3.1 Resolution-Independent Markup",
                        body = "Every highlight, geometric shape, pen path, and text block is stored in normalized page coordinates, scaling smoothly across phones, foldables, and tablets—even when you rotate the page orientation."
                    ),
                    SectionBlock(
                        heading = "3.2 Exporting With Save or Save As",
                        body = "Choose Save to write your annotations, inserted blank pages, and rotation directly into the original PDF, or Save As to produce a separate annotated copy while keeping every mark editable."
                    )
                )
            ),
            ChapterPage(
                chapterLabel = "CHAPTER IV  •  GESTURES & FLOW",
                outlineTitle = "IV. Gestures & Flow",
                title = "Navigating Without Friction",
                subtitle = "Smooth vertical scrolling, chapter jumps, and instant orientation control.",
                sections = listOf(
                    SectionBlock(
                        heading = "4.1 Continuous Vertical Scroll",
                        body = "Scroll naturally down the Y-axis from page to page in Read mode. Tap the center of any page to reveal or tuck away the floating controls, and pinch or double-tap to inspect dense diagrams."
                    ),
                    SectionBlock(
                        heading = "4.2 Direct Chapter Navigation",
                        body = "Open Contents in the top bar at any time to browse chapters and subchapters and jump directly to the exact section you need."
                    )
                )
            ),
            ChapterPage(
                chapterLabel = "CHAPTER V  •  DAY & NIGHT",
                outlineTitle = "V. Day & Night",
                title = "Sepia Light and Obsidian Dark",
                subtitle = "Adapting your paper canvas to daylight and late-evening study.",
                sections = listOf(
                    SectionBlock(
                        heading = "5.1 Daylight Sepia (#F4ECD8)",
                        body = "During daylight hours, the warm #F4ECD8 sepia canvas mirrors aged cotton rag paper—eliminating harsh blue-white glare while keeping typography crisp and inviting."
                    ),
                    SectionBlock(
                        heading = "5.2 Evening Obsidian Mode",
                        body = "At night, switching to Dark mode shifts the reading room into deep warm obsidian with softened parchment ink. Return to the shelf and tap Open PDF whenever you are ready to load your own library."
                    )
                )
            )
        )

        chapters.forEachIndexed { index, chapter ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            var y = 68f
            canvas.drawText(chapter.chapterLabel, marginX, y, captionPaint)
            y += 28f

            val titleLayout = StaticLayout.Builder
                .obtain(chapter.title, 0, chapter.title.length, titlePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.05f)
                .build()
            canvas.save()
            canvas.translate(marginX, y)
            titleLayout.draw(canvas)
            canvas.restore()
            y += titleLayout.height + 10f

            val subtitleLayout = StaticLayout.Builder
                .obtain(chapter.subtitle, 0, chapter.subtitle.length, subtitlePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(marginX, y)
            subtitleLayout.draw(canvas)
            canvas.restore()
            y += subtitleLayout.height + 18f

            canvas.drawLine(marginX, y, pageWidth - marginX, y, rulePaint)
            y += 26f

            chapter.sections.forEach { section ->
                val headLayout = StaticLayout.Builder
                    .obtain(section.heading, 0, section.heading.length, headingPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
                canvas.save()
                canvas.translate(marginX, y)
                headLayout.draw(canvas)
                canvas.restore()
                y += headLayout.height + 8f

                val paraLayout = StaticLayout.Builder
                    .obtain(section.body, 0, section.body.length, bodyPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(5f, 1.25f)
                    .build()
                canvas.save()
                canvas.translate(marginX, y)
                paraLayout.draw(canvas)
                canvas.restore()
                y += paraLayout.height + 24f
            }

            // Footer
            val footerY = pageHeight - 52f
            canvas.drawLine(marginX, footerY - 14f, pageWidth - marginX, footerY - 14f, rulePaint)
            canvas.drawText("BOOK READER  •  SAMPLE EDITION", marginX, footerY, captionPaint)
            val pageNumText = "${index + 1} / $PAGE_COUNT"
            val numWidth = captionPaint.measureText(pageNumText)
            canvas.drawText(pageNumText, pageWidth - marginX - numWidth, footerY, captionPaint)

            document.finishPage(page)
        }

        val rawBytes = ByteArrayOutputStream().use { baos ->
            document.writeTo(baos)
            document.close()
            baos.toByteArray()
        }

        // Embed real PDF chapter & subchapter outline bookmarks via PDFBox
        runCatching {
            PdfBoxRuntime.ensureInitialized(context)
            PDDocument.load(rawBytes).use { pdDoc ->
                val outline = PDDocumentOutline()
                pdDoc.documentCatalog.documentOutline = outline

                chapters.forEachIndexed { pageIdx, chapter ->
                    val pdPage = pdDoc.getPage(pageIdx)
                    val chItem = PDOutlineItem().apply {
                        title = chapter.outlineTitle
                        destination = PDPageFitWidthDestination().apply { page = pdPage }
                    }
                    chapter.sections.forEach { sec ->
                        val subItem = PDOutlineItem().apply {
                            title = sec.heading
                            destination = PDPageFitWidthDestination().apply { page = pdPage }
                        }
                        chItem.addLast(subItem)
                    }
                    chItem.openNode()
                    outline.addLast(chItem)
                }
                outline.openNode()
                pdDoc.save(outputFile)
            }
        }.onFailure {
            FileOutputStream(outputFile).use { stream ->
                stream.write(rawBytes)
            }
        }
    }

    private data class SectionBlock(
        val heading: String,
        val body: String
    )

    private data class ChapterPage(
        val chapterLabel: String,
        val outlineTitle: String,
        val title: String,
        val subtitle: String,
        val sections: List<SectionBlock>
    )

    companion object {
        private const val PAGE_COUNT = 5
    }
}
