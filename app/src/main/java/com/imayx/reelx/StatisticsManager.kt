package com.imayx.reelx

import android.content.Context
import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Records genuine foreground viewing time and process network consumption.
 */
class StatisticsManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("reelx_stats", Context.MODE_PRIVATE)
    private var sessionStartElapsed = 0L

    fun onViewerResumed() {
        if (sessionStartElapsed == 0L) {
            sessionStartElapsed = SystemClock.elapsedRealtime()
        }
    }

    fun onViewerPaused() {
        if (sessionStartElapsed == 0L) return
        val deltaMs = (SystemClock.elapsedRealtime() - sessionStartElapsed).coerceAtLeast(0L)
        sessionStartElapsed = 0L
        if (deltaMs <= 0L) return

        val dayKey = "day_" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val monthKey = "month_" + SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        prefs.edit {
            putLong(dayKey, prefs.getLong(dayKey, 0L) + deltaMs)
            putLong(monthKey, prefs.getLong(monthKey, 0L) + deltaMs)
        }
    }

    fun viewingTimeTodayMs(): Long {
        val dayKey = "day_" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val active = if (sessionStartElapsed > 0L) (SystemClock.elapsedRealtime() - sessionStartElapsed).coerceAtLeast(0L) else 0L
        return prefs.getLong(dayKey, 0L) + active
    }

    fun viewingTimeThisMonthMs(): Long {
        val monthKey = "month_" + SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val active = if (sessionStartElapsed > 0L) (SystemClock.elapsedRealtime() - sessionStartElapsed).coerceAtLeast(0L) else 0L
        return prefs.getLong(monthKey, 0L) + active
    }

    fun appDataBytes(): Long {
        val uid = Process.myUid()
        val rx = TrafficStats.getUidRxBytes(uid)
        val tx = TrafficStats.getUidTxBytes(uid)
        return ((if (rx > 0) rx else 0L) + (if (tx > 0) tx else 0L))
    }

    fun formatDuration(ms: Long): String {
        val totalSec = ms / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
