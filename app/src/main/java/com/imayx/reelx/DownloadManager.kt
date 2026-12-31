package com.imayx.reelx

import android.app.DownloadManager as AndroidDownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import androidx.core.content.FileProvider
import com.imayx.reelx.data.DownloadDao
import com.imayx.reelx.data.DownloadEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Native download manager backed by Android DownloadManager and Room.
 * Strictly downloads only direct, unprotected HTTPS video files exposed by the
 * page (no DRM/HLS/DASH/paywall bypass).
 */
class DownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val settingsManager: SettingsManager
) {
    private val sysDm = context.getSystemService(Context.DOWNLOAD_SERVICE) as AndroidDownloadManager

    fun observeDownloads(): Flow<List<DownloadEntity>> = downloadDao.observeAll()
    fun observeCompletedCount(): Flow<Int> = downloadDao.observeCompletedCount()
    fun observeTotalBytes(): Flow<Long> = downloadDao.observeTotalBytes()

    fun isDirectPermittedVideoUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase()
        if (!lower.startsWith("https://")) return false
        if (lower.contains(".m3u8") || lower.contains(".mpd")) return false
        return lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".mov")
    }

    suspend fun enqueueDownload(sourceId: String, videoUrl: String): Long = withContext(Dispatchers.IO) {
        val ext = if (videoUrl.lowercase().contains(".webm")) ".webm" else ".mp4"
        val fileName = "ReelX_${sourceId}_${System.currentTimeMillis()}$ext"
        val req = AndroidDownloadManager.Request(Uri.parse(videoUrl))
            .setTitle(fileName)
            .setDescription(sourceId)
            .setAllowedOverMetered(!settingsManager.wifiOnlyDownloads)
            .setNotificationVisibility(
                if (settingsManager.downloadNotifications)
                    AndroidDownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                else AndroidDownloadManager.Request.VISIBILITY_HIDDEN
            )
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        CookieManager.getInstance().getCookie(videoUrl)?.let { req.addRequestHeader("Cookie", it) }
        val sysId = sysDm.enqueue(req)
        val outFile = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
        downloadDao.insert(
            DownloadEntity(
                systemDownloadId = sysId,
                sourceId = sourceId,
                originalUrl = videoUrl,
                fileName = fileName,
                filePath = outFile.absolutePath,
                status = "DOWNLOADING"
            )
        )
    }

    suspend fun refreshStatuses() = withContext(Dispatchers.IO) {
        val items = downloadDao.getAll()
        for (item in items) {
            if (item.systemDownloadId < 0L || item.status == "COMPLETED") continue
            val q = AndroidDownloadManager.Query().setFilterById(item.systemDownloadId)
            sysDm.query(q)?.use { c ->
                if (c.moveToFirst()) {
                    val statusInt = c.getInt(c.getColumnIndexOrThrow(AndroidDownloadManager.COLUMN_STATUS))
                    val total = c.getLong(c.getColumnIndexOrThrow(AndroidDownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val soFar = c.getLong(c.getColumnIndexOrThrow(AndroidDownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val mapped = when (statusInt) {
                        AndroidDownloadManager.STATUS_SUCCESSFUL -> "COMPLETED"
                        AndroidDownloadManager.STATUS_FAILED -> "FAILED"
                        AndroidDownloadManager.STATUS_PAUSED -> "PAUSED"
                        else -> "DOWNLOADING"
                    }
                    val completedAt = if (mapped == "COMPLETED") System.currentTimeMillis() else 0L
                    downloadDao.updateProgress(item.downloadId, mapped, total.coerceAtLeast(0L), soFar.coerceAtLeast(0L), item.filePath, completedAt)
                }
            }
        }
    }

    suspend fun deleteDownload(item: DownloadEntity, deleteFile: Boolean = true) = withContext(Dispatchers.IO) {
        if (item.systemDownloadId >= 0L) {
            try { sysDm.remove(item.systemDownloadId) } catch (_: Throwable) {}
        }
        if (deleteFile && item.filePath.isNotBlank()) {
            try { File(item.filePath).delete() } catch (_: Throwable) {}
        }
        downloadDao.deleteById(item.downloadId)
    }

    suspend fun clearAllDownloads(deleteFiles: Boolean) = withContext(Dispatchers.IO) {
        val all = downloadDao.getAll()
        for (item in all) deleteDownload(item, deleteFiles)
    }

    fun openDownload(item: DownloadEntity): Boolean {
        return try {
            val f = File(item.filePath)
            if (!f.exists()) return false
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val mime = if (item.fileName.lowercase().endsWith(".webm")) "video/webm" else "video/mp4"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
