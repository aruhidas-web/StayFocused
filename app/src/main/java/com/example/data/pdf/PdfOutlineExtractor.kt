package com.example.data.pdf

import android.content.Context
import android.net.Uri
import com.example.data.local.BlankPageEntity
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import kotlin.math.min

data class PdfChapterItem(
    val id: String,
    val title: String,
    val sourcePageIndex: Int,
    val level: Int,
    val children: List<PdfChapterItem> = emptyList()
)

fun mapSourcePageToVisualPage(
    sourcePageIndex: Int,
    blankPages: List<BlankPageEntity>
): Int {
    if (blankPages.isEmpty()) return sourcePageIndex.coerceAtLeast(0)
    var visual = sourcePageIndex.coerceAtLeast(0)
    for (bp in blankPages.sortedBy { it.pageIndex }) {
        if (bp.pageIndex <= visual) {
            visual++
        }
    }
    return visual
}

class PdfOutlineExtractor(private val context: Context) {

    suspend fun extractOutline(uriString: String): Result<List<PdfChapterItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                PdfBoxRuntime.ensureInitialized(context)
                val uri = Uri.parse(uriString)
                openInputStream(uri).use { input ->
                    PDDocument.load(input).use { document ->
                        val pageIndexMap = HashMap<COSDictionary, Int>(document.numberOfPages)
                        for (i in 0 until document.numberOfPages) {
                            pageIndexMap[document.getPage(i).cosObject] = i
                        }

                        val embedded = readEmbeddedOutline(document, pageIndexMap)
                        if (embedded.isNotEmpty()) {
                            embedded
                        } else {
                            extractHeadingsFromText(document)
                        }
                    }
                }
            }
        }

    private fun readEmbeddedOutline(
        document: PDDocument,
        pageIndexMap: Map<COSDictionary, Int>
    ): List<PdfChapterItem> {
        val outline = document.documentCatalog?.documentOutline ?: return emptyList()
        var counter = 0

        fun buildNodes(items: Iterable<PDOutlineItem>, level: Int): List<PdfChapterItem> {
            val result = mutableListOf<PdfChapterItem>()
            for (item in items) {
                val rawTitle = item.title?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                val destPage = runCatching { item.findDestinationPage(document) }.getOrNull()
                val pageIdx = destPage?.let { pageIndexMap[it.cosObject] } ?: 0
                val children = buildNodes(item.children(), level + 1)

                if (rawTitle.isNotBlank() || children.isNotEmpty()) {
                    val safeTitle = rawTitle.ifBlank { "Section ${counter + 1}" }
                    result.add(
                        PdfChapterItem(
                            id = "outline_${counter++}_${level}_$pageIdx",
                            title = safeTitle,
                            sourcePageIndex = pageIdx.coerceIn(0, (document.numberOfPages - 1).coerceAtLeast(0)),
                            level = level,
                            children = children
                        )
                    )
                }
            }
            return result
        }

        val topNodes = buildNodes(outline.children(), 0)
        // If PDF wraps the entire TOC inside a single root node with multiple child chapters, unwrap it cleanly
        return if (topNodes.size == 1 && topNodes[0].children.size >= 2) {
            fun relevel(node: PdfChapterItem, newLevel: Int): PdfChapterItem {
                return node.copy(
                    level = newLevel,
                    children = node.children.map { relevel(it, newLevel + 1) }
                )
            }
            topNodes[0].children.map { relevel(it, 0) }
        } else {
            topNodes
        }
    }

    private fun extractHeadingsFromText(document: PDDocument): List<PdfChapterItem> {
        val total = document.numberOfPages
        if (total <= 0) return emptyList()

        val maxPagesToScan = min(total, 140)
        val stripper = PDFTextStripper()

        val chapterRegex = Regex(
            "^(?:CHAPTER|Chapter|PART|Part|UNIT|Unit|MODULE|Module|BOOK|Book|SECTION|Section|APPENDIX|Appendix)\\s+(?:[IVXLCDM]+|\\d+|[A-Z])(?:\\s*[:.\\-–—•]\\s*.*|\\s+.*)?$"
        )
        val numberedChapterRegex = Regex(
            "^(\\d{1,2})\\.\\s+([A-Z][A-Za-z0-9 ,:\\-–—'’()]{2,65})$"
        )
        val subchapterRegex = Regex(
            "^(\\d{1,2}\\.\\d{1,2}(?:\\.\\d{1,2})?)\\s+([A-Za-z0-9][A-Za-z0-9 ,:\\-–—'’()]{2,75})$"
        )
        val namedSubchapterRegex = Regex(
            "^(?:Subchapter|Subsection|Lesson|Topic)\\s+(?:\\d+|[A-Z]|[IVXLCDM]+)(?:\\s*[:.\\-–—•]\\s*.*|\\s+.*)?$",
            RegexOption.IGNORE_CASE
        )

        val chapters = mutableListOf<PdfChapterItem>()
        val pendingSubchapters = mutableListOf<PdfChapterItem>()
        var currentChapterTitle: String? = null
        var currentChapterPage = 0
        var counter = 0
        val seenTitleCount = HashMap<String, Int>()

        fun flushChapter() {
            val title = currentChapterTitle ?: return
            chapters.add(
                PdfChapterItem(
                    id = "txt_ch_${counter++}_$currentChapterPage",
                    title = title,
                    sourcePageIndex = currentChapterPage,
                    level = 0,
                    children = pendingSubchapters.toList()
                )
            )
            pendingSubchapters.clear()
            currentChapterTitle = null
        }

        for (pageIdx in 0 until maxPagesToScan) {
            stripper.startPage = pageIdx + 1
            stripper.endPage = pageIdx + 1
            val text = runCatching { stripper.getText(document) }.getOrNull().orEmpty()
            if (text.isBlank()) continue

            val lines = text.lines()
                .map { it.replace(Regex("\\s+"), " ").trim() }
                .filter { it.length in 3..90 }

            for ((lineIdx, line) in lines.withIndex()) {
                val lowerKey = line.lowercase()
                val seenCount = (seenTitleCount[lowerKey] ?: 0) + 1
                seenTitleCount[lowerKey] = seenCount
                // Skip running headers repeated across 3+ pages
                if (seenCount >= 3) continue

                val isChapter = chapterRegex.matches(line) ||
                    (numberedChapterRegex.matches(line) && !line.endsWith(".") && line.split(" ").size <= 10)
                val isSubchapter = !isChapter && (
                    subchapterRegex.matches(line) ||
                        namedSubchapterRegex.matches(line)
                    )

                if (isChapter) {
                    // Combine "CHAPTER I" + next short title line when chapter label and title are separate lines
                    val nextLine = lines.getOrNull(lineIdx + 1)
                    val combinedTitle = if (
                        line.length < 32 &&
                        nextLine != null &&
                        nextLine.length in 4..60 &&
                        !chapterRegex.matches(nextLine) &&
                        !subchapterRegex.matches(nextLine) &&
                        !nextLine.endsWith(".")
                    ) {
                        "$line — $nextLine"
                    } else {
                        line
                    }

                    flushChapter()
                    currentChapterTitle = combinedTitle
                    currentChapterPage = pageIdx
                } else if (isSubchapter && !line.endsWith(".")) {
                    val sub = PdfChapterItem(
                        id = "txt_sub_${counter++}_$pageIdx",
                        title = line,
                        sourcePageIndex = pageIdx,
                        level = 1
                    )
                    if (currentChapterTitle != null) {
                        pendingSubchapters.add(sub)
                    } else {
                        chapters.add(sub.copy(level = 0))
                    }
                }
            }
        }

        flushChapter()
        return chapters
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
