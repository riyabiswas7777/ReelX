package com.imayx.reelx.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY isDefault DESC, category ASC, name ASC")
    fun observeAll(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources ORDER BY isDefault DESC, name ASC")
    suspend fun getAll(): List<SourceEntity>

    @Query("SELECT * FROM sources WHERE enabled = 1 ORDER BY isDefault DESC, name ASC")
    suspend fun getEnabled(): List<SourceEntity>

    @Query("SELECT * FROM sources WHERE sourceId = :id LIMIT 1")
    suspend fun getById(id: String): SourceEntity?

    @Query("SELECT COUNT(*) FROM sources")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<SourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SourceEntity>)

    @Update
    suspend fun update(source: SourceEntity)

    @Query("UPDATE sources SET isDefault = (sourceId = :id)")
    suspend fun setDefault(id: String)

    @Query("UPDATE sources SET enabled = :enabled WHERE sourceId = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE sources SET sourceStatus = :status, lastChecked = :checkedAt, lastFailure = CASE WHEN :isFailure THEN :checkedAt ELSE lastFailure END, failureReason = :reason WHERE sourceId = :id")
    suspend fun updateHealth(id: String, status: String, checkedAt: Long, isFailure: Boolean, reason: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE title LIKE '%' || :q || '%' OR originalUrl LIKE '%' || :q || '%' ORDER BY savedAt DESC")
    suspend fun search(q: String): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE originalUrl = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?

    @Query("SELECT COUNT(*) FROM bookmarks")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE bookmarkId = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE originalUrl = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY downloadId DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads ORDER BY downloadId DESC")
    suspend fun getAll(): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE fileName LIKE '%' || :q || '%' ORDER BY downloadId DESC")
    suspend fun search(q: String): List<DownloadEntity>

    @Query("SELECT COUNT(*) FROM downloads WHERE status = 'COMPLETED'")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(fileSize), 0) FROM downloads WHERE status = 'COMPLETED'")
    fun observeTotalBytes(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadEntity): Long

    @Query("UPDATE downloads SET status = :status, fileSize = :fileSize, downloadedBytes = :downloaded, filePath = :path, completedAt = :completedAt WHERE downloadId = :id")
    suspend fun updateProgress(id: Long, status: String, fileSize: Long, downloaded: Long, path: String, completedAt: Long)

    @Query("DELETE FROM downloads WHERE downloadId = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM browsing_history ORDER BY visitedAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<BrowsingHistoryEntity>>

    @Query("SELECT * FROM browsing_history WHERE title LIKE '%' || :q || '%' OR originalUrl LIKE '%' || :q || '%' ORDER BY visitedAt DESC LIMIT 100")
    suspend fun search(q: String): List<BrowsingHistoryEntity>

    @Insert
    suspend fun insert(item: BrowsingHistoryEntity)

    @Query("DELETE FROM browsing_history")
    suspend fun clearAll()
}

@Dao
interface AdvertisementDao {
    @Query("SELECT * FROM advertisements ORDER BY displayedAt DESC LIMIT 200")
    fun observeAll(): Flow<List<AdvertisementEntity>>

    @Query("SELECT COUNT(*) FROM advertisements WHERE displayedAt >= :since")
    suspend fun countDisplayedSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM advertisements WHERE completed = 1 AND displayedAt >= :since")
    suspend fun countCompletedSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM advertisements WHERE adType = 'REWARDED' AND completed = 1 AND displayedAt >= :since")
    suspend fun countRewardedCompletedSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM advertisements WHERE rewardVerified = 1")
    suspend fun countTotalRewardsVerified(): Int

    @Query("SELECT COUNT(*) FROM advertisements WHERE adType = 'LOAD_FAILED' AND displayedAt >= :since")
    suspend fun countFailuresSince(since: Long): Int

    @Query("SELECT MAX(displayedAt) FROM advertisements WHERE completed = 1")
    suspend fun lastCompletedTimestamp(): Long?

    @Insert
    suspend fun insert(item: AdvertisementEntity)

    @Query("DELETE FROM advertisements")
    suspend fun clearAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT settingValue FROM settings WHERE settingKey = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setValue(entity: SettingsEntity)
}

@Dao
interface SourceHealthDao {
    @Query("SELECT * FROM source_health WHERE sourceId = :sourceId ORDER BY checkedAt DESC LIMIT 20")
    suspend fun recentFor(sourceId: String): List<SourceHealthEntity>

    @Insert
    suspend fun insert(item: SourceHealthEntity)

    @Query("DELETE FROM source_health")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}
