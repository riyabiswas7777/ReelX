package com.imayx.reelx

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import com.imayx.reelx.data.HistoryDao

class PrivacyManager(
    private val context: Context,
    private val historyDao: HistoryDao? = null
) {
    fun isMultiProfileSupported(): Boolean =
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    fun profileNameFor(sourceId: String, privateMode: Boolean): String =
        if (privateMode) "reelx_priv_$sourceId" else "reelx_$sourceId"

    suspend fun clearHistory(webViews: Collection<WebView>) {
        webViews.forEach { it.clearHistory(); it.clearFormData() }
        historyDao?.clearAll()
    }

    fun clearCache(webViews: Collection<WebView>) {
        webViews.forEach { it.clearCache(true) }
        try { WebStorage.getInstance().deleteAllData() } catch (_: Throwable) {}
    }

    fun clearCookies(sourceIds: List<String>, webViews: Collection<WebView>, onComplete: () -> Unit = {}) {
        if (isMultiProfileSupported()) {
            val store = ProfileStore.getInstance()
            sourceIds.forEach { sid ->
                listOf(profileNameFor(sid, false), profileNameFor(sid, true)).forEach { pname ->
                    try {
                        store.getProfile(pname)?.let { p ->
                            p.cookieManager.removeAllCookies(null)
                            p.cookieManager.flush()
                            p.webStorage.deleteAllData()
                        }
                    } catch (_: Throwable) {}
                }
            }
        }
        val cm = CookieManager.getInstance()
        cm.removeAllCookies {
            cm.flush()
            try { WebStorage.getInstance().deleteAllData() } catch (_: Throwable) {}
            webViews.forEach { it.clearCache(true) }
            onComplete()
        }
    }

    fun clearPrivateSessionData(sourceIds: List<String>, privateWebViews: Collection<WebView>) {
        privateWebViews.forEach { it.clearHistory(); it.clearCache(true); it.clearFormData() }
        if (isMultiProfileSupported()) {
            val store = ProfileStore.getInstance()
            sourceIds.forEach { sid ->
                val name = profileNameFor(sid, true)
                try {
                    store.getProfile(name)?.let { p ->
                        p.cookieManager.removeAllCookies(null)
                        p.cookieManager.flush()
                        p.webStorage.deleteAllData()
                    }
                    store.deleteProfile(name)
                } catch (_: Throwable) {}
            }
        } else {
            val cm = CookieManager.getInstance()
            cm.removeSessionCookies(null)
            cm.flush()
        }
    }

    fun privacyPolicyTitle(): String = context.getString(R.string.privacy_policy_title)
    fun privacyPolicyBody(): String = context.getString(R.string.privacy_policy_body)
}
