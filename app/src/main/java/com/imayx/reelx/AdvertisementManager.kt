package com.imayx.reelx

import com.imayx.reelx.data.AdvertisementDao
import com.imayx.reelx.data.AdvertisementEntity
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger

/**
 * Tracks ONLY genuine, verified ReelX ad callbacks separately from blocked
 * third-party website ad subresources. Never fabricates impressions or rewards.
 */
class AdvertisementManager(private val advertisementDao: AdvertisementDao) {
    data class AdSummary(
        val displayedToday: Int,
        val completedToday: Int,
        val rewardedCompletedToday: Int,
        val dailyRewardedLimit: Int,
        val remainingOpportunities: Int,
        val totalRewardsVerified: Int,
        val lastWatchedAt: Long?,
        val loadFailuresToday: Int,
        val thirdPartyBlockedResourcesSession: Int
    )

    private val blockedThirdPartyResources = AtomicInteger(0)
    val dailyRewardedLimit: Int = 5

    fun observeHistory(): Flow<List<AdvertisementEntity>> = advertisementDao.observeAll()

    fun incrementBlockedThirdPartyResource() {
        blockedThirdPartyResources.incrementAndGet()
    }

    fun blockedThirdPartyCount(): Int = blockedThirdPartyResources.get()

    suspend fun recordVerifiedAdEvent(
        provider: String,
        adType: String,
        completed: Boolean,
        rewardVerified: Boolean,
        note: String = ""
    ) {
        advertisementDao.insert(
            AdvertisementEntity(
                adProvider = provider,
                adType = adType,
                completed = completed,
                rewardVerified = rewardVerified,
                note = note
            )
        )
    }

    suspend fun getTodaySummary(): AdSummary {
        val startOfDay = startOfTodayMillis()
        val displayed = advertisementDao.countDisplayedSince(startOfDay)
        val completed = advertisementDao.countCompletedSince(startOfDay)
        val rewarded = advertisementDao.countRewardedCompletedSince(startOfDay)
        val totalRewards = advertisementDao.countTotalRewardsVerified()
        val failures = advertisementDao.countFailuresSince(startOfDay)
        val last = advertisementDao.lastCompletedTimestamp()
        return AdSummary(
            displayedToday = displayed,
            completedToday = completed,
            rewardedCompletedToday = rewarded,
            dailyRewardedLimit = dailyRewardedLimit,
            remainingOpportunities = (dailyRewardedLimit - rewarded).coerceAtLeast(0),
            totalRewardsVerified = totalRewards,
            lastWatchedAt = last,
            loadFailuresToday = failures,
            thirdPartyBlockedResourcesSession = blockedThirdPartyResources.get()
        )
    }

    suspend fun clearStatistics() {
        advertisementDao.clearAll()
        blockedThirdPartyResources.set(0)
    }

    private fun startOfTodayMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
