package com.example.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SidecarDatabase_Impl : SidecarDatabase() {
  private val _bookSidecarDao: Lazy<BookSidecarDao> = lazy {
    BookSidecarDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(9,
        "d498a333b115f7596a7caa287988ba41", "302ffd4319ddac97af3c2d733166e561") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `books` (`uriString` TEXT NOT NULL, `title` TEXT NOT NULL, `pageCount` INTEGER NOT NULL, `lastReadPage` INTEGER NOT NULL, `isBuiltInSample` INTEGER NOT NULL, `lastOpenedAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `hasBakedAnnotations` INTEGER NOT NULL, `hasUnsavedChanges` INTEGER NOT NULL, `sourcePageCount` INTEGER NOT NULL, `defaultPageColorArgb` INTEGER NOT NULL, `rotationDegrees` INTEGER NOT NULL, PRIMARY KEY(`uriString`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `highlights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `left` REAL NOT NULL, `top` REAL NOT NULL, `right` REAL NOT NULL, `bottom` REAL NOT NULL, `colorKey` TEXT NOT NULL, `note` TEXT NOT NULL, `snippetId` INTEGER, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_highlights_bookUri` ON `highlights` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_highlights_bookUri_pageIndex` ON `highlights` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `page_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, `text` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_page_notes_bookUri` ON `page_notes` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_page_notes_bookUri_pageIndex` ON `page_notes` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `shapes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `shapeType` TEXT NOT NULL, `startX` REAL NOT NULL, `startY` REAL NOT NULL, `endX` REAL NOT NULL, `endY` REAL NOT NULL, `colorKey` TEXT NOT NULL, `strokeWidthNorm` REAL NOT NULL, `rotationDegrees` REAL NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_shapes_bookUri` ON `shapes` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_shapes_bookUri_pageIndex` ON `shapes` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `pen_strokes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `pointsSerialized` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `strokeWidthNorm` REAL NOT NULL, `snippetId` INTEGER, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_pen_strokes_bookUri` ON `pen_strokes` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_pen_strokes_bookUri_pageIndex` ON `pen_strokes` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `blank_pages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `aspectRatio` REAL NOT NULL, `widthPt` REAL NOT NULL, `heightPt` REAL NOT NULL, `backgroundColorArgb` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_blank_pages_bookUri` ON `blank_pages` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_blank_pages_bookUri_pageIndex` ON `blank_pages` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `text_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, `text` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `fontSizeNorm` REAL NOT NULL, `snippetId` INTEGER, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_text_notes_bookUri` ON `text_notes` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_text_notes_bookUri_pageIndex` ON `text_notes` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `masks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `left` REAL NOT NULL, `top` REAL NOT NULL, `right` REAL NOT NULL, `bottom` REAL NOT NULL, `isRevealed` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_masks_bookUri` ON `masks` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_masks_bookUri_pageIndex` ON `masks` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `snipped_images` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `imagePath` TEXT NOT NULL, `left` REAL NOT NULL, `top` REAL NOT NULL, `right` REAL NOT NULL, `bottom` REAL NOT NULL, `rotationDegrees` REAL NOT NULL, `aspectRatio` REAL NOT NULL, `aspectLocked` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_snipped_images_bookUri` ON `snipped_images` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_snipped_images_bookUri_pageIndex` ON `snipped_images` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `waveforms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookUri` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `waveformType` TEXT NOT NULL, `left` REAL NOT NULL, `top` REAL NOT NULL, `right` REAL NOT NULL, `bottom` REAL NOT NULL, `amplitude` REAL NOT NULL, `cycles` REAL NOT NULL, `phaseDegrees` REAL NOT NULL, `colorKey` TEXT NOT NULL, `strokeWidthNorm` REAL NOT NULL, `lineStyle` TEXT NOT NULL, `showAxes` INTEGER NOT NULL, `rotationDegrees` REAL NOT NULL, `zOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `seriesSerialized` TEXT NOT NULL, FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_waveforms_bookUri` ON `waveforms` (`bookUri`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_waveforms_bookUri_pageIndex` ON `waveforms` (`bookUri`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'd498a333b115f7596a7caa287988ba41')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `books`")
        connection.execSQL("DROP TABLE IF EXISTS `highlights`")
        connection.execSQL("DROP TABLE IF EXISTS `page_notes`")
        connection.execSQL("DROP TABLE IF EXISTS `shapes`")
        connection.execSQL("DROP TABLE IF EXISTS `pen_strokes`")
        connection.execSQL("DROP TABLE IF EXISTS `blank_pages`")
        connection.execSQL("DROP TABLE IF EXISTS `text_notes`")
        connection.execSQL("DROP TABLE IF EXISTS `masks`")
        connection.execSQL("DROP TABLE IF EXISTS `snipped_images`")
        connection.execSQL("DROP TABLE IF EXISTS `waveforms`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsBooks: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsBooks.put("uriString", TableInfo.Column("uriString", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("pageCount", TableInfo.Column("pageCount", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("lastReadPage", TableInfo.Column("lastReadPage", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("isBuiltInSample", TableInfo.Column("isBuiltInSample", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("lastOpenedAt", TableInfo.Column("lastOpenedAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("hasBakedAnnotations", TableInfo.Column("hasBakedAnnotations", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("hasUnsavedChanges", TableInfo.Column("hasUnsavedChanges", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("sourcePageCount", TableInfo.Column("sourcePageCount", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("defaultPageColorArgb", TableInfo.Column("defaultPageColorArgb",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("rotationDegrees", TableInfo.Column("rotationDegrees", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysBooks: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesBooks: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoBooks: TableInfo = TableInfo("books", _columnsBooks, _foreignKeysBooks,
            _indicesBooks)
        val _existingBooks: TableInfo = read(connection, "books")
        if (!_infoBooks.equals(_existingBooks)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |books(com.example.data.local.BookEntity).
              | Expected:
              |""".trimMargin() + _infoBooks + """
              |
              | Found:
              |""".trimMargin() + _existingBooks)
        }
        val _columnsHighlights: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsHighlights.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("left", TableInfo.Column("left", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("top", TableInfo.Column("top", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("right", TableInfo.Column("right", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("bottom", TableInfo.Column("bottom", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("colorKey", TableInfo.Column("colorKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("note", TableInfo.Column("note", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("snippetId", TableInfo.Column("snippetId", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysHighlights: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysHighlights.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesHighlights: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesHighlights.add(TableInfo.Index("index_highlights_bookUri", false, listOf("bookUri"),
            listOf("ASC")))
        _indicesHighlights.add(TableInfo.Index("index_highlights_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoHighlights: TableInfo = TableInfo("highlights", _columnsHighlights,
            _foreignKeysHighlights, _indicesHighlights)
        val _existingHighlights: TableInfo = read(connection, "highlights")
        if (!_infoHighlights.equals(_existingHighlights)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |highlights(com.example.data.local.HighlightEntity).
              | Expected:
              |""".trimMargin() + _infoHighlights + """
              |
              | Found:
              |""".trimMargin() + _existingHighlights)
        }
        val _columnsPageNotes: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPageNotes.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPageNotes.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPageNotes.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPageNotes.put("x", TableInfo.Column("x", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPageNotes.put("y", TableInfo.Column("y", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPageNotes.put("text", TableInfo.Column("text", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPageNotes.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPageNotes: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysPageNotes.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesPageNotes: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesPageNotes.add(TableInfo.Index("index_page_notes_bookUri", false, listOf("bookUri"),
            listOf("ASC")))
        _indicesPageNotes.add(TableInfo.Index("index_page_notes_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoPageNotes: TableInfo = TableInfo("page_notes", _columnsPageNotes,
            _foreignKeysPageNotes, _indicesPageNotes)
        val _existingPageNotes: TableInfo = read(connection, "page_notes")
        if (!_infoPageNotes.equals(_existingPageNotes)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |page_notes(com.example.data.local.PageNoteEntity).
              | Expected:
              |""".trimMargin() + _infoPageNotes + """
              |
              | Found:
              |""".trimMargin() + _existingPageNotes)
        }
        val _columnsShapes: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsShapes.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("shapeType", TableInfo.Column("shapeType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("startX", TableInfo.Column("startX", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("startY", TableInfo.Column("startY", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("endX", TableInfo.Column("endX", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("endY", TableInfo.Column("endY", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("colorKey", TableInfo.Column("colorKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("strokeWidthNorm", TableInfo.Column("strokeWidthNorm", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("rotationDegrees", TableInfo.Column("rotationDegrees", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsShapes.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysShapes: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysShapes.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesShapes: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesShapes.add(TableInfo.Index("index_shapes_bookUri", false, listOf("bookUri"),
            listOf("ASC")))
        _indicesShapes.add(TableInfo.Index("index_shapes_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoShapes: TableInfo = TableInfo("shapes", _columnsShapes, _foreignKeysShapes,
            _indicesShapes)
        val _existingShapes: TableInfo = read(connection, "shapes")
        if (!_infoShapes.equals(_existingShapes)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |shapes(com.example.data.local.ShapeEntity).
              | Expected:
              |""".trimMargin() + _infoShapes + """
              |
              | Found:
              |""".trimMargin() + _existingShapes)
        }
        val _columnsPenStrokes: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPenStrokes.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("pointsSerialized", TableInfo.Column("pointsSerialized", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("colorKey", TableInfo.Column("colorKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("strokeWidthNorm", TableInfo.Column("strokeWidthNorm", "REAL", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("snippetId", TableInfo.Column("snippetId", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPenStrokes.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPenStrokes: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysPenStrokes.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesPenStrokes: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesPenStrokes.add(TableInfo.Index("index_pen_strokes_bookUri", false,
            listOf("bookUri"), listOf("ASC")))
        _indicesPenStrokes.add(TableInfo.Index("index_pen_strokes_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoPenStrokes: TableInfo = TableInfo("pen_strokes", _columnsPenStrokes,
            _foreignKeysPenStrokes, _indicesPenStrokes)
        val _existingPenStrokes: TableInfo = read(connection, "pen_strokes")
        if (!_infoPenStrokes.equals(_existingPenStrokes)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |pen_strokes(com.example.data.local.PenStrokeEntity).
              | Expected:
              |""".trimMargin() + _infoPenStrokes + """
              |
              | Found:
              |""".trimMargin() + _existingPenStrokes)
        }
        val _columnsBlankPages: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsBlankPages.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("aspectRatio", TableInfo.Column("aspectRatio", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("widthPt", TableInfo.Column("widthPt", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("heightPt", TableInfo.Column("heightPt", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("backgroundColorArgb", TableInfo.Column("backgroundColorArgb",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBlankPages.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysBlankPages: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysBlankPages.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesBlankPages: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesBlankPages.add(TableInfo.Index("index_blank_pages_bookUri", false,
            listOf("bookUri"), listOf("ASC")))
        _indicesBlankPages.add(TableInfo.Index("index_blank_pages_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoBlankPages: TableInfo = TableInfo("blank_pages", _columnsBlankPages,
            _foreignKeysBlankPages, _indicesBlankPages)
        val _existingBlankPages: TableInfo = read(connection, "blank_pages")
        if (!_infoBlankPages.equals(_existingBlankPages)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |blank_pages(com.example.data.local.BlankPageEntity).
              | Expected:
              |""".trimMargin() + _infoBlankPages + """
              |
              | Found:
              |""".trimMargin() + _existingBlankPages)
        }
        val _columnsTextNotes: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTextNotes.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("x", TableInfo.Column("x", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("y", TableInfo.Column("y", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("text", TableInfo.Column("text", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("colorKey", TableInfo.Column("colorKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("fontSizeNorm", TableInfo.Column("fontSizeNorm", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("snippetId", TableInfo.Column("snippetId", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTextNotes.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTextNotes: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysTextNotes.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesTextNotes: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesTextNotes.add(TableInfo.Index("index_text_notes_bookUri", false, listOf("bookUri"),
            listOf("ASC")))
        _indicesTextNotes.add(TableInfo.Index("index_text_notes_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoTextNotes: TableInfo = TableInfo("text_notes", _columnsTextNotes,
            _foreignKeysTextNotes, _indicesTextNotes)
        val _existingTextNotes: TableInfo = read(connection, "text_notes")
        if (!_infoTextNotes.equals(_existingTextNotes)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |text_notes(com.example.data.local.TextNoteEntity).
              | Expected:
              |""".trimMargin() + _infoTextNotes + """
              |
              | Found:
              |""".trimMargin() + _existingTextNotes)
        }
        val _columnsMasks: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsMasks.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("left", TableInfo.Column("left", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("top", TableInfo.Column("top", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("right", TableInfo.Column("right", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("bottom", TableInfo.Column("bottom", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("isRevealed", TableInfo.Column("isRevealed", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasks.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysMasks: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysMasks.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesMasks: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesMasks.add(TableInfo.Index("index_masks_bookUri", false, listOf("bookUri"),
            listOf("ASC")))
        _indicesMasks.add(TableInfo.Index("index_masks_bookUri_pageIndex", false, listOf("bookUri",
            "pageIndex"), listOf("ASC", "ASC")))
        val _infoMasks: TableInfo = TableInfo("masks", _columnsMasks, _foreignKeysMasks,
            _indicesMasks)
        val _existingMasks: TableInfo = read(connection, "masks")
        if (!_infoMasks.equals(_existingMasks)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |masks(com.example.data.local.MaskEntity).
              | Expected:
              |""".trimMargin() + _infoMasks + """
              |
              | Found:
              |""".trimMargin() + _existingMasks)
        }
        val _columnsSnippedImages: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSnippedImages.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("imagePath", TableInfo.Column("imagePath", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("left", TableInfo.Column("left", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("top", TableInfo.Column("top", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("right", TableInfo.Column("right", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("bottom", TableInfo.Column("bottom", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("rotationDegrees", TableInfo.Column("rotationDegrees", "REAL",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("aspectRatio", TableInfo.Column("aspectRatio", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("aspectLocked", TableInfo.Column("aspectLocked", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSnippedImages.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSnippedImages: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysSnippedImages.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesSnippedImages: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesSnippedImages.add(TableInfo.Index("index_snipped_images_bookUri", false,
            listOf("bookUri"), listOf("ASC")))
        _indicesSnippedImages.add(TableInfo.Index("index_snipped_images_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoSnippedImages: TableInfo = TableInfo("snipped_images", _columnsSnippedImages,
            _foreignKeysSnippedImages, _indicesSnippedImages)
        val _existingSnippedImages: TableInfo = read(connection, "snipped_images")
        if (!_infoSnippedImages.equals(_existingSnippedImages)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |snipped_images(com.example.data.local.SnippedImageEntity).
              | Expected:
              |""".trimMargin() + _infoSnippedImages + """
              |
              | Found:
              |""".trimMargin() + _existingSnippedImages)
        }
        val _columnsWaveforms: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsWaveforms.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("bookUri", TableInfo.Column("bookUri", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("waveformType", TableInfo.Column("waveformType", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("left", TableInfo.Column("left", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("top", TableInfo.Column("top", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("right", TableInfo.Column("right", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("bottom", TableInfo.Column("bottom", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("amplitude", TableInfo.Column("amplitude", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("cycles", TableInfo.Column("cycles", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("phaseDegrees", TableInfo.Column("phaseDegrees", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("colorKey", TableInfo.Column("colorKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("strokeWidthNorm", TableInfo.Column("strokeWidthNorm", "REAL", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("lineStyle", TableInfo.Column("lineStyle", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("showAxes", TableInfo.Column("showAxes", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("rotationDegrees", TableInfo.Column("rotationDegrees", "REAL", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("zOrder", TableInfo.Column("zOrder", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsWaveforms.put("seriesSerialized", TableInfo.Column("seriesSerialized", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysWaveforms: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysWaveforms.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION",
            listOf("bookUri"), listOf("uriString")))
        val _indicesWaveforms: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesWaveforms.add(TableInfo.Index("index_waveforms_bookUri", false, listOf("bookUri"),
            listOf("ASC")))
        _indicesWaveforms.add(TableInfo.Index("index_waveforms_bookUri_pageIndex", false,
            listOf("bookUri", "pageIndex"), listOf("ASC", "ASC")))
        val _infoWaveforms: TableInfo = TableInfo("waveforms", _columnsWaveforms,
            _foreignKeysWaveforms, _indicesWaveforms)
        val _existingWaveforms: TableInfo = read(connection, "waveforms")
        if (!_infoWaveforms.equals(_existingWaveforms)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |waveforms(com.example.data.local.WaveformEntity).
              | Expected:
              |""".trimMargin() + _infoWaveforms + """
              |
              | Found:
              |""".trimMargin() + _existingWaveforms)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "books", "highlights",
        "page_notes", "shapes", "pen_strokes", "blank_pages", "text_notes", "masks",
        "snipped_images", "waveforms")
  }

  public override fun clearAllTables() {
    super.performClear(true, "books", "highlights", "page_notes", "shapes", "pen_strokes",
        "blank_pages", "text_notes", "masks", "snipped_images", "waveforms")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(BookSidecarDao::class, BookSidecarDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun bookSidecarDao(): BookSidecarDao = _bookSidecarDao.value
}
