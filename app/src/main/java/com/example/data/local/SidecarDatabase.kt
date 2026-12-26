package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookEntity::class,
        HighlightEntity::class,
        PageNoteEntity::class,
        ShapeEntity::class,
        PenStrokeEntity::class,
        BlankPageEntity::class,
        TextNoteEntity::class,
        MaskEntity::class,
        SnippedImageEntity::class,
        WaveformEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class SidecarDatabase : RoomDatabase() {
    abstract fun bookSidecarDao(): BookSidecarDao

    companion object {
        @Volatile
        private var instance: SidecarDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN hasBakedAnnotations INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN hasUnsavedChanges INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shapes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `shapeType` TEXT NOT NULL,
                        `startX` REAL NOT NULL,
                        `startY` REAL NOT NULL,
                        `endX` REAL NOT NULL,
                        `endY` REAL NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `strokeWidthNorm` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shapes_bookUri` ON `shapes` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shapes_bookUri_pageIndex` ON `shapes` (`bookUri`, `pageIndex`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pen_strokes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `pointsSerialized` TEXT NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `strokeWidthNorm` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pen_strokes_bookUri` ON `pen_strokes` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pen_strokes_bookUri_pageIndex` ON `pen_strokes` (`bookUri`, `pageIndex`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN sourcePageCount INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE books SET sourcePageCount = pageCount")
                db.execSQL("ALTER TABLE books ADD COLUMN defaultPageColorArgb INTEGER NOT NULL DEFAULT -1")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blank_pages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `aspectRatio` REAL NOT NULL,
                        `widthPt` REAL NOT NULL,
                        `heightPt` REAL NOT NULL,
                        `backgroundColorArgb` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blank_pages_bookUri` ON `blank_pages` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blank_pages_bookUri_pageIndex` ON `blank_pages` (`bookUri`, `pageIndex`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `text_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `x` REAL NOT NULL,
                        `y` REAL NOT NULL,
                        `text` TEXT NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `fontSizeNorm` REAL NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_text_notes_bookUri` ON `text_notes` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_text_notes_bookUri_pageIndex` ON `text_notes` (`bookUri`, `pageIndex`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN rotationDegrees INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `masks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `left` REAL NOT NULL,
                        `top` REAL NOT NULL,
                        `right` REAL NOT NULL,
                        `bottom` REAL NOT NULL,
                        `isRevealed` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_masks_bookUri` ON `masks` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_masks_bookUri_pageIndex` ON `masks` (`bookUri`, `pageIndex`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shapes ADD COLUMN rotationDegrees REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `snipped_images` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `imagePath` TEXT NOT NULL,
                        `left` REAL NOT NULL,
                        `top` REAL NOT NULL,
                        `right` REAL NOT NULL,
                        `bottom` REAL NOT NULL,
                        `rotationDegrees` REAL NOT NULL DEFAULT 0.0,
                        `aspectRatio` REAL NOT NULL DEFAULT 1.0,
                        `aspectLocked` INTEGER NOT NULL DEFAULT 1,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_snipped_images_bookUri` ON `snipped_images` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_snipped_images_bookUri_pageIndex` ON `snipped_images` (`bookUri`, `pageIndex`)")
                db.execSQL("ALTER TABLE highlights ADD COLUMN snippetId INTEGER")
                db.execSQL("ALTER TABLE pen_strokes ADD COLUMN snippetId INTEGER")
                db.execSQL("ALTER TABLE text_notes ADD COLUMN snippetId INTEGER")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `waveforms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookUri` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `waveformType` TEXT NOT NULL,
                        `left` REAL NOT NULL,
                        `top` REAL NOT NULL,
                        `right` REAL NOT NULL,
                        `bottom` REAL NOT NULL,
                        `amplitude` REAL NOT NULL,
                        `cycles` REAL NOT NULL,
                        `phaseDegrees` REAL NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `strokeWidthNorm` REAL NOT NULL,
                        `lineStyle` TEXT NOT NULL,
                        `showAxes` INTEGER NOT NULL,
                        `rotationDegrees` REAL NOT NULL,
                        `zOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookUri`) REFERENCES `books`(`uriString`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_waveforms_bookUri` ON `waveforms` (`bookUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_waveforms_bookUri_pageIndex` ON `waveforms` (`bookUri`, `pageIndex`)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE waveforms ADD COLUMN seriesSerialized TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): SidecarDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SidecarDatabase::class.java,
                    "book_reader_sidecar.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
