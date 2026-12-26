package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.local.BlankPageEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookSidecarDao
import com.example.data.local.BookWithCounts
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SidecarDatabase
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.WaveformEntity
import com.example.data.local.WaveformSeriesSpec
import com.example.data.local.normalizeRotationDegrees
import com.example.data.local.normalizeShapeRotationDegrees
import com.example.data.local.resolvedSeries
import com.example.data.local.serializeStrokePoints
import com.example.data.local.toDisplayOrientation
import com.example.data.local.withSeries
import com.example.data.pdf.PdfAnnotationWriter
import com.example.data.pdf.PdfChapterItem
import com.example.data.pdf.PdfDocumentManager
import com.example.data.pdf.PdfOutlineExtractor
import com.example.data.pdf.PdfPageWordExtractor
import com.example.data.pdf.PdfWordBox
import com.example.data.pdf.RenderedPdfPage
import com.example.data.pdf.SampleBookProvisioner
import com.example.data.pdf.SnippetImageStore
import com.example.data.pdf.SnappedTextRect
import com.example.data.preferences.ReaderPreferencesRepository
import com.example.data.preferences.WorkspaceMode
import com.example.ui.reader.WaveformLineStyle
import com.example.ui.reader.WaveformType
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.PenColor
import com.example.ui.theme.ReaderThemeMode
import com.example.ui.theme.ShapeType
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.ArrayDeque

sealed interface PageRenderOutput {
    data class Pdf(val page: RenderedPdfPage) : PageRenderOutput
    data class Blank(val blankPage: BlankPageEntity) : PageRenderOutput
}

data class CapturedSnippetData(
    val imagePath: String,
    val imageBitmap: ImageBitmap,
    val aspectRatio: Float,
    val widthNorm: Float,
    val heightNorm: Float
)

