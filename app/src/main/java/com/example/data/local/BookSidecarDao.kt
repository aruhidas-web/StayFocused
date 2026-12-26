package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookSidecarDao {

    @Query(
        """
        SELECT b.*,
          (SELECT COUNT(*) FROM highlights h WHERE h.bookUri = b.uriString) AS highlightCount,
          (SELECT COUNT(*) FROM page_notes n WHERE n.bookUri = b.uriString) AS noteCount,
          (SELECT COUNT(*) FROM shapes s WHERE s.bookUri = b.uriString) AS shapeCount,
          (SELECT COUNT(*) FROM pen_strokes p WHERE p.bookUri = b.uriString) AS penStrokeCount,
          (SELECT COUNT(*) FROM text_notes t WHERE t.bookUri = b.uriString) AS textNoteCount,
          (SELECT COUNT(*) FROM masks m WHERE m.bookUri = b.uriString) AS maskCount,
          (SELECT COUNT(*) FROM snipped_images si WHERE si.bookUri = b.uriString) AS snippedImageCount,
          (SELECT COUNT(*) FROM waveforms w WHERE w.bookUri = b.uriString) AS waveformCount
        FROM books b
        ORDER BY b.lastOpenedAt DESC
        """
    )
    fun observeBooksWithCounts(): Flow<List<BookWithCounts>>

    @Query("SELECT * FROM books WHERE uriString = :uriString LIMIT 1")
    fun observeBook(uriString: String): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE uriString = :uriString LIMIT 1")
    suspend fun getBook(uriString: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: BookEntity)

    @Query("UPDATE books SET lastReadPage = :pageIndex, lastOpenedAt = :lastOpenedAt WHERE uriString = :uriString")
    suspend fun updateReadingProgress(uriString: String, pageIndex: Int, lastOpenedAt: Long)

    @Query("UPDATE books SET hasUnsavedChanges = :unsaved WHERE uriString = :uriString")
    suspend fun setUnsavedChanges(uriString: String, unsaved: Boolean)

    @Query("UPDATE books SET defaultPageColorArgb = :colorArgb WHERE uriString = :uriString")
    suspend fun updateDefaultPageColor(uriString: String, colorArgb: Int)

    @Query("UPDATE books SET rotationDegrees = :rotationDegrees WHERE uriString = :uriString")
    suspend fun updateBookRotation(uriString: String, rotationDegrees: Int)

    @Query(
        """
        UPDATE books
        SET pageCount = :totalPages,
            sourcePageCount = :sourcePages,
            hasBakedAnnotations = :baked,
            hasUnsavedChanges = :unsaved,
            rotationDegrees = :rotationDegrees,
            lastOpenedAt = :lastOpenedAt
        WHERE uriString = :uriString
        """
    )
    suspend fun updatePdfSaveState(
        uriString: String,
        totalPages: Int,
        sourcePages: Int,
        baked: Boolean,
        unsaved: Boolean,
        rotationDegrees: Int = 0,
        lastOpenedAt: Long
    )

    @Transaction
    suspend fun bakeRotationIntoSidecarAnnotations(bookUri: String, rotationDegrees: Int) {
        val deg = normalizeRotationDegrees(rotationDegrees)
        if (deg == 0) return
        getHighlightsForBookOnce(bookUri).forEach { updateHighlight(it.toDisplayOrientation(deg)) }
        getShapesForBookOnce(bookUri).forEach { updateShape(it.toDisplayOrientation(deg)) }
        getPenStrokesForBookOnce(bookUri).forEach { updatePenStroke(it.toDisplayOrientation(deg)) }
        getTextNotesForBookOnce(bookUri).forEach { updateTextNote(it.toDisplayOrientation(deg)) }
        getNotesForBookOnce(bookUri).forEach { updateNote(it.toDisplayOrientation(deg)) }
        getMasksForBookOnce(bookUri).forEach { updateMask(it.toDisplayOrientation(deg)) }
        getSnippedImagesForBookOnce(bookUri).forEach { updateSnippedImage(it.toDisplayOrientation(deg)) }
        getWaveformsForBookOnce(bookUri).forEach { updateWaveform(it.toDisplayOrientation(deg)) }
    }

    @Query("DELETE FROM books WHERE uriString = :uriString")
    suspend fun deleteBook(uriString: String)

    // Highlights
    @Query("SELECT * FROM highlights WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observeHighlightsForBook(bookUri: String): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getHighlightsForBookOnce(bookUri: String): List<HighlightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: HighlightEntity): Long

    @Update
    suspend fun updateHighlight(highlight: HighlightEntity)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlight(id: Long)

    // Pinned Page Notes
    @Query("SELECT * FROM page_notes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, updatedAt ASC")
    fun observeNotesForBook(bookUri: String): Flow<List<PageNoteEntity>>

    @Query("SELECT * FROM page_notes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, updatedAt ASC")
    suspend fun getNotesForBookOnce(bookUri: String): List<PageNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: PageNoteEntity): Long

    @Update
    suspend fun updateNote(note: PageNoteEntity)

    @Query("DELETE FROM page_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    // Shapes
    @Query("SELECT * FROM shapes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observeShapesForBook(bookUri: String): Flow<List<ShapeEntity>>

    @Query("SELECT * FROM shapes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getShapesForBookOnce(bookUri: String): List<ShapeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShape(shape: ShapeEntity): Long

    @Update
    suspend fun updateShape(shape: ShapeEntity)

    @Query("DELETE FROM shapes WHERE id = :id")
    suspend fun deleteShape(id: Long)

    // Pen Strokes
    @Query("SELECT * FROM pen_strokes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observePenStrokesForBook(bookUri: String): Flow<List<PenStrokeEntity>>

    @Query("SELECT * FROM pen_strokes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getPenStrokesForBookOnce(bookUri: String): List<PenStrokeEntity>

    @Query("SELECT * FROM pen_strokes WHERE bookUri = :bookUri AND pageIndex = :pageIndex ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun getLatestPenStrokeOnPage(bookUri: String, pageIndex: Int): PenStrokeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPenStroke(stroke: PenStrokeEntity): Long

    @Update
    suspend fun updatePenStroke(stroke: PenStrokeEntity)

    @Query("DELETE FROM pen_strokes WHERE id = :id")
    suspend fun deletePenStroke(id: Long)

    // Inline Page Text Notes
    @Query("SELECT * FROM text_notes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, updatedAt ASC")
    fun observeTextNotesForBook(bookUri: String): Flow<List<TextNoteEntity>>

    @Query("SELECT * FROM text_notes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, updatedAt ASC")
    suspend fun getTextNotesForBookOnce(bookUri: String): List<TextNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextNote(note: TextNoteEntity): Long

    @Update
    suspend fun updateTextNote(note: TextNoteEntity)

    @Query("DELETE FROM text_notes WHERE id = :id")
    suspend fun deleteTextNote(id: Long)

    // Masks
    @Query("SELECT * FROM masks WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observeMasksForBook(bookUri: String): Flow<List<MaskEntity>>

    @Query("SELECT * FROM masks WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getMasksForBookOnce(bookUri: String): List<MaskEntity>

    @Query("SELECT * FROM masks WHERE bookUri = :bookUri AND pageIndex = :pageIndex ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun getLatestMaskOnPage(bookUri: String, pageIndex: Int): MaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMask(mask: MaskEntity): Long

    @Update
    suspend fun updateMask(mask: MaskEntity)

    @Query("DELETE FROM masks WHERE id = :id")
    suspend fun deleteMask(id: Long)

    // Snipped Images
    @Query("SELECT * FROM snipped_images WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observeSnippedImagesForBook(bookUri: String): Flow<List<SnippedImageEntity>>

    @Query("SELECT * FROM snipped_images WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getSnippedImagesForBookOnce(bookUri: String): List<SnippedImageEntity>

    @Query("SELECT COUNT(*) FROM snipped_images WHERE imagePath = :imagePath")
    suspend fun countSnippedImagesByPath(imagePath: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippedImage(snippet: SnippedImageEntity): Long

    @Update
    suspend fun updateSnippedImage(snippet: SnippedImageEntity)

    @Query("DELETE FROM snipped_images WHERE id = :id")
    suspend fun deleteSnippedImage(id: Long)

    @Query("DELETE FROM highlights WHERE snippetId = :snippetId")
    suspend fun deleteHighlightsForSnippet(snippetId: Long)

    @Query("DELETE FROM pen_strokes WHERE snippetId = :snippetId")
    suspend fun deletePenStrokesForSnippet(snippetId: Long)

    @Query("DELETE FROM text_notes WHERE snippetId = :snippetId")
    suspend fun deleteTextNotesForSnippet(snippetId: Long)

    @Query("UPDATE highlights SET pageIndex = :pageIndex WHERE snippetId = :snippetId")
    suspend fun updateHighlightsPageForSnippet(snippetId: Long, pageIndex: Int)

    @Query("UPDATE pen_strokes SET pageIndex = :pageIndex WHERE snippetId = :snippetId")
    suspend fun updatePenStrokesPageForSnippet(snippetId: Long, pageIndex: Int)

    @Query("UPDATE text_notes SET pageIndex = :pageIndex WHERE snippetId = :snippetId")
    suspend fun updateTextNotesPageForSnippet(snippetId: Long, pageIndex: Int)

    @Transaction
    suspend fun moveSnippedImageWithAnnotationsToPage(
        snippet: SnippedImageEntity,
        targetPageIndex: Int
    ) {
        updateSnippedImage(snippet.copy(pageIndex = targetPageIndex))
        updateHighlightsPageForSnippet(snippet.id, targetPageIndex)
        updatePenStrokesPageForSnippet(snippet.id, targetPageIndex)
        updateTextNotesPageForSnippet(snippet.id, targetPageIndex)
    }

    @Transaction
    suspend fun deleteSnippedImageWithAnnotations(snippetId: Long) {
        deleteHighlightsForSnippet(snippetId)
        deletePenStrokesForSnippet(snippetId)
        deleteTextNotesForSnippet(snippetId)
        deleteSnippedImage(snippetId)
    }

    // Waveforms
    @Query("SELECT * FROM waveforms WHERE bookUri = :bookUri ORDER BY pageIndex ASC, zOrder ASC, id ASC")
    fun observeWaveformsForBook(bookUri: String): Flow<List<WaveformEntity>>

    @Query("SELECT * FROM waveforms WHERE bookUri = :bookUri ORDER BY pageIndex ASC, zOrder ASC, id ASC")
    suspend fun getWaveformsForBookOnce(bookUri: String): List<WaveformEntity>

    @Query("SELECT MAX(zOrder) FROM waveforms WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun getMaxWaveformZOrder(bookUri: String, pageIndex: Int): Int?

    @Query("SELECT MIN(zOrder) FROM waveforms WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun getMinWaveformZOrder(bookUri: String, pageIndex: Int): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaveform(waveform: WaveformEntity): Long

    @Update
    suspend fun updateWaveform(waveform: WaveformEntity)

    @Query("DELETE FROM waveforms WHERE id = :id")
    suspend fun deleteWaveform(id: Long)

    // Blank Pages
    @Query("SELECT * FROM blank_pages WHERE bookUri = :bookUri ORDER BY pageIndex ASC")
    fun observeBlankPagesForBook(bookUri: String): Flow<List<BlankPageEntity>>

    @Query("SELECT * FROM blank_pages WHERE bookUri = :bookUri ORDER BY pageIndex ASC")
    suspend fun getBlankPagesForBookOnce(bookUri: String): List<BlankPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlankPage(blankPage: BlankPageEntity): Long

    @Query("DELETE FROM blank_pages WHERE bookUri = :bookUri")
    suspend fun clearBlankPagesForBook(bookUri: String)

    @Query("DELETE FROM blank_pages WHERE id = :id")
    suspend fun deleteBlankPageById(id: Long)

    // Index shifting helpers for inserting/removing blank pages
    @Query("UPDATE highlights SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftHighlightsFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE page_notes SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftNotesFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE shapes SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftShapesFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE pen_strokes SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftPenStrokesFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE text_notes SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftTextNotesFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE blank_pages SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftBlankPagesFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE masks SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftMasksFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE snipped_images SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftSnippedImagesFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("UPDATE waveforms SET pageIndex = pageIndex + :delta WHERE bookUri = :bookUri AND pageIndex >= :fromIndex")
    suspend fun shiftWaveformsFrom(bookUri: String, fromIndex: Int, delta: Int)

    @Query("DELETE FROM highlights WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteHighlightsOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM page_notes WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteNotesOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM shapes WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteShapesOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM pen_strokes WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deletePenStrokesOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM text_notes WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteTextNotesOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM masks WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteMasksOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM snipped_images WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteSnippedImagesOnPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM waveforms WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun deleteWaveformsOnPage(bookUri: String, pageIndex: Int)

    @Query("UPDATE books SET pageCount = :newPageCount, hasUnsavedChanges = 1, lastOpenedAt = :now WHERE uriString = :bookUri")
    suspend fun updateBookPageCount(bookUri: String, newPageCount: Int, now: Long)

    @Transaction
    suspend fun insertBlankPageAt(
        bookUri: String,
        insertAtIndex: Int,
        aspectRatio: Float,
        widthPt: Float,
        heightPt: Float,
        backgroundColorArgb: Int
    ): Int {
        val book = getBook(bookUri) ?: return insertAtIndex
        val safeIndex = insertAtIndex.coerceIn(0, book.pageCount)
        shiftHighlightsFrom(bookUri, safeIndex, +1)
        shiftNotesFrom(bookUri, safeIndex, +1)
        shiftShapesFrom(bookUri, safeIndex, +1)
        shiftPenStrokesFrom(bookUri, safeIndex, +1)
        shiftTextNotesFrom(bookUri, safeIndex, +1)
        shiftMasksFrom(bookUri, safeIndex, +1)
        shiftSnippedImagesFrom(bookUri, safeIndex, +1)
        shiftWaveformsFrom(bookUri, safeIndex, +1)
        shiftBlankPagesFrom(bookUri, safeIndex, +1)

        insertBlankPage(
            BlankPageEntity(
                bookUri = bookUri,
                pageIndex = safeIndex,
                aspectRatio = aspectRatio,
                widthPt = widthPt,
                heightPt = heightPt,
                backgroundColorArgb = backgroundColorArgb
            )
        )
        updateBookPageCount(bookUri, book.pageCount + 1, System.currentTimeMillis())
        return safeIndex
    }

    @Transaction
    suspend fun removeBlankPage(blankPage: BlankPageEntity) {
        val book = getBook(blankPage.bookUri) ?: return
        val idx = blankPage.pageIndex
        deleteHighlightsOnPage(blankPage.bookUri, idx)
        deleteNotesOnPage(blankPage.bookUri, idx)
        deleteShapesOnPage(blankPage.bookUri, idx)
        deletePenStrokesOnPage(blankPage.bookUri, idx)
        deleteTextNotesOnPage(blankPage.bookUri, idx)
        deleteMasksOnPage(blankPage.bookUri, idx)
        deleteSnippedImagesOnPage(blankPage.bookUri, idx)
        deleteWaveformsOnPage(blankPage.bookUri, idx)
        deleteBlankPageById(blankPage.id)

        shiftHighlightsFrom(blankPage.bookUri, idx + 1, -1)
        shiftNotesFrom(blankPage.bookUri, idx + 1, -1)
        shiftShapesFrom(blankPage.bookUri, idx + 1, -1)
        shiftPenStrokesFrom(blankPage.bookUri, idx + 1, -1)
        shiftTextNotesFrom(blankPage.bookUri, idx + 1, -1)
        shiftMasksFrom(blankPage.bookUri, idx + 1, -1)
        shiftSnippedImagesFrom(blankPage.bookUri, idx + 1, -1)
        shiftWaveformsFrom(blankPage.bookUri, idx + 1, -1)
        shiftBlankPagesFrom(blankPage.bookUri, idx + 1, -1)

        val newCount = (book.pageCount - 1).coerceAtLeast(1)
        updateBookPageCount(blankPage.bookUri, newCount, System.currentTimeMillis())
    }
}
