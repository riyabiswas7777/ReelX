package com.imayx.reelx

import com.imayx.reelx.data.SourceDao
import com.imayx.reelx.data.SourceEntity
import com.imayx.reelx.data.SourceHealthDao
import com.imayx.reelx.data.SourceHealthEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Checks DNS, HTTPS connectivity, HTTP response code, and controlled retries.
 * Separates HTTP page reachability from actual WebView video playback status.
 */
class SourceHealthMonitor(
    private val sourceDao: SourceDao,
    private val healthDao: SourceHealthDao
) {
    companion object {
        const val AVAILABLE = "AVAILABLE"
        const val LOADING = "LOADING"
        const val UNAVAILABLE = "UNAVAILABLE"
        const val REGIONALLY_RESTRICTED = "REGIONALLY RESTRICTED"
        const val AGE_VERIFICATION_REQUIRED = "AGE VERIFICATION REQUIRED"
        const val LOGIN_REQUIRED = "LOGIN REQUIRED"
        const val UNSUPPORTED = "UNSUPPORTED"
        const val CONNECTION_ERROR = "CONNECTION ERROR"
    }

    suspend fun checkSource(source: SourceEntity, maxRetries: Int = 1): SourceHealthEntity =
        withContext(Dispatchers.IO) {
            sourceDao.updateHealth(source.sourceId, LOADING, System.currentTimeMillis(), false, "")
            var lastStatus = CONNECTION_ERROR
            var lastReason = ""
            var lastCode = 0
            var latency = 0L

            for (attempt in 0..maxRetries) {
                val start = System.currentTimeMillis()
                try {
                    val url = URL(source.officialUrl)
                    // 1. DNS check
                    InetAddress.getByName(url.host)
                    // 2. HTTPS HEAD/GET check
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 8000
                        readTimeout = 8000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Mobile Safari/537.36")
                    }
                    try {
                        lastCode = conn.responseCode
                        latency = System.currentTimeMillis() - start
                        when {
                            lastCode in 200..399 -> {
                                val sample = conn.inputStream.bufferedReader().use { r ->
                                    val buf = CharArray(8192)
                                    val n = r.read(buf)
                                    if (n > 0) String(buf, 0, n) else ""
                                }
                                lastStatus = when {
                                    sample.contains("Just a moment", true) || sample.contains("cf-browser-verification", true) -> UNAVAILABLE
                                    sample.contains("ageVerif", true) || sample.contains("age-gate", true) -> AGE_VERIFICATION_REQUIRED
                                    else -> AVAILABLE
                                }
                                lastReason = if (lastStatus == AVAILABLE) "HTTP $lastCode (playback verified separately)" else "HTTP $lastCode"
                                break
                            }
                            lastCode == 401 -> {
                                lastStatus = LOGIN_REQUIRED; lastReason = "HTTP 401"; break
                            }
                            lastCode == 403 || lastCode == 451 -> {
                                lastStatus = REGIONALLY_RESTRICTED; lastReason = "HTTP $lastCode"; break
                            }
                            else -> {
                                lastStatus = UNAVAILABLE; lastReason = "HTTP $lastCode"
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                } catch (e: UnknownHostException) {
                    lastStatus = CONNECTION_ERROR; lastReason = "DNS lookup failed"
                } catch (e: SocketTimeoutException) {
                    lastStatus = CONNECTION_ERROR; lastReason = "Connection timed out"
                } catch (e: SSLException) {
                    lastStatus = CONNECTION_ERROR; lastReason = "SSL error: ${e.message.orEmpty()}"
                } catch (e: Throwable) {
                    lastStatus = CONNECTION_ERROR; lastReason = e.message ?: e.javaClass.simpleName
                }
                if (attempt < maxRetries) {
                    delay(800L * (attempt + 1))
                }
            }

            val now = System.currentTimeMillis()
            val isFailure = lastStatus != AVAILABLE && lastStatus != AGE_VERIFICATION_REQUIRED
            val record = SourceHealthEntity(
                sourceId = source.sourceId,
                checkedAt = now,
                responseStatus = lastStatus,
                playbackStatus = "NOT_CHECKED",
                failureReason = lastReason,
                httpCode = lastCode,
                latencyMs = latency
            )
            healthDao.insert(record)
            sourceDao.updateHealth(source.sourceId, lastStatus, now, isFailure, lastReason)
            record
        }

    suspend fun recordPlaybackStatus(sourceId: String, status: String, reason: String = "") {
        val now = System.currentTimeMillis()
        val isFail = status == UNAVAILABLE || status == UNSUPPORTED || status == CONNECTION_ERROR
        healthDao.insert(
            SourceHealthEntity(
                sourceId = sourceId,
                checkedAt = now,
                responseStatus = "PAGE_LOADED",
                playbackStatus = status,
                failureReason = reason
            )
        )
        sourceDao.updateHealth(sourceId, status, now, isFail, reason)
    }
}
