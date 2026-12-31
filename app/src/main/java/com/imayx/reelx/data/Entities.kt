package com.imayx.reelx.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sources",
    indices = [Index("enabled"), Index("sourceStatus"), Index("category"), Index("region")]
)
data class SourceEntity(
    @PrimaryKey val sourceId: String,
    val name: String,
    val officialUrl: String,
    val enabled: Boolean = true,
    val sourceStatus: String = "AVAILABLE",
    val lastChecked: Long = 0L,
    val lastFailure: Long = 0L,
    val failureReason: String = "",
    val adapterType: String,
    val category: String = "Short Video",
    val region: String = "Global",
    val feedType: String = "Vertical / Web",
    val guestAccessStatus: String = "Unknown",
    val loginRequired: Boolean = false,
    val subscriptionRequired: Boolean = false,
    val ageVerificationRequired: Boolean = true,
    val embeddingPermission: String = "Top-level WebView",
    val downloadPermission: Boolean = false,
    val officialAlternateDomain: String = "",
    val isDefault: Boolean = false
)

@Entity(
    tableName = "bookmarks",
    indices = [Index("sourceId"), Index("savedAt"), Index(value = ["originalUrl"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val bookmarkId: Long = 0L,
    val sourceId: String,
    val originalUrl: String,
    val title: String,
    val thumbnail: String = "",
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [Index("sourceId"), Index("status"), Index("systemDownloadId")]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val downloadId: Long = 0L,
    val systemDownloadId: Long = -1L,
    val sourceId: String,
    val originalUrl: String = "",
    val fileName: String,
    val filePath: String = "",
    val fileSize: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String = "PENDING",
    val completedAt: Long = 0L
)

@Entity(
    tableName = "browsing_history",
    indices = [Index("sourceId"), Index("visitedAt")]
)
data class BrowsingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val historyId: Long = 0L,
    val sourceId: String,
    val originalUrl: String,
    val title: String = "",
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "advertisements",
    indices = [Index("adType"), Index("displayedAt")]
)
data class AdvertisementEntity(
    @PrimaryKey(autoGenerate = true) val adId: Long = 0L,
    val adProvider: String,
    val adType: String,
    val displayedAt: Long = System.currentTimeMillis(),
    val completed: Boolean = false,
    val rewardVerified: Boolean = false,
    val note: String = ""
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val settingKey: String,
    val settingValue: String
)

@Entity(
    tableName = "source_health",
    indices = [Index("sourceId"), Index("checkedAt")]
)
data class SourceHealthEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceId: String,
    val checkedAt: Long = System.currentTimeMillis(),
    val responseStatus: String,
    val playbackStatus: String,
    val failureReason: String = "",
    val httpCode: Int = 0,
    val latencyMs: Long = 0L
)

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["query"], unique = true)]
)
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val query: String,
    val category: String = "ALL",
    val searchedAt: Long = System.currentTimeMillis()
)
