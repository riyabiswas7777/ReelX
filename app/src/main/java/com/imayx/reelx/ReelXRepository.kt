package com.imayx.reelx

import android.app.Application
import android.content.Context
import com.imayx.reelx.data.ReelXDatabase

/**
 * Shared repository wiring Room DAOs and all ReelX managers cleanly.
 */
class ReelXRepository(context: Context) {
    val db: ReelXDatabase = ReelXDatabase.getInstance(context)
    val settingsManager = SettingsManager(context, db.settingsDao())
    val sourceManager = SourceManager(db.sourceDao(), settingsManager)
    val healthMonitor = SourceHealthMonitor(db.sourceDao(), db.sourceHealthDao())
    val bookmarkManager = BookmarkManager(db.bookmarkDao())
    val downloadManager = DownloadManager(context, db.downloadDao(), settingsManager)
    val searchManager = SearchManager(
        db.sourceDao(), db.bookmarkDao(), db.downloadDao(), db.historyDao(), db.searchHistoryDao()
    )
    val advertisementManager = AdvertisementManager(db.advertisementDao())
    val statisticsManager = StatisticsManager(context)
    val privacyManager = PrivacyManager(context, db.historyDao())
    val videoPlaybackManager = VideoPlaybackManager(settingsManager)
    val videoOverlayManager = VideoOverlayManager(context)
}
