package com.example.`data`.local

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Float
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class BookSidecarDao_Impl(
  __db: RoomDatabase,
) : BookSidecarDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfBookEntity: EntityInsertAdapter<BookEntity>

  private val __insertAdapterOfHighlightEntity: EntityInsertAdapter<HighlightEntity>

  private val __insertAdapterOfPageNoteEntity: EntityInsertAdapter<PageNoteEntity>

  private val __insertAdapterOfShapeEntity: EntityInsertAdapter<ShapeEntity>

  private val __insertAdapterOfPenStrokeEntity: EntityInsertAdapter<PenStrokeEntity>

  private val __insertAdapterOfTextNoteEntity: EntityInsertAdapter<TextNoteEntity>

  private val __insertAdapterOfMaskEntity: EntityInsertAdapter<MaskEntity>

  private val __insertAdapterOfSnippedImageEntity: EntityInsertAdapter<SnippedImageEntity>

  private val __insertAdapterOfWaveformEntity: EntityInsertAdapter<WaveformEntity>

  private val __insertAdapterOfBlankPageEntity: EntityInsertAdapter<BlankPageEntity>

  private val __updateAdapterOfHighlightEntity: EntityDeleteOrUpdateAdapter<HighlightEntity>

  private val __updateAdapterOfPageNoteEntity: EntityDeleteOrUpdateAdapter<PageNoteEntity>

  private val __updateAdapterOfShapeEntity: EntityDeleteOrUpdateAdapter<ShapeEntity>

  private val __updateAdapterOfPenStrokeEntity: EntityDeleteOrUpdateAdapter<PenStrokeEntity>

  private val __updateAdapterOfTextNoteEntity: EntityDeleteOrUpdateAdapter<TextNoteEntity>

  private val __updateAdapterOfMaskEntity: EntityDeleteOrUpdateAdapter<MaskEntity>

  private val __updateAdapterOfSnippedImageEntity: EntityDeleteOrUpdateAdapter<SnippedImageEntity>

  private val __updateAdapterOfWaveformEntity: EntityDeleteOrUpdateAdapter<WaveformEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfBookEntity = object : EntityInsertAdapter<BookEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `books` (`uriString`,`title`,`pageCount`,`lastReadPage`,`isBuiltInSample`,`lastOpenedAt`,`createdAt`,`hasBakedAnnotations`,`hasUnsavedChanges`,`sourcePageCount`,`defaultPageColorArgb`,`rotationDegrees`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: BookEntity) {
        statement.bindText(1, entity.uriString)
        statement.bindText(2, entity.title)
        statement.bindLong(3, entity.pageCount.toLong())
        statement.bindLong(4, entity.lastReadPage.toLong())
        val _tmp: Int = if (entity.isBuiltInSample) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        statement.bindLong(6, entity.lastOpenedAt)
        statement.bindLong(7, entity.createdAt)
        val _tmp_1: Int = if (entity.hasBakedAnnotations) 1 else 0
        statement.bindLong(8, _tmp_1.toLong())
        val _tmp_2: Int = if (entity.hasUnsavedChanges) 1 else 0
        statement.bindLong(9, _tmp_2.toLong())
        statement.bindLong(10, entity.sourcePageCount.toLong())
        statement.bindLong(11, entity.defaultPageColorArgb.toLong())
        statement.bindLong(12, entity.rotationDegrees.toLong())
      }
    }
    this.__insertAdapterOfHighlightEntity = object : EntityInsertAdapter<HighlightEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `highlights` (`id`,`bookUri`,`pageIndex`,`left`,`top`,`right`,`bottom`,`colorKey`,`note`,`snippetId`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: HighlightEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.left.toDouble())
        statement.bindDouble(5, entity.top.toDouble())
        statement.bindDouble(6, entity.right.toDouble())
        statement.bindDouble(7, entity.bottom.toDouble())
        statement.bindText(8, entity.colorKey)
        statement.bindText(9, entity.note)
        val _tmpSnippetId: Long? = entity.snippetId
        if (_tmpSnippetId == null) {
          statement.bindNull(10)
        } else {
          statement.bindLong(10, _tmpSnippetId)
        }
        statement.bindLong(11, entity.createdAt)
      }
    }
    this.__insertAdapterOfPageNoteEntity = object : EntityInsertAdapter<PageNoteEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `page_notes` (`id`,`bookUri`,`pageIndex`,`x`,`y`,`text`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PageNoteEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.x.toDouble())
        statement.bindDouble(5, entity.y.toDouble())
        statement.bindText(6, entity.text)
        statement.bindLong(7, entity.updatedAt)
      }
    }
    this.__insertAdapterOfShapeEntity = object : EntityInsertAdapter<ShapeEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `shapes` (`id`,`bookUri`,`pageIndex`,`shapeType`,`startX`,`startY`,`endX`,`endY`,`colorKey`,`strokeWidthNorm`,`rotationDegrees`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ShapeEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.shapeType)
        statement.bindDouble(5, entity.startX.toDouble())
        statement.bindDouble(6, entity.startY.toDouble())
        statement.bindDouble(7, entity.endX.toDouble())
        statement.bindDouble(8, entity.endY.toDouble())
        statement.bindText(9, entity.colorKey)
        statement.bindDouble(10, entity.strokeWidthNorm.toDouble())
        statement.bindDouble(11, entity.rotationDegrees.toDouble())
        statement.bindLong(12, entity.createdAt)
      }
    }
    this.__insertAdapterOfPenStrokeEntity = object : EntityInsertAdapter<PenStrokeEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `pen_strokes` (`id`,`bookUri`,`pageIndex`,`pointsSerialized`,`colorKey`,`strokeWidthNorm`,`snippetId`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PenStrokeEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.pointsSerialized)
        statement.bindText(5, entity.colorKey)
        statement.bindDouble(6, entity.strokeWidthNorm.toDouble())
        val _tmpSnippetId: Long? = entity.snippetId
        if (_tmpSnippetId == null) {
          statement.bindNull(7)
        } else {
          statement.bindLong(7, _tmpSnippetId)
        }
        statement.bindLong(8, entity.createdAt)
      }
    }
    this.__insertAdapterOfTextNoteEntity = object : EntityInsertAdapter<TextNoteEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `text_notes` (`id`,`bookUri`,`pageIndex`,`x`,`y`,`text`,`colorKey`,`fontSizeNorm`,`snippetId`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TextNoteEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.x.toDouble())
        statement.bindDouble(5, entity.y.toDouble())
        statement.bindText(6, entity.text)
        statement.bindText(7, entity.colorKey)
        statement.bindDouble(8, entity.fontSizeNorm.toDouble())
        val _tmpSnippetId: Long? = entity.snippetId
        if (_tmpSnippetId == null) {
          statement.bindNull(9)
        } else {
          statement.bindLong(9, _tmpSnippetId)
        }
        statement.bindLong(10, entity.updatedAt)
      }
    }
    this.__insertAdapterOfMaskEntity = object : EntityInsertAdapter<MaskEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `masks` (`id`,`bookUri`,`pageIndex`,`left`,`top`,`right`,`bottom`,`isRevealed`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: MaskEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.left.toDouble())
        statement.bindDouble(5, entity.top.toDouble())
        statement.bindDouble(6, entity.right.toDouble())
        statement.bindDouble(7, entity.bottom.toDouble())
        val _tmp: Int = if (entity.isRevealed) 1 else 0
        statement.bindLong(8, _tmp.toLong())
        statement.bindLong(9, entity.createdAt)
      }
    }
    this.__insertAdapterOfSnippedImageEntity = object : EntityInsertAdapter<SnippedImageEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `snipped_images` (`id`,`bookUri`,`pageIndex`,`imagePath`,`left`,`top`,`right`,`bottom`,`rotationDegrees`,`aspectRatio`,`aspectLocked`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SnippedImageEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.imagePath)
        statement.bindDouble(5, entity.left.toDouble())
        statement.bindDouble(6, entity.top.toDouble())
        statement.bindDouble(7, entity.right.toDouble())
        statement.bindDouble(8, entity.bottom.toDouble())
        statement.bindDouble(9, entity.rotationDegrees.toDouble())
        statement.bindDouble(10, entity.aspectRatio.toDouble())
        val _tmp: Int = if (entity.aspectLocked) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        statement.bindLong(12, entity.createdAt)
      }
    }
    this.__insertAdapterOfWaveformEntity = object : EntityInsertAdapter<WaveformEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `waveforms` (`id`,`bookUri`,`pageIndex`,`waveformType`,`left`,`top`,`right`,`bottom`,`amplitude`,`cycles`,`phaseDegrees`,`colorKey`,`strokeWidthNorm`,`lineStyle`,`showAxes`,`rotationDegrees`,`zOrder`,`createdAt`,`seriesSerialized`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: WaveformEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.waveformType)
        statement.bindDouble(5, entity.left.toDouble())
        statement.bindDouble(6, entity.top.toDouble())
        statement.bindDouble(7, entity.right.toDouble())
        statement.bindDouble(8, entity.bottom.toDouble())
        statement.bindDouble(9, entity.amplitude.toDouble())
        statement.bindDouble(10, entity.cycles.toDouble())
        statement.bindDouble(11, entity.phaseDegrees.toDouble())
        statement.bindText(12, entity.colorKey)
        statement.bindDouble(13, entity.strokeWidthNorm.toDouble())
        statement.bindText(14, entity.lineStyle)
        val _tmp: Int = if (entity.showAxes) 1 else 0
        statement.bindLong(15, _tmp.toLong())
        statement.bindDouble(16, entity.rotationDegrees.toDouble())
        statement.bindLong(17, entity.zOrder.toLong())
        statement.bindLong(18, entity.createdAt)
        statement.bindText(19, entity.seriesSerialized)
      }
    }
    this.__insertAdapterOfBlankPageEntity = object : EntityInsertAdapter<BlankPageEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `blank_pages` (`id`,`bookUri`,`pageIndex`,`aspectRatio`,`widthPt`,`heightPt`,`backgroundColorArgb`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: BlankPageEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.aspectRatio.toDouble())
        statement.bindDouble(5, entity.widthPt.toDouble())
        statement.bindDouble(6, entity.heightPt.toDouble())
        statement.bindLong(7, entity.backgroundColorArgb.toLong())
        statement.bindLong(8, entity.createdAt)
      }
    }
    this.__updateAdapterOfHighlightEntity = object : EntityDeleteOrUpdateAdapter<HighlightEntity>()
        {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `highlights` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`left` = ?,`top` = ?,`right` = ?,`bottom` = ?,`colorKey` = ?,`note` = ?,`snippetId` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: HighlightEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.left.toDouble())
        statement.bindDouble(5, entity.top.toDouble())
        statement.bindDouble(6, entity.right.toDouble())
        statement.bindDouble(7, entity.bottom.toDouble())
        statement.bindText(8, entity.colorKey)
        statement.bindText(9, entity.note)
        val _tmpSnippetId: Long? = entity.snippetId
        if (_tmpSnippetId == null) {
          statement.bindNull(10)
        } else {
          statement.bindLong(10, _tmpSnippetId)
        }
        statement.bindLong(11, entity.createdAt)
        statement.bindLong(12, entity.id)
      }
    }
    this.__updateAdapterOfPageNoteEntity = object : EntityDeleteOrUpdateAdapter<PageNoteEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `page_notes` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`x` = ?,`y` = ?,`text` = ?,`updatedAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: PageNoteEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.x.toDouble())
        statement.bindDouble(5, entity.y.toDouble())
        statement.bindText(6, entity.text)
        statement.bindLong(7, entity.updatedAt)
        statement.bindLong(8, entity.id)
      }
    }
    this.__updateAdapterOfShapeEntity = object : EntityDeleteOrUpdateAdapter<ShapeEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `shapes` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`shapeType` = ?,`startX` = ?,`startY` = ?,`endX` = ?,`endY` = ?,`colorKey` = ?,`strokeWidthNorm` = ?,`rotationDegrees` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: ShapeEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.shapeType)
        statement.bindDouble(5, entity.startX.toDouble())
        statement.bindDouble(6, entity.startY.toDouble())
        statement.bindDouble(7, entity.endX.toDouble())
        statement.bindDouble(8, entity.endY.toDouble())
        statement.bindText(9, entity.colorKey)
        statement.bindDouble(10, entity.strokeWidthNorm.toDouble())
        statement.bindDouble(11, entity.rotationDegrees.toDouble())
        statement.bindLong(12, entity.createdAt)
        statement.bindLong(13, entity.id)
      }
    }
    this.__updateAdapterOfPenStrokeEntity = object : EntityDeleteOrUpdateAdapter<PenStrokeEntity>()
        {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `pen_strokes` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`pointsSerialized` = ?,`colorKey` = ?,`strokeWidthNorm` = ?,`snippetId` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: PenStrokeEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.pointsSerialized)
        statement.bindText(5, entity.colorKey)
        statement.bindDouble(6, entity.strokeWidthNorm.toDouble())
        val _tmpSnippetId: Long? = entity.snippetId
        if (_tmpSnippetId == null) {
          statement.bindNull(7)
        } else {
          statement.bindLong(7, _tmpSnippetId)
        }
        statement.bindLong(8, entity.createdAt)
        statement.bindLong(9, entity.id)
      }
    }
    this.__updateAdapterOfTextNoteEntity = object : EntityDeleteOrUpdateAdapter<TextNoteEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `text_notes` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`x` = ?,`y` = ?,`text` = ?,`colorKey` = ?,`fontSizeNorm` = ?,`snippetId` = ?,`updatedAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: TextNoteEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.x.toDouble())
        statement.bindDouble(5, entity.y.toDouble())
        statement.bindText(6, entity.text)
        statement.bindText(7, entity.colorKey)
        statement.bindDouble(8, entity.fontSizeNorm.toDouble())
        val _tmpSnippetId: Long? = entity.snippetId
        if (_tmpSnippetId == null) {
          statement.bindNull(9)
        } else {
          statement.bindLong(9, _tmpSnippetId)
        }
        statement.bindLong(10, entity.updatedAt)
        statement.bindLong(11, entity.id)
      }
    }
    this.__updateAdapterOfMaskEntity = object : EntityDeleteOrUpdateAdapter<MaskEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `masks` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`left` = ?,`top` = ?,`right` = ?,`bottom` = ?,`isRevealed` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: MaskEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindDouble(4, entity.left.toDouble())
        statement.bindDouble(5, entity.top.toDouble())
        statement.bindDouble(6, entity.right.toDouble())
        statement.bindDouble(7, entity.bottom.toDouble())
        val _tmp: Int = if (entity.isRevealed) 1 else 0
        statement.bindLong(8, _tmp.toLong())
        statement.bindLong(9, entity.createdAt)
        statement.bindLong(10, entity.id)
      }
    }
    this.__updateAdapterOfSnippedImageEntity = object :
        EntityDeleteOrUpdateAdapter<SnippedImageEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `snipped_images` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`imagePath` = ?,`left` = ?,`top` = ?,`right` = ?,`bottom` = ?,`rotationDegrees` = ?,`aspectRatio` = ?,`aspectLocked` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SnippedImageEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.imagePath)
        statement.bindDouble(5, entity.left.toDouble())
        statement.bindDouble(6, entity.top.toDouble())
        statement.bindDouble(7, entity.right.toDouble())
        statement.bindDouble(8, entity.bottom.toDouble())
        statement.bindDouble(9, entity.rotationDegrees.toDouble())
        statement.bindDouble(10, entity.aspectRatio.toDouble())
        val _tmp: Int = if (entity.aspectLocked) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        statement.bindLong(12, entity.createdAt)
        statement.bindLong(13, entity.id)
      }
    }
    this.__updateAdapterOfWaveformEntity = object : EntityDeleteOrUpdateAdapter<WaveformEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `waveforms` SET `id` = ?,`bookUri` = ?,`pageIndex` = ?,`waveformType` = ?,`left` = ?,`top` = ?,`right` = ?,`bottom` = ?,`amplitude` = ?,`cycles` = ?,`phaseDegrees` = ?,`colorKey` = ?,`strokeWidthNorm` = ?,`lineStyle` = ?,`showAxes` = ?,`rotationDegrees` = ?,`zOrder` = ?,`createdAt` = ?,`seriesSerialized` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: WaveformEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.bookUri)
        statement.bindLong(3, entity.pageIndex.toLong())
        statement.bindText(4, entity.waveformType)
        statement.bindDouble(5, entity.left.toDouble())
        statement.bindDouble(6, entity.top.toDouble())
        statement.bindDouble(7, entity.right.toDouble())
        statement.bindDouble(8, entity.bottom.toDouble())
        statement.bindDouble(9, entity.amplitude.toDouble())
        statement.bindDouble(10, entity.cycles.toDouble())
        statement.bindDouble(11, entity.phaseDegrees.toDouble())
        statement.bindText(12, entity.colorKey)
        statement.bindDouble(13, entity.strokeWidthNorm.toDouble())
        statement.bindText(14, entity.lineStyle)
        val _tmp: Int = if (entity.showAxes) 1 else 0
        statement.bindLong(15, _tmp.toLong())
        statement.bindDouble(16, entity.rotationDegrees.toDouble())
        statement.bindLong(17, entity.zOrder.toLong())
        statement.bindLong(18, entity.createdAt)
        statement.bindText(19, entity.seriesSerialized)
        statement.bindLong(20, entity.id)
      }
    }
  }

  public override suspend fun upsertBook(book: BookEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfBookEntity.insert(_connection, book)
  }

  public override suspend fun insertHighlight(highlight: HighlightEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfHighlightEntity.insertAndReturnId(_connection, highlight)
    _result
  }

  public override suspend fun insertNote(note: PageNoteEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfPageNoteEntity.insertAndReturnId(_connection, note)
    _result
  }

  public override suspend fun insertShape(shape: ShapeEntity): Long = performSuspending(__db, false,
      true) { _connection ->
    val _result: Long = __insertAdapterOfShapeEntity.insertAndReturnId(_connection, shape)
    _result
  }

  public override suspend fun insertPenStroke(stroke: PenStrokeEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfPenStrokeEntity.insertAndReturnId(_connection, stroke)
    _result
  }

  public override suspend fun insertTextNote(note: TextNoteEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfTextNoteEntity.insertAndReturnId(_connection, note)
    _result
  }

  public override suspend fun insertMask(mask: MaskEntity): Long = performSuspending(__db, false,
      true) { _connection ->
    val _result: Long = __insertAdapterOfMaskEntity.insertAndReturnId(_connection, mask)
    _result
  }

  public override suspend fun insertSnippedImage(snippet: SnippedImageEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfSnippedImageEntity.insertAndReturnId(_connection, snippet)
    _result
  }

  public override suspend fun insertWaveform(waveform: WaveformEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfWaveformEntity.insertAndReturnId(_connection, waveform)
    _result
  }

  public override suspend fun insertBlankPage(blankPage: BlankPageEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfBlankPageEntity.insertAndReturnId(_connection, blankPage)
    _result
  }

  public override suspend fun updateHighlight(highlight: HighlightEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfHighlightEntity.handle(_connection, highlight)
  }

  public override suspend fun updateNote(note: PageNoteEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __updateAdapterOfPageNoteEntity.handle(_connection, note)
  }

  public override suspend fun updateShape(shape: ShapeEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfShapeEntity.handle(_connection, shape)
  }

  public override suspend fun updatePenStroke(stroke: PenStrokeEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfPenStrokeEntity.handle(_connection, stroke)
  }

  public override suspend fun updateTextNote(note: TextNoteEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __updateAdapterOfTextNoteEntity.handle(_connection, note)
  }

  public override suspend fun updateMask(mask: MaskEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfMaskEntity.handle(_connection, mask)
  }

  public override suspend fun updateSnippedImage(snippet: SnippedImageEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfSnippedImageEntity.handle(_connection, snippet)
  }

  public override suspend fun updateWaveform(waveform: WaveformEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfWaveformEntity.handle(_connection, waveform)
  }

  public override suspend fun bakeRotationIntoSidecarAnnotations(bookUri: String,
      rotationDegrees: Int): Unit = performInTransactionSuspending(__db) {
    super@BookSidecarDao_Impl.bakeRotationIntoSidecarAnnotations(bookUri, rotationDegrees)
  }

  public override suspend fun moveSnippedImageWithAnnotationsToPage(snippet: SnippedImageEntity,
      targetPageIndex: Int): Unit = performInTransactionSuspending(__db) {
    super@BookSidecarDao_Impl.moveSnippedImageWithAnnotationsToPage(snippet, targetPageIndex)
  }

  public override suspend fun deleteSnippedImageWithAnnotations(snippetId: Long): Unit =
      performInTransactionSuspending(__db) {
    super@BookSidecarDao_Impl.deleteSnippedImageWithAnnotations(snippetId)
  }

  public override suspend fun insertBlankPageAt(
    bookUri: String,
    insertAtIndex: Int,
    aspectRatio: Float,
    widthPt: Float,
    heightPt: Float,
    backgroundColorArgb: Int,
  ): Int = performInTransactionSuspending(__db) {
    super@BookSidecarDao_Impl.insertBlankPageAt(bookUri, insertAtIndex, aspectRatio, widthPt,
        heightPt, backgroundColorArgb)
  }

  public override suspend fun removeBlankPage(blankPage: BlankPageEntity): Unit =
      performInTransactionSuspending(__db) {
    super@BookSidecarDao_Impl.removeBlankPage(blankPage)
  }

  public override fun observeBooksWithCounts(): Flow<List<BookWithCounts>> {
    val _sql: String = """
        |
        |        SELECT b.*,
        |          (SELECT COUNT(*) FROM highlights h WHERE h.bookUri = b.uriString) AS highlightCount,
        |          (SELECT COUNT(*) FROM page_notes n WHERE n.bookUri = b.uriString) AS noteCount,
        |          (SELECT COUNT(*) FROM shapes s WHERE s.bookUri = b.uriString) AS shapeCount,
        |          (SELECT COUNT(*) FROM pen_strokes p WHERE p.bookUri = b.uriString) AS penStrokeCount,
        |          (SELECT COUNT(*) FROM text_notes t WHERE t.bookUri = b.uriString) AS textNoteCount,
        |          (SELECT COUNT(*) FROM masks m WHERE m.bookUri = b.uriString) AS maskCount,
        |          (SELECT COUNT(*) FROM snipped_images si WHERE si.bookUri = b.uriString) AS snippedImageCount,
        |          (SELECT COUNT(*) FROM waveforms w WHERE w.bookUri = b.uriString) AS waveformCount
        |        FROM books b
        |        ORDER BY b.lastOpenedAt DESC
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("highlights", "page_notes", "shapes", "pen_strokes",
        "text_notes", "masks", "snipped_images", "waveforms", "books")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPageCount: Int = getColumnIndexOrThrow(_stmt, "pageCount")
        val _columnIndexOfLastReadPage: Int = getColumnIndexOrThrow(_stmt, "lastReadPage")
        val _columnIndexOfIsBuiltInSample: Int = getColumnIndexOrThrow(_stmt, "isBuiltInSample")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfHasBakedAnnotations: Int = getColumnIndexOrThrow(_stmt,
            "hasBakedAnnotations")
        val _columnIndexOfHasUnsavedChanges: Int = getColumnIndexOrThrow(_stmt, "hasUnsavedChanges")
        val _columnIndexOfSourcePageCount: Int = getColumnIndexOrThrow(_stmt, "sourcePageCount")
        val _columnIndexOfDefaultPageColorArgb: Int = getColumnIndexOrThrow(_stmt,
            "defaultPageColorArgb")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfHighlightCount: Int = getColumnIndexOrThrow(_stmt, "highlightCount")
        val _columnIndexOfNoteCount: Int = getColumnIndexOrThrow(_stmt, "noteCount")
        val _columnIndexOfShapeCount: Int = getColumnIndexOrThrow(_stmt, "shapeCount")
        val _columnIndexOfPenStrokeCount: Int = getColumnIndexOrThrow(_stmt, "penStrokeCount")
        val _columnIndexOfTextNoteCount: Int = getColumnIndexOrThrow(_stmt, "textNoteCount")
        val _columnIndexOfMaskCount: Int = getColumnIndexOrThrow(_stmt, "maskCount")
        val _columnIndexOfSnippedImageCount: Int = getColumnIndexOrThrow(_stmt, "snippedImageCount")
        val _columnIndexOfWaveformCount: Int = getColumnIndexOrThrow(_stmt, "waveformCount")
        val _result: MutableList<BookWithCounts> = mutableListOf()
        while (_stmt.step()) {
          val _item: BookWithCounts
          val _tmpHighlightCount: Int
          _tmpHighlightCount = _stmt.getLong(_columnIndexOfHighlightCount).toInt()
          val _tmpNoteCount: Int
          _tmpNoteCount = _stmt.getLong(_columnIndexOfNoteCount).toInt()
          val _tmpShapeCount: Int
          _tmpShapeCount = _stmt.getLong(_columnIndexOfShapeCount).toInt()
          val _tmpPenStrokeCount: Int
          _tmpPenStrokeCount = _stmt.getLong(_columnIndexOfPenStrokeCount).toInt()
          val _tmpTextNoteCount: Int
          _tmpTextNoteCount = _stmt.getLong(_columnIndexOfTextNoteCount).toInt()
          val _tmpMaskCount: Int
          _tmpMaskCount = _stmt.getLong(_columnIndexOfMaskCount).toInt()
          val _tmpSnippedImageCount: Int
          _tmpSnippedImageCount = _stmt.getLong(_columnIndexOfSnippedImageCount).toInt()
          val _tmpWaveformCount: Int
          _tmpWaveformCount = _stmt.getLong(_columnIndexOfWaveformCount).toInt()
          val _tmpBook: BookEntity
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPageCount: Int
          _tmpPageCount = _stmt.getLong(_columnIndexOfPageCount).toInt()
          val _tmpLastReadPage: Int
          _tmpLastReadPage = _stmt.getLong(_columnIndexOfLastReadPage).toInt()
          val _tmpIsBuiltInSample: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsBuiltInSample).toInt()
          _tmpIsBuiltInSample = _tmp != 0
          val _tmpLastOpenedAt: Long
          _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpHasBakedAnnotations: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfHasBakedAnnotations).toInt()
          _tmpHasBakedAnnotations = _tmp_1 != 0
          val _tmpHasUnsavedChanges: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfHasUnsavedChanges).toInt()
          _tmpHasUnsavedChanges = _tmp_2 != 0
          val _tmpSourcePageCount: Int
          _tmpSourcePageCount = _stmt.getLong(_columnIndexOfSourcePageCount).toInt()
          val _tmpDefaultPageColorArgb: Int
          _tmpDefaultPageColorArgb = _stmt.getLong(_columnIndexOfDefaultPageColorArgb).toInt()
          val _tmpRotationDegrees: Int
          _tmpRotationDegrees = _stmt.getLong(_columnIndexOfRotationDegrees).toInt()
          _tmpBook =
              BookEntity(_tmpUriString,_tmpTitle,_tmpPageCount,_tmpLastReadPage,_tmpIsBuiltInSample,_tmpLastOpenedAt,_tmpCreatedAt,_tmpHasBakedAnnotations,_tmpHasUnsavedChanges,_tmpSourcePageCount,_tmpDefaultPageColorArgb,_tmpRotationDegrees)
          _item =
              BookWithCounts(_tmpBook,_tmpHighlightCount,_tmpNoteCount,_tmpShapeCount,_tmpPenStrokeCount,_tmpTextNoteCount,_tmpMaskCount,_tmpSnippedImageCount,_tmpWaveformCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeBook(uriString: String): Flow<BookEntity?> {
    val _sql: String = "SELECT * FROM books WHERE uriString = ? LIMIT 1"
    return createFlow(__db, false, arrayOf("books")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uriString)
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPageCount: Int = getColumnIndexOrThrow(_stmt, "pageCount")
        val _columnIndexOfLastReadPage: Int = getColumnIndexOrThrow(_stmt, "lastReadPage")
        val _columnIndexOfIsBuiltInSample: Int = getColumnIndexOrThrow(_stmt, "isBuiltInSample")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfHasBakedAnnotations: Int = getColumnIndexOrThrow(_stmt,
            "hasBakedAnnotations")
        val _columnIndexOfHasUnsavedChanges: Int = getColumnIndexOrThrow(_stmt, "hasUnsavedChanges")
        val _columnIndexOfSourcePageCount: Int = getColumnIndexOrThrow(_stmt, "sourcePageCount")
        val _columnIndexOfDefaultPageColorArgb: Int = getColumnIndexOrThrow(_stmt,
            "defaultPageColorArgb")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _result: BookEntity?
        if (_stmt.step()) {
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPageCount: Int
          _tmpPageCount = _stmt.getLong(_columnIndexOfPageCount).toInt()
          val _tmpLastReadPage: Int
          _tmpLastReadPage = _stmt.getLong(_columnIndexOfLastReadPage).toInt()
          val _tmpIsBuiltInSample: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsBuiltInSample).toInt()
          _tmpIsBuiltInSample = _tmp != 0
          val _tmpLastOpenedAt: Long
          _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpHasBakedAnnotations: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfHasBakedAnnotations).toInt()
          _tmpHasBakedAnnotations = _tmp_1 != 0
          val _tmpHasUnsavedChanges: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfHasUnsavedChanges).toInt()
          _tmpHasUnsavedChanges = _tmp_2 != 0
          val _tmpSourcePageCount: Int
          _tmpSourcePageCount = _stmt.getLong(_columnIndexOfSourcePageCount).toInt()
          val _tmpDefaultPageColorArgb: Int
          _tmpDefaultPageColorArgb = _stmt.getLong(_columnIndexOfDefaultPageColorArgb).toInt()
          val _tmpRotationDegrees: Int
          _tmpRotationDegrees = _stmt.getLong(_columnIndexOfRotationDegrees).toInt()
          _result =
              BookEntity(_tmpUriString,_tmpTitle,_tmpPageCount,_tmpLastReadPage,_tmpIsBuiltInSample,_tmpLastOpenedAt,_tmpCreatedAt,_tmpHasBakedAnnotations,_tmpHasUnsavedChanges,_tmpSourcePageCount,_tmpDefaultPageColorArgb,_tmpRotationDegrees)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getBook(uriString: String): BookEntity? {
    val _sql: String = "SELECT * FROM books WHERE uriString = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uriString)
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPageCount: Int = getColumnIndexOrThrow(_stmt, "pageCount")
        val _columnIndexOfLastReadPage: Int = getColumnIndexOrThrow(_stmt, "lastReadPage")
        val _columnIndexOfIsBuiltInSample: Int = getColumnIndexOrThrow(_stmt, "isBuiltInSample")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfHasBakedAnnotations: Int = getColumnIndexOrThrow(_stmt,
            "hasBakedAnnotations")
        val _columnIndexOfHasUnsavedChanges: Int = getColumnIndexOrThrow(_stmt, "hasUnsavedChanges")
        val _columnIndexOfSourcePageCount: Int = getColumnIndexOrThrow(_stmt, "sourcePageCount")
        val _columnIndexOfDefaultPageColorArgb: Int = getColumnIndexOrThrow(_stmt,
            "defaultPageColorArgb")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _result: BookEntity?
        if (_stmt.step()) {
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPageCount: Int
          _tmpPageCount = _stmt.getLong(_columnIndexOfPageCount).toInt()
          val _tmpLastReadPage: Int
          _tmpLastReadPage = _stmt.getLong(_columnIndexOfLastReadPage).toInt()
          val _tmpIsBuiltInSample: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsBuiltInSample).toInt()
          _tmpIsBuiltInSample = _tmp != 0
          val _tmpLastOpenedAt: Long
          _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpHasBakedAnnotations: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfHasBakedAnnotations).toInt()
          _tmpHasBakedAnnotations = _tmp_1 != 0
          val _tmpHasUnsavedChanges: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfHasUnsavedChanges).toInt()
          _tmpHasUnsavedChanges = _tmp_2 != 0
          val _tmpSourcePageCount: Int
          _tmpSourcePageCount = _stmt.getLong(_columnIndexOfSourcePageCount).toInt()
          val _tmpDefaultPageColorArgb: Int
          _tmpDefaultPageColorArgb = _stmt.getLong(_columnIndexOfDefaultPageColorArgb).toInt()
          val _tmpRotationDegrees: Int
          _tmpRotationDegrees = _stmt.getLong(_columnIndexOfRotationDegrees).toInt()
          _result =
              BookEntity(_tmpUriString,_tmpTitle,_tmpPageCount,_tmpLastReadPage,_tmpIsBuiltInSample,_tmpLastOpenedAt,_tmpCreatedAt,_tmpHasBakedAnnotations,_tmpHasUnsavedChanges,_tmpSourcePageCount,_tmpDefaultPageColorArgb,_tmpRotationDegrees)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeHighlightsForBook(bookUri: String): Flow<List<HighlightEntity>> {
    val _sql: String =
        "SELECT * FROM highlights WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("highlights")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<HighlightEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HighlightEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              HighlightEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpColorKey,_tmpNote,_tmpSnippetId,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getHighlightsForBookOnce(bookUri: String): List<HighlightEntity> {
    val _sql: String =
        "SELECT * FROM highlights WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<HighlightEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HighlightEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              HighlightEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpColorKey,_tmpNote,_tmpSnippetId,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeNotesForBook(bookUri: String): Flow<List<PageNoteEntity>> {
    val _sql: String =
        "SELECT * FROM page_notes WHERE bookUri = ? ORDER BY pageIndex ASC, updatedAt ASC"
    return createFlow(__db, false, arrayOf("page_notes")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfX: Int = getColumnIndexOrThrow(_stmt, "x")
        val _columnIndexOfY: Int = getColumnIndexOrThrow(_stmt, "y")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<PageNoteEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PageNoteEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpX: Float
          _tmpX = _stmt.getDouble(_columnIndexOfX).toFloat()
          val _tmpY: Float
          _tmpY = _stmt.getDouble(_columnIndexOfY).toFloat()
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              PageNoteEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpX,_tmpY,_tmpText,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getNotesForBookOnce(bookUri: String): List<PageNoteEntity> {
    val _sql: String =
        "SELECT * FROM page_notes WHERE bookUri = ? ORDER BY pageIndex ASC, updatedAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfX: Int = getColumnIndexOrThrow(_stmt, "x")
        val _columnIndexOfY: Int = getColumnIndexOrThrow(_stmt, "y")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<PageNoteEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PageNoteEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpX: Float
          _tmpX = _stmt.getDouble(_columnIndexOfX).toFloat()
          val _tmpY: Float
          _tmpY = _stmt.getDouble(_columnIndexOfY).toFloat()
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              PageNoteEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpX,_tmpY,_tmpText,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeShapesForBook(bookUri: String): Flow<List<ShapeEntity>> {
    val _sql: String =
        "SELECT * FROM shapes WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("shapes")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfShapeType: Int = getColumnIndexOrThrow(_stmt, "shapeType")
        val _columnIndexOfStartX: Int = getColumnIndexOrThrow(_stmt, "startX")
        val _columnIndexOfStartY: Int = getColumnIndexOrThrow(_stmt, "startY")
        val _columnIndexOfEndX: Int = getColumnIndexOrThrow(_stmt, "endX")
        val _columnIndexOfEndY: Int = getColumnIndexOrThrow(_stmt, "endY")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<ShapeEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ShapeEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpShapeType: String
          _tmpShapeType = _stmt.getText(_columnIndexOfShapeType)
          val _tmpStartX: Float
          _tmpStartX = _stmt.getDouble(_columnIndexOfStartX).toFloat()
          val _tmpStartY: Float
          _tmpStartY = _stmt.getDouble(_columnIndexOfStartY).toFloat()
          val _tmpEndX: Float
          _tmpEndX = _stmt.getDouble(_columnIndexOfEndX).toFloat()
          val _tmpEndY: Float
          _tmpEndY = _stmt.getDouble(_columnIndexOfEndY).toFloat()
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpRotationDegrees: Float
          _tmpRotationDegrees = _stmt.getDouble(_columnIndexOfRotationDegrees).toFloat()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              ShapeEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpShapeType,_tmpStartX,_tmpStartY,_tmpEndX,_tmpEndY,_tmpColorKey,_tmpStrokeWidthNorm,_tmpRotationDegrees,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getShapesForBookOnce(bookUri: String): List<ShapeEntity> {
    val _sql: String =
        "SELECT * FROM shapes WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfShapeType: Int = getColumnIndexOrThrow(_stmt, "shapeType")
        val _columnIndexOfStartX: Int = getColumnIndexOrThrow(_stmt, "startX")
        val _columnIndexOfStartY: Int = getColumnIndexOrThrow(_stmt, "startY")
        val _columnIndexOfEndX: Int = getColumnIndexOrThrow(_stmt, "endX")
        val _columnIndexOfEndY: Int = getColumnIndexOrThrow(_stmt, "endY")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<ShapeEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ShapeEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpShapeType: String
          _tmpShapeType = _stmt.getText(_columnIndexOfShapeType)
          val _tmpStartX: Float
          _tmpStartX = _stmt.getDouble(_columnIndexOfStartX).toFloat()
          val _tmpStartY: Float
          _tmpStartY = _stmt.getDouble(_columnIndexOfStartY).toFloat()
          val _tmpEndX: Float
          _tmpEndX = _stmt.getDouble(_columnIndexOfEndX).toFloat()
          val _tmpEndY: Float
          _tmpEndY = _stmt.getDouble(_columnIndexOfEndY).toFloat()
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpRotationDegrees: Float
          _tmpRotationDegrees = _stmt.getDouble(_columnIndexOfRotationDegrees).toFloat()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              ShapeEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpShapeType,_tmpStartX,_tmpStartY,_tmpEndX,_tmpEndY,_tmpColorKey,_tmpStrokeWidthNorm,_tmpRotationDegrees,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observePenStrokesForBook(bookUri: String): Flow<List<PenStrokeEntity>> {
    val _sql: String =
        "SELECT * FROM pen_strokes WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("pen_strokes")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfPointsSerialized: Int = getColumnIndexOrThrow(_stmt, "pointsSerialized")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<PenStrokeEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PenStrokeEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpPointsSerialized: String
          _tmpPointsSerialized = _stmt.getText(_columnIndexOfPointsSerialized)
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              PenStrokeEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpPointsSerialized,_tmpColorKey,_tmpStrokeWidthNorm,_tmpSnippetId,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPenStrokesForBookOnce(bookUri: String): List<PenStrokeEntity> {
    val _sql: String =
        "SELECT * FROM pen_strokes WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfPointsSerialized: Int = getColumnIndexOrThrow(_stmt, "pointsSerialized")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<PenStrokeEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PenStrokeEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpPointsSerialized: String
          _tmpPointsSerialized = _stmt.getText(_columnIndexOfPointsSerialized)
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              PenStrokeEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpPointsSerialized,_tmpColorKey,_tmpStrokeWidthNorm,_tmpSnippetId,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getLatestPenStrokeOnPage(bookUri: String, pageIndex: Int):
      PenStrokeEntity? {
    val _sql: String =
        "SELECT * FROM pen_strokes WHERE bookUri = ? AND pageIndex = ? ORDER BY createdAt DESC, id DESC LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfPointsSerialized: Int = getColumnIndexOrThrow(_stmt, "pointsSerialized")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: PenStrokeEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpPointsSerialized: String
          _tmpPointsSerialized = _stmt.getText(_columnIndexOfPointsSerialized)
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result =
              PenStrokeEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpPointsSerialized,_tmpColorKey,_tmpStrokeWidthNorm,_tmpSnippetId,_tmpCreatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeTextNotesForBook(bookUri: String): Flow<List<TextNoteEntity>> {
    val _sql: String =
        "SELECT * FROM text_notes WHERE bookUri = ? ORDER BY pageIndex ASC, updatedAt ASC"
    return createFlow(__db, false, arrayOf("text_notes")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfX: Int = getColumnIndexOrThrow(_stmt, "x")
        val _columnIndexOfY: Int = getColumnIndexOrThrow(_stmt, "y")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfFontSizeNorm: Int = getColumnIndexOrThrow(_stmt, "fontSizeNorm")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<TextNoteEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TextNoteEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpX: Float
          _tmpX = _stmt.getDouble(_columnIndexOfX).toFloat()
          val _tmpY: Float
          _tmpY = _stmt.getDouble(_columnIndexOfY).toFloat()
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpFontSizeNorm: Float
          _tmpFontSizeNorm = _stmt.getDouble(_columnIndexOfFontSizeNorm).toFloat()
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              TextNoteEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpX,_tmpY,_tmpText,_tmpColorKey,_tmpFontSizeNorm,_tmpSnippetId,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getTextNotesForBookOnce(bookUri: String): List<TextNoteEntity> {
    val _sql: String =
        "SELECT * FROM text_notes WHERE bookUri = ? ORDER BY pageIndex ASC, updatedAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfX: Int = getColumnIndexOrThrow(_stmt, "x")
        val _columnIndexOfY: Int = getColumnIndexOrThrow(_stmt, "y")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfFontSizeNorm: Int = getColumnIndexOrThrow(_stmt, "fontSizeNorm")
        val _columnIndexOfSnippetId: Int = getColumnIndexOrThrow(_stmt, "snippetId")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<TextNoteEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TextNoteEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpX: Float
          _tmpX = _stmt.getDouble(_columnIndexOfX).toFloat()
          val _tmpY: Float
          _tmpY = _stmt.getDouble(_columnIndexOfY).toFloat()
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpFontSizeNorm: Float
          _tmpFontSizeNorm = _stmt.getDouble(_columnIndexOfFontSizeNorm).toFloat()
          val _tmpSnippetId: Long?
          if (_stmt.isNull(_columnIndexOfSnippetId)) {
            _tmpSnippetId = null
          } else {
            _tmpSnippetId = _stmt.getLong(_columnIndexOfSnippetId)
          }
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              TextNoteEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpX,_tmpY,_tmpText,_tmpColorKey,_tmpFontSizeNorm,_tmpSnippetId,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeMasksForBook(bookUri: String): Flow<List<MaskEntity>> {
    val _sql: String = "SELECT * FROM masks WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("masks")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfIsRevealed: Int = getColumnIndexOrThrow(_stmt, "isRevealed")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<MaskEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MaskEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpIsRevealed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsRevealed).toInt()
          _tmpIsRevealed = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              MaskEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpIsRevealed,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getMasksForBookOnce(bookUri: String): List<MaskEntity> {
    val _sql: String = "SELECT * FROM masks WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfIsRevealed: Int = getColumnIndexOrThrow(_stmt, "isRevealed")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<MaskEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MaskEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpIsRevealed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsRevealed).toInt()
          _tmpIsRevealed = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              MaskEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpIsRevealed,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getLatestMaskOnPage(bookUri: String, pageIndex: Int): MaskEntity? {
    val _sql: String =
        "SELECT * FROM masks WHERE bookUri = ? AND pageIndex = ? ORDER BY createdAt DESC, id DESC LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfIsRevealed: Int = getColumnIndexOrThrow(_stmt, "isRevealed")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MaskEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpIsRevealed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsRevealed).toInt()
          _tmpIsRevealed = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result =
              MaskEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpIsRevealed,_tmpCreatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeSnippedImagesForBook(bookUri: String): Flow<List<SnippedImageEntity>> {
    val _sql: String =
        "SELECT * FROM snipped_images WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("snipped_images")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfImagePath: Int = getColumnIndexOrThrow(_stmt, "imagePath")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfAspectRatio: Int = getColumnIndexOrThrow(_stmt, "aspectRatio")
        val _columnIndexOfAspectLocked: Int = getColumnIndexOrThrow(_stmt, "aspectLocked")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<SnippedImageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SnippedImageEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpImagePath: String
          _tmpImagePath = _stmt.getText(_columnIndexOfImagePath)
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpRotationDegrees: Float
          _tmpRotationDegrees = _stmt.getDouble(_columnIndexOfRotationDegrees).toFloat()
          val _tmpAspectRatio: Float
          _tmpAspectRatio = _stmt.getDouble(_columnIndexOfAspectRatio).toFloat()
          val _tmpAspectLocked: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfAspectLocked).toInt()
          _tmpAspectLocked = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              SnippedImageEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpImagePath,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpRotationDegrees,_tmpAspectRatio,_tmpAspectLocked,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSnippedImagesForBookOnce(bookUri: String):
      List<SnippedImageEntity> {
    val _sql: String =
        "SELECT * FROM snipped_images WHERE bookUri = ? ORDER BY pageIndex ASC, createdAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfImagePath: Int = getColumnIndexOrThrow(_stmt, "imagePath")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfAspectRatio: Int = getColumnIndexOrThrow(_stmt, "aspectRatio")
        val _columnIndexOfAspectLocked: Int = getColumnIndexOrThrow(_stmt, "aspectLocked")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<SnippedImageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SnippedImageEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpImagePath: String
          _tmpImagePath = _stmt.getText(_columnIndexOfImagePath)
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpRotationDegrees: Float
          _tmpRotationDegrees = _stmt.getDouble(_columnIndexOfRotationDegrees).toFloat()
          val _tmpAspectRatio: Float
          _tmpAspectRatio = _stmt.getDouble(_columnIndexOfAspectRatio).toFloat()
          val _tmpAspectLocked: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfAspectLocked).toInt()
          _tmpAspectLocked = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              SnippedImageEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpImagePath,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpRotationDegrees,_tmpAspectRatio,_tmpAspectLocked,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun countSnippedImagesByPath(imagePath: String): Int {
    val _sql: String = "SELECT COUNT(*) FROM snipped_images WHERE imagePath = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, imagePath)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeWaveformsForBook(bookUri: String): Flow<List<WaveformEntity>> {
    val _sql: String =
        "SELECT * FROM waveforms WHERE bookUri = ? ORDER BY pageIndex ASC, zOrder ASC, id ASC"
    return createFlow(__db, false, arrayOf("waveforms")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfWaveformType: Int = getColumnIndexOrThrow(_stmt, "waveformType")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfAmplitude: Int = getColumnIndexOrThrow(_stmt, "amplitude")
        val _columnIndexOfCycles: Int = getColumnIndexOrThrow(_stmt, "cycles")
        val _columnIndexOfPhaseDegrees: Int = getColumnIndexOrThrow(_stmt, "phaseDegrees")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfLineStyle: Int = getColumnIndexOrThrow(_stmt, "lineStyle")
        val _columnIndexOfShowAxes: Int = getColumnIndexOrThrow(_stmt, "showAxes")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfZOrder: Int = getColumnIndexOrThrow(_stmt, "zOrder")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSeriesSerialized: Int = getColumnIndexOrThrow(_stmt, "seriesSerialized")
        val _result: MutableList<WaveformEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WaveformEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpWaveformType: String
          _tmpWaveformType = _stmt.getText(_columnIndexOfWaveformType)
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpAmplitude: Float
          _tmpAmplitude = _stmt.getDouble(_columnIndexOfAmplitude).toFloat()
          val _tmpCycles: Float
          _tmpCycles = _stmt.getDouble(_columnIndexOfCycles).toFloat()
          val _tmpPhaseDegrees: Float
          _tmpPhaseDegrees = _stmt.getDouble(_columnIndexOfPhaseDegrees).toFloat()
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpLineStyle: String
          _tmpLineStyle = _stmt.getText(_columnIndexOfLineStyle)
          val _tmpShowAxes: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfShowAxes).toInt()
          _tmpShowAxes = _tmp != 0
          val _tmpRotationDegrees: Float
          _tmpRotationDegrees = _stmt.getDouble(_columnIndexOfRotationDegrees).toFloat()
          val _tmpZOrder: Int
          _tmpZOrder = _stmt.getLong(_columnIndexOfZOrder).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSeriesSerialized: String
          _tmpSeriesSerialized = _stmt.getText(_columnIndexOfSeriesSerialized)
          _item =
              WaveformEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpWaveformType,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpAmplitude,_tmpCycles,_tmpPhaseDegrees,_tmpColorKey,_tmpStrokeWidthNorm,_tmpLineStyle,_tmpShowAxes,_tmpRotationDegrees,_tmpZOrder,_tmpCreatedAt,_tmpSeriesSerialized)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getWaveformsForBookOnce(bookUri: String): List<WaveformEntity> {
    val _sql: String =
        "SELECT * FROM waveforms WHERE bookUri = ? ORDER BY pageIndex ASC, zOrder ASC, id ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfWaveformType: Int = getColumnIndexOrThrow(_stmt, "waveformType")
        val _columnIndexOfLeft: Int = getColumnIndexOrThrow(_stmt, "left")
        val _columnIndexOfTop: Int = getColumnIndexOrThrow(_stmt, "top")
        val _columnIndexOfRight: Int = getColumnIndexOrThrow(_stmt, "right")
        val _columnIndexOfBottom: Int = getColumnIndexOrThrow(_stmt, "bottom")
        val _columnIndexOfAmplitude: Int = getColumnIndexOrThrow(_stmt, "amplitude")
        val _columnIndexOfCycles: Int = getColumnIndexOrThrow(_stmt, "cycles")
        val _columnIndexOfPhaseDegrees: Int = getColumnIndexOrThrow(_stmt, "phaseDegrees")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfStrokeWidthNorm: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNorm")
        val _columnIndexOfLineStyle: Int = getColumnIndexOrThrow(_stmt, "lineStyle")
        val _columnIndexOfShowAxes: Int = getColumnIndexOrThrow(_stmt, "showAxes")
        val _columnIndexOfRotationDegrees: Int = getColumnIndexOrThrow(_stmt, "rotationDegrees")
        val _columnIndexOfZOrder: Int = getColumnIndexOrThrow(_stmt, "zOrder")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSeriesSerialized: Int = getColumnIndexOrThrow(_stmt, "seriesSerialized")
        val _result: MutableList<WaveformEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WaveformEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpWaveformType: String
          _tmpWaveformType = _stmt.getText(_columnIndexOfWaveformType)
          val _tmpLeft: Float
          _tmpLeft = _stmt.getDouble(_columnIndexOfLeft).toFloat()
          val _tmpTop: Float
          _tmpTop = _stmt.getDouble(_columnIndexOfTop).toFloat()
          val _tmpRight: Float
          _tmpRight = _stmt.getDouble(_columnIndexOfRight).toFloat()
          val _tmpBottom: Float
          _tmpBottom = _stmt.getDouble(_columnIndexOfBottom).toFloat()
          val _tmpAmplitude: Float
          _tmpAmplitude = _stmt.getDouble(_columnIndexOfAmplitude).toFloat()
          val _tmpCycles: Float
          _tmpCycles = _stmt.getDouble(_columnIndexOfCycles).toFloat()
          val _tmpPhaseDegrees: Float
          _tmpPhaseDegrees = _stmt.getDouble(_columnIndexOfPhaseDegrees).toFloat()
          val _tmpColorKey: String
          _tmpColorKey = _stmt.getText(_columnIndexOfColorKey)
          val _tmpStrokeWidthNorm: Float
          _tmpStrokeWidthNorm = _stmt.getDouble(_columnIndexOfStrokeWidthNorm).toFloat()
          val _tmpLineStyle: String
          _tmpLineStyle = _stmt.getText(_columnIndexOfLineStyle)
          val _tmpShowAxes: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfShowAxes).toInt()
          _tmpShowAxes = _tmp != 0
          val _tmpRotationDegrees: Float
          _tmpRotationDegrees = _stmt.getDouble(_columnIndexOfRotationDegrees).toFloat()
          val _tmpZOrder: Int
          _tmpZOrder = _stmt.getLong(_columnIndexOfZOrder).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSeriesSerialized: String
          _tmpSeriesSerialized = _stmt.getText(_columnIndexOfSeriesSerialized)
          _item =
              WaveformEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpWaveformType,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpAmplitude,_tmpCycles,_tmpPhaseDegrees,_tmpColorKey,_tmpStrokeWidthNorm,_tmpLineStyle,_tmpShowAxes,_tmpRotationDegrees,_tmpZOrder,_tmpCreatedAt,_tmpSeriesSerialized)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getMaxWaveformZOrder(bookUri: String, pageIndex: Int): Int? {
    val _sql: String = "SELECT MAX(zOrder) FROM waveforms WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        val _result: Int?
        if (_stmt.step()) {
          val _tmp: Int?
          if (_stmt.isNull(0)) {
            _tmp = null
          } else {
            _tmp = _stmt.getLong(0).toInt()
          }
          _result = _tmp
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getMinWaveformZOrder(bookUri: String, pageIndex: Int): Int? {
    val _sql: String = "SELECT MIN(zOrder) FROM waveforms WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        val _result: Int?
        if (_stmt.step()) {
          val _tmp: Int?
          if (_stmt.isNull(0)) {
            _tmp = null
          } else {
            _tmp = _stmt.getLong(0).toInt()
          }
          _result = _tmp
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeBlankPagesForBook(bookUri: String): Flow<List<BlankPageEntity>> {
    val _sql: String = "SELECT * FROM blank_pages WHERE bookUri = ? ORDER BY pageIndex ASC"
    return createFlow(__db, false, arrayOf("blank_pages")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfAspectRatio: Int = getColumnIndexOrThrow(_stmt, "aspectRatio")
        val _columnIndexOfWidthPt: Int = getColumnIndexOrThrow(_stmt, "widthPt")
        val _columnIndexOfHeightPt: Int = getColumnIndexOrThrow(_stmt, "heightPt")
        val _columnIndexOfBackgroundColorArgb: Int = getColumnIndexOrThrow(_stmt,
            "backgroundColorArgb")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<BlankPageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BlankPageEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpAspectRatio: Float
          _tmpAspectRatio = _stmt.getDouble(_columnIndexOfAspectRatio).toFloat()
          val _tmpWidthPt: Float
          _tmpWidthPt = _stmt.getDouble(_columnIndexOfWidthPt).toFloat()
          val _tmpHeightPt: Float
          _tmpHeightPt = _stmt.getDouble(_columnIndexOfHeightPt).toFloat()
          val _tmpBackgroundColorArgb: Int
          _tmpBackgroundColorArgb = _stmt.getLong(_columnIndexOfBackgroundColorArgb).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              BlankPageEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpAspectRatio,_tmpWidthPt,_tmpHeightPt,_tmpBackgroundColorArgb,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getBlankPagesForBookOnce(bookUri: String): List<BlankPageEntity> {
    val _sql: String = "SELECT * FROM blank_pages WHERE bookUri = ? ORDER BY pageIndex ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookUri: Int = getColumnIndexOrThrow(_stmt, "bookUri")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfAspectRatio: Int = getColumnIndexOrThrow(_stmt, "aspectRatio")
        val _columnIndexOfWidthPt: Int = getColumnIndexOrThrow(_stmt, "widthPt")
        val _columnIndexOfHeightPt: Int = getColumnIndexOrThrow(_stmt, "heightPt")
        val _columnIndexOfBackgroundColorArgb: Int = getColumnIndexOrThrow(_stmt,
            "backgroundColorArgb")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<BlankPageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BlankPageEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookUri: String
          _tmpBookUri = _stmt.getText(_columnIndexOfBookUri)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpAspectRatio: Float
          _tmpAspectRatio = _stmt.getDouble(_columnIndexOfAspectRatio).toFloat()
          val _tmpWidthPt: Float
          _tmpWidthPt = _stmt.getDouble(_columnIndexOfWidthPt).toFloat()
          val _tmpHeightPt: Float
          _tmpHeightPt = _stmt.getDouble(_columnIndexOfHeightPt).toFloat()
          val _tmpBackgroundColorArgb: Int
          _tmpBackgroundColorArgb = _stmt.getLong(_columnIndexOfBackgroundColorArgb).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              BlankPageEntity(_tmpId,_tmpBookUri,_tmpPageIndex,_tmpAspectRatio,_tmpWidthPt,_tmpHeightPt,_tmpBackgroundColorArgb,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateReadingProgress(
    uriString: String,
    pageIndex: Int,
    lastOpenedAt: Long,
  ) {
    val _sql: String = "UPDATE books SET lastReadPage = ?, lastOpenedAt = ? WHERE uriString = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, lastOpenedAt)
        _argIndex = 3
        _stmt.bindText(_argIndex, uriString)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setUnsavedChanges(uriString: String, unsaved: Boolean) {
    val _sql: String = "UPDATE books SET hasUnsavedChanges = ? WHERE uriString = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: Int = if (unsaved) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, uriString)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateDefaultPageColor(uriString: String, colorArgb: Int) {
    val _sql: String = "UPDATE books SET defaultPageColorArgb = ? WHERE uriString = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, colorArgb.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, uriString)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateBookRotation(uriString: String, rotationDegrees: Int) {
    val _sql: String = "UPDATE books SET rotationDegrees = ? WHERE uriString = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, rotationDegrees.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, uriString)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updatePdfSaveState(
    uriString: String,
    totalPages: Int,
    sourcePages: Int,
    baked: Boolean,
    unsaved: Boolean,
    rotationDegrees: Int,
    lastOpenedAt: Long,
  ) {
    val _sql: String = """
        |
        |        UPDATE books
        |        SET pageCount = ?,
        |            sourcePageCount = ?,
        |            hasBakedAnnotations = ?,
        |            hasUnsavedChanges = ?,
        |            rotationDegrees = ?,
        |            lastOpenedAt = ?
        |        WHERE uriString = ?
        |        
        """.trimMargin()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, totalPages.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, sourcePages.toLong())
        _argIndex = 3
        val _tmp: Int = if (baked) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 4
        val _tmp_1: Int = if (unsaved) 1 else 0
        _stmt.bindLong(_argIndex, _tmp_1.toLong())
        _argIndex = 5
        _stmt.bindLong(_argIndex, rotationDegrees.toLong())
        _argIndex = 6
        _stmt.bindLong(_argIndex, lastOpenedAt)
        _argIndex = 7
        _stmt.bindText(_argIndex, uriString)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteBook(uriString: String) {
    val _sql: String = "DELETE FROM books WHERE uriString = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uriString)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteHighlight(id: Long) {
    val _sql: String = "DELETE FROM highlights WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteNote(id: Long) {
    val _sql: String = "DELETE FROM page_notes WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteShape(id: Long) {
    val _sql: String = "DELETE FROM shapes WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deletePenStroke(id: Long) {
    val _sql: String = "DELETE FROM pen_strokes WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteTextNote(id: Long) {
    val _sql: String = "DELETE FROM text_notes WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteMask(id: Long) {
    val _sql: String = "DELETE FROM masks WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteSnippedImage(id: Long) {
    val _sql: String = "DELETE FROM snipped_images WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteHighlightsForSnippet(snippetId: Long) {
    val _sql: String = "DELETE FROM highlights WHERE snippetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, snippetId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deletePenStrokesForSnippet(snippetId: Long) {
    val _sql: String = "DELETE FROM pen_strokes WHERE snippetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, snippetId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteTextNotesForSnippet(snippetId: Long) {
    val _sql: String = "DELETE FROM text_notes WHERE snippetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, snippetId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateHighlightsPageForSnippet(snippetId: Long, pageIndex: Int) {
    val _sql: String = "UPDATE highlights SET pageIndex = ? WHERE snippetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, snippetId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updatePenStrokesPageForSnippet(snippetId: Long, pageIndex: Int) {
    val _sql: String = "UPDATE pen_strokes SET pageIndex = ? WHERE snippetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, snippetId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateTextNotesPageForSnippet(snippetId: Long, pageIndex: Int) {
    val _sql: String = "UPDATE text_notes SET pageIndex = ? WHERE snippetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, snippetId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteWaveform(id: Long) {
    val _sql: String = "DELETE FROM waveforms WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearBlankPagesForBook(bookUri: String) {
    val _sql: String = "DELETE FROM blank_pages WHERE bookUri = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteBlankPageById(id: Long) {
    val _sql: String = "DELETE FROM blank_pages WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftHighlightsFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE highlights SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftNotesFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE page_notes SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftShapesFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE shapes SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftPenStrokesFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE pen_strokes SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftTextNotesFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE text_notes SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftBlankPagesFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE blank_pages SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftMasksFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE masks SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftSnippedImagesFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE snipped_images SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun shiftWaveformsFrom(
    bookUri: String,
    fromIndex: Int,
    delta: Int,
  ) {
    val _sql: String =
        "UPDATE waveforms SET pageIndex = pageIndex + ? WHERE bookUri = ? AND pageIndex >= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, delta.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 3
        _stmt.bindLong(_argIndex, fromIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteHighlightsOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM highlights WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteNotesOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM page_notes WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteShapesOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM shapes WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deletePenStrokesOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM pen_strokes WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteTextNotesOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM text_notes WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteMasksOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM masks WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteSnippedImagesOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM snipped_images WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteWaveformsOnPage(bookUri: String, pageIndex: Int) {
    val _sql: String = "DELETE FROM waveforms WHERE bookUri = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bookUri)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateBookPageCount(
    bookUri: String,
    newPageCount: Int,
    now: Long,
  ) {
    val _sql: String =
        "UPDATE books SET pageCount = ?, hasUnsavedChanges = 1, lastOpenedAt = ? WHERE uriString = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, newPageCount.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, now)
        _argIndex = 3
        _stmt.bindText(_argIndex, bookUri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
