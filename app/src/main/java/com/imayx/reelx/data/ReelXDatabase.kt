package com.imayx.reelx.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SourceEntity::class,
        BookmarkEntity::class,
        DownloadEntity::class,
        BrowsingHistoryEntity::class,
        AdvertisementEntity::class,
        SettingsEntity::class,
        SourceHealthEntity::class,
        SearchHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ReelXDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun downloadDao(): DownloadDao
    abstract fun historyDao(): HistoryDao
    abstract fun advertisementDao(): AdvertisementDao
    abstract fun settingsDao(): SettingsDao
    abstract fun sourceHealthDao(): SourceHealthDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ReelXDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sources ADD COLUMN region TEXT NOT NULL DEFAULT 'Global'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sources_region ON sources(region)")
            }
        }

        private val MIGRATIONS = arrayOf(MIGRATION_1_2)

        fun getInstance(context: Context): ReelXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReelXDatabase::class.java,
                    "reelx_database.db"
                )
                    .addMigrations(*MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
