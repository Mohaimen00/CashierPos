package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.BuildConfig
import com.example.util.AppLog
import com.example.util.VisualFeatureExtractor

@Database(
    entities = [BarcodeItem::class, CategoryEntity::class, ScanEventEntity::class, PeerSyncCheckpointEntity::class],
    version = 7,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun barcodeDao(): BarcodeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE barcode_items ADD COLUMN usageCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE barcode_items ADD COLUMN lastUsedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE barcode_items ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE barcode_items ADD COLUMN restrictSavingAndScreenshots INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `scan_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `originDeviceId` TEXT NOT NULL, `localSeq` INTEGER NOT NULL, `itemId` INTEGER NOT NULL, `barcode` TEXT NOT NULL, `itemName` TEXT NOT NULL, `category` TEXT NOT NULL, `hasBarcode` INTEGER NOT NULL, `dateStr` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_scan_events_dateStr` ON `scan_events` (`dateStr`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_scan_events_itemId` ON `scan_events` (`itemId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scan_events_originDeviceId_localSeq` ON `scan_events` (`originDeviceId`, `localSeq`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `peer_sync_checkpoints` (`peerId` TEXT PRIMARY KEY NOT NULL, `lastSyncedLocalSeq` INTEGER NOT NULL, `lastReceivedRemoteSeq` INTEGER NOT NULL, `lastSyncedAt` INTEGER NOT NULL)"
                )
            }
        }

        fun createMigration5To6(context: Context): Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val appContext = context.applicationContext
                VisualFeatureExtractor.initialize(appContext)
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `barcode_items_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`barcode` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`price` TEXT NOT NULL, " +
                        "`notes` TEXT NOT NULL, " +
                        "`imagePath` TEXT NOT NULL, " +
                        "`featureVectorCsv` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`usageCount` INTEGER NOT NULL, " +
                        "`lastUsedAt` INTEGER NOT NULL, " +
                        "`restrictSavingAndScreenshots` INTEGER NOT NULL)"
                )

                db.execSQL(
                    "INSERT INTO `barcode_items_new` (" +
                        "`id`, `barcode`, `name`, `category`, `price`, `notes`, " +
                        "`imagePath`, `featureVectorCsv`, `createdAt`, `usageCount`, `lastUsedAt`, `restrictSavingAndScreenshots`" +
                        ") SELECT " +
                        "`id`, TRIM(`barcode`), `name`, `category`, `price`, `notes`, " +
                        "'', `featureVectorCsv`, `createdAt`, `usageCount`, `lastUsedAt`, `restrictSavingAndScreenshots` " +
                        "FROM `barcode_items`"
                )

                // Migrate any existing base64 photos to internal file storage row-by-row to avoid CursorWindow limits
                val idsWithPhotos = mutableListOf<Long>()
                try {
                    db.query("SELECT `id` FROM `barcode_items` WHERE LENGTH(`imageBase64`) > 0").use { idCursor ->
                        while (idCursor.moveToNext()) {
                            idsWithPhotos.add(idCursor.getLong(0))
                        }
                    }
                    for (itemId in idsWithPhotos) {
                        var rawBase64 = ""
                        try {
                            db.query(
                                "SELECT `imageBase64` FROM `barcode_items` WHERE `id` = ?",
                                arrayOf<Any>(itemId)
                            ).use { rowCursor ->
                                if (rowCursor.moveToFirst()) {
                                    rawBase64 = rowCursor.getString(0).orEmpty()
                                }
                            }
                        } catch (t: Throwable) {
                            AppLog.w("AppDatabase", "Migration 5->6 failed reading imageBase64 for item $itemId", t)
                        }
                        if (rawBase64.isNotBlank()) {
                            val savedPath = VisualFeatureExtractor.saveBase64ToDisk(rawBase64, appContext)
                            if (savedPath.isNotBlank()) {
                                db.execSQL(
                                    "UPDATE `barcode_items_new` SET `imagePath` = ? WHERE `id` = ?",
                                    arrayOf<Any>(savedPath, itemId)
                                )
                            }
                        }
                    }
                } catch (t: Throwable) {
                    AppLog.w("AppDatabase", "Migration 5->6 image migration encountered an error", t)
                }

                db.execSQL("DROP TABLE `barcode_items`")
                db.execSQL("ALTER TABLE `barcode_items_new` RENAME TO `barcode_items`")
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE `barcode_items` SET `barcode` = TRIM(`barcode`) WHERE `barcode` != TRIM(`barcode`)")
                db.execSQL("UPDATE `scan_events` SET `barcode` = TRIM(`barcode`) WHERE `barcode` != TRIM(`barcode`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_barcode_items_barcode` ON `barcode_items` (`barcode`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            val appContext = context.applicationContext
            VisualFeatureExtractor.initialize(appContext)
            return INSTANCE ?: synchronized(this) {
                val builder = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "cashier_barcode_pos.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        createMigration5To6(appContext),
                        MIGRATION_6_7
                    )
                if (BuildConfig.DEBUG) {
                    // Only allow destructive wipes during local debug development, never in release POS builds
                    builder.fallbackToDestructiveMigration(dropAllTables = true)
                }
                val instance = builder.build()
                INSTANCE = instance
                instance
            }
        }
    }
}
