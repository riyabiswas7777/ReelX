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
    version = 1,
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

        // Ready for future schema versions without destructive data loss
        private val MIGRATIONS = emptyArray<Migration>()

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