class BookSidecarRepository(
    private val context: Context,
    private val dao: BookSidecarDao = SidecarDatabase.getInstance(context).bookSidecarDao(),
    private val prefs: ReaderPreferencesRepository = ReaderPreferencesRepository(context),
    private val pdfManager: PdfDocumentManager = PdfDocumentManager(context),
    private val annotationWriter: PdfAnnotationWriter = PdfAnnotationWriter(context),
    private val sampleProvisioner: SampleBookProvisioner = SampleBookProvisioner(context),
    private val outlineExtractor: PdfOutlineExtractor = PdfOutlineExtractor(context),
    private val wordExtractor: PdfPageWordExtractor = PdfPageWordExtractor(context),
    private val snippetStore: SnippetImageStore = SnippetImageStore(context)
) {

    val themeMode: Flow<ReaderThemeMode> = prefs.themeMode
    val hasCompletedWelcome: Flow<Boolean> = prefs.hasCompletedWelcome
    val libraryFolderUri: Flow<String?> = prefs.libraryFolderUri
    val workspaceMode: Flow<WorkspaceMode?> = prefs.workspaceMode

    fun observeShelfBooks(): Flow<List<BookWithCounts>> = dao.observeBooksWithCounts()

    fun observeBook(uriString: String): Flow<BookEntity?> = dao.observeBook(uriString)

    fun observeHighlights(bookUri: String): Flow<List<HighlightEntity>> =
        dao.observeHighlightsForBook(bookUri)

    fun observeNotes(bookUri: String): Flow<List<PageNoteEntity>> =
        dao.observeNotesForBook(bookUri)

    fun observeShapes(bookUri: String): Flow<List<ShapeEntity>> =
        dao.observeShapesForBook(bookUri)

    fun observePenStrokes(bookUri: String): Flow<List<PenStrokeEntity>> =
        dao.observePenStrokesForBook(bookUri)

    fun observeTextNotes(bookUri: String): Flow<List<TextNoteEntity>> =
        dao.observeTextNotesForBook(bookUri)

    fun observeBlankPages(bookUri: String): Flow<List<BlankPageEntity>> =
        dao.observeBlankPagesForBook(bookUri)

    fun observeMasks(bookUri: String): Flow<List<MaskEntity>> =
        dao.observeMasksForBook(bookUri)

    fun observeSnippedImages(bookUri: String): Flow<List<SnippedImageEntity>> =
        dao.observeSnippedImagesForBook(bookUri)

    fun observeWaveforms(bookUri: String): Flow<List<WaveformEntity>> =
        dao.observeWaveformsForBook(bookUri)

    fun getCachedSnippetImage(path: String): ImageBitmap? = snippetStore.getCachedImageBitmap(path)

    fun loadSnippetImageSync(path: String): ImageBitmap? = snippetStore.loadImageBitmapSync(path)

    suspend fun loadSnippetImage(path: String): ImageBitmap? = snippetStore.loadImageBitmap(path)

    suspend fun toggleThemeMode() = prefs.toggleThemeMode()

    suspend fun completeWelcomeWithFolder(treeUri: Uri): Result<Int> {
        takePersistentPermissions(treeUri)
        val scanResult = scanLibraryFolder(treeUri)
        if (scanResult.isSuccess) {
            prefs.completeWelcomeWithFolder(treeUri.toString())
        }
        return scanResult
    }

    suspend fun completeWelcomeWithBook(pdfUri: Uri): Result<BookEntity> {
        val result = registerPickedPdf(pdfUri)
        if (result.isSuccess) {
            prefs.completeWelcomeWithBook()
        }
        return result
    }

    suspend fun completeWelcomeEmptyWorkspace() {
        prefs.completeWelcomeEmptyWorkspace()
    }

    suspend fun scanLibraryFolder(treeUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val queue = ArrayDeque<Pair<String, Int>>()
            queue.add(rootDocId to 0)
            val discoveredUris = mutableListOf<Uri>()
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            val maxDepth = 4
            val maxFiles = 200

            while (queue.isNotEmpty() && discoveredUris.size < maxFiles) {
                val (folderDocId, depth) = queue.removeFirst()
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderDocId)
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                    while (cursor.moveToNext() && discoveredUris.size < maxFiles) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                        if (docId.isNullOrBlank()) continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < maxDepth) {
                                queue.add(docId to (depth + 1))
                            }
                        } else if (
                            mime.equals("application/pdf", ignoreCase = true) ||
                            name.endsWith(".pdf", ignoreCase = true)
                        ) {
                            discoveredUris.add(
                                DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            )
                        }
                    }
                }
            }

            var addedOrRefreshed = 0
            for (pdfUri in discoveredUris) {
                val uriStr = pdfUri.toString()
                val existing = dao.getBook(uriStr)
                if (existing != null && existing.pageCount > 0) {
                    addedOrRefreshed++
                } else {
                    if (registerPickedPdf(pdfUri).isSuccess) {
                        addedOrRefreshed++
                    }
                }
            }
            addedOrRefreshed
        }
    }

    suspend fun seedSampleBookIfFirstLaunch() {
        if (prefs.isSampleSeeded()) return
        val sample = sampleProvisioner.ensureSamplePdfExists()
        val existing = dao.getBook(sample.uriString)
        if (existing == null) {
            dao.upsertBook(
                BookEntity(
                    uriString = sample.uriString,
                    title = sample.title,
                    pageCount = sample.pageCount,
                    lastReadPage = 0,
                    isBuiltInSample = true,
                    sourcePageCount = sample.pageCount,
                    defaultPageColorArgb = Color.WHITE
                )
            )
        }
        prefs.markSampleSeeded()
    }

    suspend fun registerPickedPdf(pickedUri: Uri): Result<BookEntity> {
        // Make sure the PDF stays readable after the app/process restarts. If the provider
        // cannot give a persistable grant (drag & drop, share intents, some cloud providers),
        // import a private copy so the book never ends up as "Original PDF unavailable".
        val uri = ensureDurableAccess(pickedUri).getOrElse { return Result.failure(it) }

        val uriString = uri.toString()
        val metadataResult = pdfManager.inspectMetadata(uriString)
        return metadataResult.map { meta ->
            val existing = dao.getBook(uriString)
            val unbakedBlanks = if (existing != null) dao.getBlankPagesForBookOnce(uriString).size else 0
            val now = System.currentTimeMillis()
            val entity = if (existing != null) {
                existing.copy(
                    title = meta.title,
                    pageCount = meta.pageCount + unbakedBlanks,
                    sourcePageCount = meta.pageCount,
                    defaultPageColorArgb = meta.defaultPageColorArgb,
                    lastOpenedAt = now
                )
            } else {
                BookEntity(
                    uriString = uriString,
                    title = meta.title,
                    pageCount = meta.pageCount,
                    lastReadPage = 0,
                    isBuiltInSample = false,
                    lastOpenedAt = now,
                    createdAt = now,
                    sourcePageCount = meta.pageCount,
                    defaultPageColorArgb = meta.defaultPageColorArgb
                )
            }
            dao.upsertBook(entity)
            entity
        }
    }

    /** Returns true when a persistable grant is (now) held for [uri]. */
    private fun takePersistentPermissions(uri: Uri): Boolean {
        if (uri.scheme != "content") return true
        if (hasPersistedGrant(uri)) return true
        val attempts = intArrayOf(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        for (flags in attempts) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, flags)
                return true
            } catch (_: SecurityException) {
                // try the next, weaker flag set
            } catch (_: UnsupportedOperationException) {
                return false
            }
        }
        return hasPersistedGrant(uri)
    }

    private fun hasPersistedGrant(uri: Uri): Boolean {
        val target = uri.toString()
        return context.contentResolver.persistedUriPermissions.any {
            it.isReadPermission && it.uri.toString() == target
        }
    }

    /**
     * Tree-based document URIs (from the library folder) are covered by the tree grant, and
     * file:// / app-private URIs never expire. Everything else must hold its own persistable
     * grant, otherwise it is copied into app storage.
     */
    private suspend fun ensureDurableAccess(uri: Uri): Result<Uri> = withContext(Dispatchers.IO) {
        if (uri.scheme != "content") return@withContext Result.success(uri)
        if (isCoveredByPersistedTree(uri)) return@withContext Result.success(uri)
        if (takePersistentPermissions(uri)) return@withContext Result.success(uri)
        importPrivateCopy(uri)
    }

    private fun isCoveredByPersistedTree(uri: Uri): Boolean {
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return false
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        if (treeId == null) return false
        return context.contentResolver.persistedUriPermissions.any { perm ->
            val permTree = runCatching { DocumentsContract.getTreeDocumentId(perm.uri) }.getOrNull()
            perm.isReadPermission && permTree != null && uri.authority == perm.uri.authority &&
                (docId == permTree || docId.startsWith("$permTree/"))
        }
    }

    private fun importPrivateCopy(source: Uri): Result<Uri> = runCatching {
        val dir = File(context.filesDir, "library").apply { mkdirs() }
        val safeName = pdfManager.resolveDisplayName(source)
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .take(80)
            .ifBlank { "book" }
        val key = Integer.toHexString(source.toString().hashCode())
        val target = File(dir, "${key}_$safeName.pdf")
        if (!target.exists() || target.length() == 0L) {
            val tmp = File(dir, "${target.name}.part")
            val input = context.contentResolver.openInputStream(source)
                ?: throw java.io.FileNotFoundException("Unable to open the selected PDF.")
            input.use { ins -> tmp.outputStream().buffered(64 * 1024).use { out -> ins.copyTo(out, 64 * 1024) } }
            if (!tmp.renameTo(target)) {
                tmp.delete()
                throw java.io.IOException("Could not store a copy of the PDF.")
            }
        }
        Uri.fromFile(target)
    }

    suspend fun relinkBookUri(oldUriString: String, newUri: Uri): Result<String> {
        val registered = registerPickedPdf(newUri)
        if (registered.isFailure) return Result.failure(registered.exceptionOrNull()!!)
        val newUriString = registered.getOrThrow().uriString
        if (newUriString == oldUriString) return Result.success(newUriString)

        val oldBook = dao.getBook(oldUriString)
        val updated = registered.getOrThrow().copy(
            lastReadPage = oldBook?.lastReadPage ?: 0,
            hasBakedAnnotations = oldBook?.hasBakedAnnotations ?: false,
            hasUnsavedChanges = oldBook?.hasUnsavedChanges ?: false
        )
        dao.upsertBook(updated)
        return Result.success(newUriString)
    }

    suspend fun extractChapters(uriString: String): Result<List<PdfChapterItem>> {
        return outlineExtractor.extractOutline(uriString)
    }

    suspend fun rotateBookClockwise(uriString: String): Int {
        val current = dao.getBook(uriString)?.rotationDegrees ?: 0
        val next = normalizeRotationDegrees(current + 90)
        dao.updateBookRotation(uriString, next)
        if (next != 0) {
            dao.setUnsavedChanges(uriString, true)
        }
        return next
    }

    fun getCachedRenderedPage(
        uriString: String,
        pageIndex: Int,
        targetWidthPx: Int,
        filterSidecarAnnotations: Boolean,
        rotationDegrees: Int,
        blanks: List<BlankPageEntity>
    ): PageRenderOutput? {
        val matchingBlank = blanks.firstOrNull { it.pageIndex == pageIndex }
        if (matchingBlank != null) {
            return PageRenderOutput.Blank(matchingBlank)
        }
        val sourcePdfPageIndex = (pageIndex - blanks.count { it.pageIndex < pageIndex }).coerceAtLeast(0)
        val cached = pdfManager.getCachedPage(
            uriString = uriString,
            pageIndex = sourcePdfPageIndex,
            targetWidthPx = targetWidthPx,
            filterSidecarAnnotations = filterSidecarAnnotations,
            rotationDegrees = rotationDegrees
        ) ?: return null
        return PageRenderOutput.Pdf(cached)
    }

    fun getCachedPageWords(
        uriString: String,
        visualPageIndex: Int,
        blanks: List<BlankPageEntity>
    ): List<PdfWordBox>? {
        if (blanks.any { it.pageIndex == visualPageIndex }) return emptyList()
        val sourcePdfPageIndex = (visualPageIndex - blanks.count { it.pageIndex < visualPageIndex }).coerceAtLeast(0)
        return wordExtractor.getCachedWords(uriString, sourcePdfPageIndex)
    }

    suspend fun renderPage(
        uriString: String,
        pageIndex: Int,
        targetWidthPx: Int,
        filterSidecarAnnotations: Boolean,
        rotationDegrees: Int = 0
    ): Result<PageRenderOutput> {
        val blanks = dao.getBlankPagesForBookOnce(uriString)
        val matchingBlank = blanks.firstOrNull { it.pageIndex == pageIndex }
        if (matchingBlank != null) {
            return Result.success(PageRenderOutput.Blank(matchingBlank))
        }

        val sourcePdfPageIndex = (pageIndex - blanks.count { it.pageIndex < pageIndex }).coerceAtLeast(0)
        val result = pdfManager.renderPage(
            uriString = uriString,
            pageIndex = sourcePdfPageIndex,
            targetWidthPx = targetWidthPx,
            filterSidecarAnnotations = filterSidecarAnnotations,
            rotationDegrees = rotationDegrees,
            detectBackgroundColor = (sourcePdfPageIndex == 0)
        )
        if (sourcePdfPageIndex == 0) {
            result.getOrNull()?.let { rendered ->
                dao.updateDefaultPageColor(uriString, rendered.backgroundColorArgb)
            }
        }
        return result.map { PageRenderOutput.Pdf(it) }
    }

    suspend fun extractPageWords(uriString: String, visualPageIndex: Int): Result<List<PdfWordBox>> {
        val blanks = dao.getBlankPagesForBookOnce(uriString)
        if (blanks.any { it.pageIndex == visualPageIndex }) {
            return Result.success(emptyList())
        }
        val sourcePdfPageIndex = (visualPageIndex - blanks.count { it.pageIndex < visualPageIndex }).coerceAtLeast(0)
        return wordExtractor.extractWords(uriString, sourcePdfPageIndex)
    }

    suspend fun updateReadingProgress(uriString: String, pageIndex: Int) {
        dao.updateReadingProgress(
            uriString = uriString,
            pageIndex = pageIndex,
            lastOpenedAt = System.currentTimeMillis()
        )
    }

    suspend fun removeBookSidecar(uriString: String) {
        val snippetPaths = dao.getSnippedImagesForBookOnce(uriString).map { it.imagePath }.distinct()
        pdfManager.evictBook(uriString)
        wordExtractor.evictBook(uriString)
        dao.deleteBook(uriString)
        snippetPaths.forEach { path ->
            val remaining = dao.countSnippedImagesByPath(path)
            snippetStore.deleteFileIfUnreferenced(path, remaining)
        }
    }

    // Blank Pages
    suspend fun insertBlankPageAfter(
        bookUri: String,
        currentPageIndex: Int,
        aspectRatio: Float,
        widthPt: Float,
        heightPt: Float,
        backgroundColorArgb: Int
    ): Int {
        pdfManager.evictBook(bookUri)
        wordExtractor.evictBook(bookUri)
        return dao.insertBlankPageAt(
            bookUri = bookUri,
            insertAtIndex = currentPageIndex + 1,
            aspectRatio = aspectRatio,
            widthPt = widthPt,
            heightPt = heightPt,
            backgroundColorArgb = backgroundColorArgb
        )
    }

    suspend fun removeBlankPage(blankPage: BlankPageEntity) {
        val pageSnippetPaths = dao.getSnippedImagesForBookOnce(blankPage.bookUri)
            .filter { it.pageIndex == blankPage.pageIndex }
            .map { it.imagePath }
            .distinct()
        pdfManager.evictBook(blankPage.bookUri)
        wordExtractor.evictBook(blankPage.bookUri)
        dao.removeBlankPage(blankPage)
        pageSnippetPaths.forEach { path ->
            val remaining = dao.countSnippedImagesByPath(path)
            snippetStore.deleteFileIfUnreferenced(path, remaining)
        }
    }

    // Highlights
    suspend fun addHighlight(
        bookUri: String,
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        color: HighlightColor,
        snippetId: Long? = null
    ): Long {
        val normLeft = minOf(left, right).coerceIn(0f, 1f)
        val normRight = maxOf(left, right).coerceIn(0f, 1f)
        val normTop = minOf(top, bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        val id = dao.insertHighlight(
            HighlightEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                left = normLeft,
                top = normTop,
                right = normRight,
                bottom = normBottom,
                colorKey = color.key,
                snippetId = snippetId
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun addHighlights(
        bookUri: String,
        pageIndex: Int,
        rects: List<SnappedTextRect>,
        color: HighlightColor,
        snippetId: Long? = null
    ): List<Long> {
        if (rects.isEmpty()) return emptyList()
        val ids = rects.map { rect ->
            val normLeft = minOf(rect.left, rect.right).coerceIn(0f, 1f)
            val normRight = maxOf(rect.left, rect.right).coerceIn(0f, 1f)
            val normTop = minOf(rect.top, rect.bottom).coerceIn(0f, 1f)
            val normBottom = maxOf(rect.top, rect.bottom).coerceIn(0f, 1f)
            dao.insertHighlight(
                HighlightEntity(
                    bookUri = bookUri,
                    pageIndex = pageIndex,
                    left = normLeft,
                    top = normTop,
                    right = normRight,
                    bottom = normBottom,
                    colorKey = color.key,
                    snippetId = snippetId
                )
            )
        }
        dao.setUnsavedChanges(bookUri, true)
        return ids
    }

    suspend fun updateHighlightColor(highlight: HighlightEntity, color: HighlightColor) {
        dao.updateHighlight(highlight.copy(colorKey = color.key))
        dao.setUnsavedChanges(highlight.bookUri, true)
    }

    suspend fun updateHighlightNote(highlight: HighlightEntity, note: String) {
        dao.updateHighlight(highlight.copy(note = note.trim()))
        dao.setUnsavedChanges(highlight.bookUri, true)
    }

    suspend fun deleteHighlight(highlight: HighlightEntity) {
        dao.deleteHighlight(highlight.id)
        dao.setUnsavedChanges(highlight.bookUri, true)
    }

    // Masks
    suspend fun addMask(
        bookUri: String,
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): Long {
        val normLeft = minOf(left, right).coerceIn(0f, 1f)
        val normRight = maxOf(left, right).coerceIn(0f, 1f)
        val normTop = minOf(top, bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        val id = dao.insertMask(
            MaskEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                left = normLeft,
                top = normTop,
                right = normRight,
                bottom = normBottom,
                isRevealed = false
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun addMasks(
        bookUri: String,
        pageIndex: Int,
        rects: List<SnappedTextRect>
    ): List<Long> {
        if (rects.isEmpty()) return emptyList()
        val ids = rects.map { rect ->
            val normLeft = minOf(rect.left, rect.right).coerceIn(0f, 1f)
            val normRight = maxOf(rect.left, rect.right).coerceIn(0f, 1f)
            val normTop = minOf(rect.top, rect.bottom).coerceIn(0f, 1f)
            val normBottom = maxOf(rect.top, rect.bottom).coerceIn(0f, 1f)
            dao.insertMask(
                MaskEntity(
                    bookUri = bookUri,
                    pageIndex = pageIndex,
                    left = normLeft,
                    top = normTop,
                    right = normRight,
                    bottom = normBottom,
                    isRevealed = false
                )
            )
        }
        dao.setUnsavedChanges(bookUri, true)
        return ids
    }

    suspend fun toggleMaskOpacity(mask: MaskEntity) {
        dao.updateMask(mask.copy(isRevealed = !mask.isRevealed))
    }

    suspend fun undoLatestMask(bookUri: String, pageIndex: Int): Boolean {
        val latest = dao.getLatestMaskOnPage(bookUri, pageIndex) ?: return false
        dao.deleteMask(latest.id)
        dao.setUnsavedChanges(bookUri, true)
        return true
    }

    suspend fun deleteMask(mask: MaskEntity) {
        dao.deleteMask(mask.id)
        dao.setUnsavedChanges(mask.bookUri, true)
    }

    // Pinned Notes
    suspend fun addPageNote(
        bookUri: String,
        pageIndex: Int,
        x: Float,
        y: Float,
        text: String
    ): Long {
        val id = dao.insertNote(
            PageNoteEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                x = x.coerceIn(0.04f, 0.96f),
                y = y.coerceIn(0.04f, 0.96f),
                text = text.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun updatePageNote(note: PageNoteEntity, text: String) {
        dao.updateNote(
            note.copy(
                text = text.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.setUnsavedChanges(note.bookUri, true)
    }

    suspend fun deletePageNote(note: PageNoteEntity) {
        dao.deleteNote(note.id)
        dao.setUnsavedChanges(note.bookUri, true)
    }

    // Inline Page Text Notes
    suspend fun addTextNote(
        bookUri: String,
        pageIndex: Int,
        x: Float,
        y: Float,
        text: String,
        color: PenColor,
        fontSizeNorm: Float,
        snippetId: Long? = null
    ): Long {
        val clampedX = if (snippetId != null) x.coerceIn(0.01f, 0.92f) else x.coerceIn(0.03f, 0.88f)
        val clampedY = if (snippetId != null) y.coerceIn(0.01f, 0.92f) else y.coerceIn(0.03f, 0.94f)
        val id = dao.insertTextNote(
            TextNoteEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                x = clampedX,
                y = clampedY,
                text = text.trim(),
                colorKey = color.key,
                fontSizeNorm = fontSizeNorm,
                snippetId = snippetId,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun updateTextNote(
        note: TextNoteEntity,
        text: String,
        color: PenColor,
        fontSizeNorm: Float
    ) {
        dao.updateTextNote(
            note.copy(
                text = text.trim(),
                colorKey = color.key,
                fontSizeNorm = fontSizeNorm,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.setUnsavedChanges(note.bookUri, true)
    }

    suspend fun moveTextNote(note: TextNoteEntity, x: Float, y: Float) {
        val clampedX = if (note.snippetId != null) x.coerceIn(0.01f, 0.94f) else x.coerceIn(0.02f, 0.88f)
        val clampedY = if (note.snippetId != null) y.coerceIn(0.01f, 0.94f) else y.coerceIn(0.02f, 0.94f)
        dao.updateTextNote(
            note.copy(
                x = clampedX,
                y = clampedY,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.setUnsavedChanges(note.bookUri, true)
    }

    suspend fun deleteTextNote(note: TextNoteEntity) {
        dao.deleteTextNote(note.id)
        dao.setUnsavedChanges(note.bookUri, true)
    }

    // Shapes
    suspend fun addShape(
        bookUri: String,
        pageIndex: Int,
        shapeType: ShapeType,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        color: PenColor,
        strokeWidthNorm: Float = 0.0045f
    ): Long {
        val id = dao.insertShape(
            ShapeEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                shapeType = shapeType.key,
                startX = startX.coerceIn(0f, 1f),
                startY = startY.coerceIn(0f, 1f),
                endX = endX.coerceIn(0f, 1f),
                endY = endY.coerceIn(0f, 1f),
                colorKey = color.key,
                strokeWidthNorm = strokeWidthNorm
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun updateShapeBounds(
        shape: ShapeEntity,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ) {
        updateShapeTransform(
            shape = shape,
            startX = startX,
            startY = startY,
            endX = endX,
            endY = endY,
            rotationDegrees = shape.rotationDegrees
        )
    }

    suspend fun updateShapeTransform(
        shape: ShapeEntity,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        rotationDegrees: Float
    ) {
        dao.updateShape(
            shape.copy(
                startX = startX.coerceIn(0f, 1f),
                startY = startY.coerceIn(0f, 1f),
                endX = endX.coerceIn(0f, 1f),
                endY = endY.coerceIn(0f, 1f),
                rotationDegrees = normalizeShapeRotationDegrees(rotationDegrees)
            )
        )
        dao.setUnsavedChanges(shape.bookUri, true)
    }

    suspend fun rotateShapeBy(shape: ShapeEntity, deltaDegrees: Float) {
        val nextAngle = normalizeShapeRotationDegrees(shape.rotationDegrees + deltaDegrees)
        dao.updateShape(shape.copy(rotationDegrees = nextAngle))
        dao.setUnsavedChanges(shape.bookUri, true)
    }

    suspend fun resetShapeRotation(shape: ShapeEntity) {
        if (shape.rotationDegrees == 0f) return
        dao.updateShape(shape.copy(rotationDegrees = 0f))
        dao.setUnsavedChanges(shape.bookUri, true)
    }

    suspend fun updateShapeColor(shape: ShapeEntity, color: PenColor) {
        dao.updateShape(shape.copy(colorKey = color.key))
        dao.setUnsavedChanges(shape.bookUri, true)
    }

    suspend fun updateShapeType(shape: ShapeEntity, shapeType: ShapeType) {
        dao.updateShape(shape.copy(shapeType = shapeType.key))
        dao.setUnsavedChanges(shape.bookUri, true)
    }

    suspend fun deleteShape(shape: ShapeEntity) {
        dao.deleteShape(shape.id)
        dao.setUnsavedChanges(shape.bookUri, true)
    }

    // Pen Strokes
    suspend fun addPenStroke(
        bookUri: String,
        pageIndex: Int,
        points: List<Pair<Float, Float>>,
        color: PenColor,
        strokeWidthNorm: Float,
        snippetId: Long? = null
    ): Long {
        if (points.isEmpty()) return -1L
        val id = dao.insertPenStroke(
            PenStrokeEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                pointsSerialized = serializeStrokePoints(points),
                colorKey = color.key,
                strokeWidthNorm = strokeWidthNorm,
                snippetId = snippetId
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun undoLatestPenStroke(bookUri: String, pageIndex: Int): Boolean {
        val latest = dao.getLatestPenStrokeOnPage(bookUri, pageIndex) ?: return false
        dao.deletePenStroke(latest.id)
        dao.setUnsavedChanges(bookUri, true)
        return true
    }

    suspend fun deletePenStroke(stroke: PenStrokeEntity) {
        dao.deletePenStroke(stroke.id)
        dao.setUnsavedChanges(stroke.bookUri, true)
    }

    // PDF Snipped Image Capture & Workspace Placement
    suspend fun captureSnippetRegion(
        bookUri: String,
        visualPageIndex: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
        filterSidecarAnnotations: Boolean,
        rotationDegrees: Int
    ): Result<CapturedSnippetData> = withContext(Dispatchers.IO) {
        val safeLeft = minOf(normLeft, normRight).coerceIn(0f, 1f)
        val safeTop = minOf(normTop, normBottom).coerceIn(0f, 1f)
        val safeRight = maxOf(normLeft, normRight).coerceIn(0f, 1f)
        val safeBottom = maxOf(normTop, normBottom).coerceIn(0f, 1f)
        val widthNorm = (safeRight - safeLeft).coerceAtLeast(0.04f)
        val heightNorm = (safeBottom - safeTop).coerceAtLeast(0.04f)

        val blanks = dao.getBlankPagesForBookOnce(bookUri)
        val matchingBlank = blanks.firstOrNull { it.pageIndex == visualPageIndex }

        val bitmapResult: Result<Bitmap> = if (matchingBlank != null) {
            runCatching {
                val baseW = 1440
                val baseH = (baseW / matchingBlank.aspectRatio.coerceIn(0.4f, 2.2f)).toInt().coerceAtLeast(100)
                val cropW = (widthNorm * baseW).toInt().coerceIn(64, 1800)
                val cropH = (heightNorm * baseH).toInt().coerceIn(64, 1800)
                Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888).also { bmp ->
                    Canvas(bmp).drawColor(matchingBlank.backgroundColorArgb)
                }
            }
        } else {
            val sourcePdfPageIndex = (visualPageIndex - blanks.count { it.pageIndex < visualPageIndex }).coerceAtLeast(0)
            pdfManager.cropHighResRegion(
                uriString = bookUri,
                pageIndex = sourcePdfPageIndex,
                normLeft = safeLeft,
                normTop = safeTop,
                normRight = safeRight,
                normBottom = safeBottom,
                filterSidecarAnnotations = filterSidecarAnnotations,
                rotationDegrees = rotationDegrees
            )
        }

        bitmapResult.fold(
            onFailure = { Result.failure(it) },
            onSuccess = { cropped ->
                val aspectRatio = (cropped.width.toFloat() / cropped.height.coerceAtLeast(1)).coerceIn(0.15f, 8f)
                val savedResult = try {
                    snippetStore.saveBitmap(cropped)
                } finally {
                    cropped.recycle()
                }
                savedResult.mapCatching { path ->
                    val imgBitmap = snippetStore.loadImageBitmapSync(path)
                        ?: error("Failed to load saved snippet image")
                    CapturedSnippetData(
                        imagePath = path,
                        imageBitmap = imgBitmap,
                        aspectRatio = aspectRatio,
                        widthNorm = widthNorm,
                        heightNorm = heightNorm
                    )
                }
            }
        )
    }

    suspend fun addSnippedImage(
        bookUri: String,
        pageIndex: Int,
        imagePath: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        aspectRatio: Float,
        rotationDegrees: Float = 0f,
        aspectLocked: Boolean = true
    ): Long {
        val normLeft = minOf(left, right).coerceIn(0f, 1f)
        val normRight = maxOf(left, right).coerceIn(0f, 1f)
        val normTop = minOf(top, bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        val id = dao.insertSnippedImage(
            SnippedImageEntity(
                bookUri = bookUri,
                pageIndex = pageIndex,
                imagePath = imagePath,
                left = normLeft,
                top = normTop,
                right = normRight,
                bottom = normBottom,
                rotationDegrees = normalizeShapeRotationDegrees(rotationDegrees),
                aspectRatio = aspectRatio.coerceIn(0.15f, 8f),
                aspectLocked = aspectLocked
            )
        )
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun updateSnippedImageTransform(
        snippet: SnippedImageEntity,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rotationDegrees: Float
    ) {
        val normLeft = minOf(left, right).coerceIn(0f, 1f)
        val normRight = maxOf(left, right).coerceIn(0f, 1f)
        val normTop = minOf(top, bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        dao.updateSnippedImage(
            snippet.copy(
                left = normLeft,
                top = normTop,
                right = normRight,
                bottom = normBottom,
                rotationDegrees = normalizeShapeRotationDegrees(rotationDegrees)
            )
        )
        dao.setUnsavedChanges(snippet.bookUri, true)
    }

    suspend fun moveSnippedImageToPage(
        snippet: SnippedImageEntity,
        targetPageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rotationDegrees: Float
    ) {
        val normLeft = minOf(left, right).coerceIn(0f, 1f)
        val normRight = maxOf(left, right).coerceIn(0f, 1f)
        val normTop = minOf(top, bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        val updated = snippet.copy(
            pageIndex = targetPageIndex,
            left = normLeft,
            top = normTop,
            right = normRight,
            bottom = normBottom,
            rotationDegrees = normalizeShapeRotationDegrees(rotationDegrees)
        )
        if (targetPageIndex == snippet.pageIndex) {
            dao.updateSnippedImage(updated)
        } else {
            dao.moveSnippedImageWithAnnotationsToPage(updated, targetPageIndex)
        }
        dao.setUnsavedChanges(snippet.bookUri, true)
    }

    suspend fun rotateSnippedImageBy(snippet: SnippedImageEntity, deltaDegrees: Float) {
        val nextAngle = normalizeShapeRotationDegrees(snippet.rotationDegrees + deltaDegrees)
        dao.updateSnippedImage(snippet.copy(rotationDegrees = nextAngle))
        dao.setUnsavedChanges(snippet.bookUri, true)
    }

    suspend fun resetSnippedImageRotation(snippet: SnippedImageEntity) {
        if (snippet.rotationDegrees == 0f) return
        dao.updateSnippedImage(snippet.copy(rotationDegrees = 0f))
        dao.setUnsavedChanges(snippet.bookUri, true)
    }

    suspend fun toggleSnippedImageAspectLock(snippet: SnippedImageEntity) {
        dao.updateSnippedImage(snippet.copy(aspectLocked = !snippet.aspectLocked))
        dao.setUnsavedChanges(snippet.bookUri, true)
    }

    suspend fun deleteSnippedImage(snippet: SnippedImageEntity) {
        dao.deleteSnippedImageWithAnnotations(snippet.id)
        dao.setUnsavedChanges(snippet.bookUri, true)
        cleanupUnreferencedSnippetFile(snippet.imagePath)
    }

    suspend fun cleanupUnreferencedSnippetFile(imagePath: String) {
        val remaining = dao.countSnippedImagesByPath(imagePath)
        snippetStore.deleteFileIfUnreferenced(imagePath, remaining)
    }

    // Mathematical & Electrical Waveforms
    suspend fun addWaveform(
        bookUri: String,
        pageIndex: Int,
        waveformType: WaveformType,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        amplitude: Float,
        cycles: Float,
        phaseDegrees: Float,
        color: PenColor,
        strokeWidthNorm: Float,
        lineStyle: WaveformLineStyle,
        showAxes: Boolean,
        rotationDegrees: Float = 0f,
        series: List<com.example.data.local.WaveformSeriesSpec>? = null
    ): Long {
        val normLeft = minOf(left, right).coerceIn(0f, 1f)
        val normRight = maxOf(left, right).coerceIn(0f, 1f)
        val normTop = minOf(top, bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        val maxZ = dao.getMaxWaveformZOrder(bookUri, pageIndex)
        val nextZ = if (maxZ == null) 0 else maxOf(0, maxZ + 1)
        val initialSeries = series?.takeIf { it.isNotEmpty() } ?: listOf(
            com.example.data.local.WaveformSeriesSpec(
                waveformType = waveformType.key,
                amplitude = amplitude,
                cycles = cycles,
                phaseDegrees = phaseDegrees,
                colorKey = color.key,
                strokeWidthNorm = strokeWidthNorm,
                lineStyle = lineStyle.key,
                isVisible = true
            )
        )
        val entity = WaveformEntity(
            bookUri = bookUri,
            pageIndex = pageIndex,
            left = normLeft,
            top = normTop,
            right = normRight,
            bottom = normBottom,
            showAxes = showAxes,
            rotationDegrees = normalizeShapeRotationDegrees(rotationDegrees),
            zOrder = nextZ
        ).withSeries(initialSeries)
        val id = dao.insertWaveform(entity)
        dao.setUnsavedChanges(bookUri, true)
        return id
    }

    suspend fun updateWaveform(waveform: WaveformEntity) {
        val normLeft = minOf(waveform.left, waveform.right).coerceIn(0f, 1f)
        val normRight = maxOf(waveform.left, waveform.right).coerceIn(0f, 1f)
        val normTop = minOf(waveform.top, waveform.bottom).coerceIn(0f, 1f)
        val normBottom = maxOf(waveform.top, waveform.bottom).coerceIn(0f, 1f)
        val cleanSeries = waveform.resolvedSeries()
        dao.updateWaveform(
            waveform.copy(
                left = normLeft,
                top = normTop,
                right = normRight,
                bottom = normBottom,
                rotationDegrees = normalizeShapeRotationDegrees(waveform.rotationDegrees)
            ).withSeries(cleanSeries)
        )
        dao.setUnsavedChanges(waveform.bookUri, true)
    }

    suspend fun updateWaveformTransform(
        waveform: WaveformEntity,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rotationDegrees: Float
    ) {
        updateWaveform(
            waveform.copy(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                rotationDegrees = rotationDegrees
            )
        )
    }

    suspend fun rotateWaveformBy(waveform: WaveformEntity, deltaDegrees: Float) {
        val nextAngle = normalizeShapeRotationDegrees(waveform.rotationDegrees + deltaDegrees)
        dao.updateWaveform(waveform.copy(rotationDegrees = nextAngle))
        dao.setUnsavedChanges(waveform.bookUri, true)
    }

    suspend fun resetWaveformRotation(waveform: WaveformEntity) {
        if (waveform.rotationDegrees == 0f) return
        dao.updateWaveform(waveform.copy(rotationDegrees = 0f))
        dao.setUnsavedChanges(waveform.bookUri, true)
    }

    suspend fun bringWaveformToFront(waveform: WaveformEntity) {
        val maxZ = dao.getMaxWaveformZOrder(waveform.bookUri, waveform.pageIndex) ?: 0
        val targetZ = maxOf(0, maxZ + 1)
        dao.updateWaveform(waveform.copy(zOrder = targetZ))
        dao.setUnsavedChanges(waveform.bookUri, true)
    }

    suspend fun sendWaveformToBack(waveform: WaveformEntity) {
        val minZ = dao.getMinWaveformZOrder(waveform.bookUri, waveform.pageIndex) ?: 0
        val targetZ = minOf(-1, minZ - 1)
        dao.updateWaveform(waveform.copy(zOrder = targetZ))
        dao.setUnsavedChanges(waveform.bookUri, true)
    }

    suspend fun deleteWaveform(waveform: WaveformEntity) {
        dao.deleteWaveform(waveform.id)
        dao.setUnsavedChanges(waveform.bookUri, true)
    }

    // Save (overwrite original PDF) & Save As (new copy)
    suspend fun saveChangesToOriginalPdf(bookUri: String): Result<Unit> {
        val book = dao.getBook(bookUri)
        val currentRotation = normalizeRotationDegrees(book?.rotationDegrees ?: 0)
        val highlights = dao.getHighlightsForBookOnce(bookUri)
        val masks = dao.getMasksForBookOnce(bookUri)
        val shapes = dao.getShapesForBookOnce(bookUri)
        val strokes = dao.getPenStrokesForBookOnce(bookUri)
        val textNotes = dao.getTextNotesForBookOnce(bookUri)
        val notes = dao.getNotesForBookOnce(bookUri)
        val blankPages = dao.getBlankPagesForBookOnce(bookUri)
        val snippedImages = dao.getSnippedImagesForBookOnce(bookUri)
        val waveforms = dao.getWaveformsForBookOnce(bookUri)

        pdfManager.evictBook(bookUri)
        wordExtractor.evictBook(bookUri)
        val writeResult = annotationWriter.writeAnnotatedPdf(
            sourceUriString = bookUri,
            destUriString = bookUri,
            highlights = highlights,
            shapes = shapes,
            penStrokes = strokes,
            notes = notes,
            blankPages = blankPages,
            textNotes = textNotes,
            rotationDegrees = currentRotation,
            masks = masks,
            snippedImages = snippedImages,
            waveforms = waveforms
        )
        return writeResult.map { finalPageCount ->
            pdfManager.evictBook(bookUri)
            wordExtractor.evictBook(bookUri)
            dao.clearBlankPagesForBook(bookUri)
            if (currentRotation != 0) {
                dao.bakeRotationIntoSidecarAnnotations(bookUri, currentRotation)
            }
            dao.updatePdfSaveState(
                uriString = bookUri,
                totalPages = finalPageCount,
                sourcePages = finalPageCount,
                baked = true,
                unsaved = false,
                rotationDegrees = 0,
                lastOpenedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun saveAsNewPdfCopy(sourceUriString: String, destUri: Uri): Result<String> {
        takePersistentPermissions(destUri)
        val destUriString = destUri.toString()

        val sourceBook = dao.getBook(sourceUriString)
        val currentRotation = normalizeRotationDegrees(sourceBook?.rotationDegrees ?: 0)
        val highlights = dao.getHighlightsForBookOnce(sourceUriString)
        val masks = dao.getMasksForBookOnce(sourceUriString)
        val shapes = dao.getShapesForBookOnce(sourceUriString)
        val strokes = dao.getPenStrokesForBookOnce(sourceUriString)
        val textNotes = dao.getTextNotesForBookOnce(sourceUriString)
        val notes = dao.getNotesForBookOnce(sourceUriString)
        val blankPages = dao.getBlankPagesForBookOnce(sourceUriString)
        val snippedImages = dao.getSnippedImagesForBookOnce(sourceUriString)
        val waveforms = dao.getWaveformsForBookOnce(sourceUriString)

        val writeResult = annotationWriter.writeAnnotatedPdf(
            sourceUriString = sourceUriString,
            destUriString = destUriString,
            highlights = highlights,
            shapes = shapes,
            penStrokes = strokes,
            notes = notes,
            blankPages = blankPages,
            textNotes = textNotes,
            rotationDegrees = currentRotation,
            masks = masks,
            snippedImages = snippedImages,
            waveforms = waveforms
        )
        if (writeResult.isFailure) {
            return Result.failure(writeResult.exceptionOrNull()!!)
        }

        val finalPageCount = writeResult.getOrThrow()
        val title = pdfManager.resolveDisplayName(destUri)
        val now = System.currentTimeMillis()

        dao.upsertBook(
            BookEntity(
                uriString = destUriString,
                title = title,
                pageCount = finalPageCount,
                lastReadPage = sourceBook?.lastReadPage ?: 0,
                isBuiltInSample = false,
                lastOpenedAt = now,
                createdAt = now,
                hasBakedAnnotations = true,
                hasUnsavedChanges = false,
                sourcePageCount = finalPageCount,
                defaultPageColorArgb = sourceBook?.defaultPageColorArgb ?: Color.WHITE,
                rotationDegrees = 0
            )
        )

        // Keep sidecar annotations editable on the newly created copy, preserving snippet grouping
        val snippetIdMap = mutableMapOf<Long, Long>()
        snippedImages.forEach { snippet ->
            val newId = dao.insertSnippedImage(
                snippet.toDisplayOrientation(currentRotation).copy(id = 0, bookUri = destUriString)
            )
            snippetIdMap[snippet.id] = newId
        }
        highlights.forEach { h ->
            dao.insertHighlight(
                h.toDisplayOrientation(currentRotation).copy(
                    id = 0,
                    bookUri = destUriString,
                    snippetId = h.snippetId?.let { snippetIdMap[it] }
                )
            )
        }
        masks.forEach { dao.insertMask(it.toDisplayOrientation(currentRotation).copy(id = 0, bookUri = destUriString)) }
        shapes.forEach { dao.insertShape(it.toDisplayOrientation(currentRotation).copy(id = 0, bookUri = destUriString)) }
        waveforms.forEach { dao.insertWaveform(it.toDisplayOrientation(currentRotation).copy(id = 0, bookUri = destUriString)) }
        strokes.forEach { s ->
            dao.insertPenStroke(
                s.toDisplayOrientation(currentRotation).copy(
                    id = 0,
                    bookUri = destUriString,
                    snippetId = s.snippetId?.let { snippetIdMap[it] }
                )
            )
        }
        textNotes.forEach { t ->
            dao.insertTextNote(
                t.toDisplayOrientation(currentRotation).copy(
                    id = 0,
                    bookUri = destUriString,
                    snippetId = t.snippetId?.let { snippetIdMap[it] }
                )
            )
        }
        notes.forEach { dao.insertNote(it.toDisplayOrientation(currentRotation).copy(id = 0, bookUri = destUriString)) }

        pdfManager.evictBook(destUriString)
        wordExtractor.evictBook(destUriString)
        return Result.success(destUriString)
    }

    companion object {
        @Volatile
        private var instance: BookSidecarRepository? = null

        fun getInstance(context: Context): BookSidecarRepository {
            return instance ?: synchronized(this) {
                instance ?: BookSidecarRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
