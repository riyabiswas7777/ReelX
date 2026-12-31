package com.imayx.reelx

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature

/**
 * Handles privacy controls: clearing history/cache/cookies, private browsing
 * isolation (using AndroidX WebKit multi-profiles when supported), and policy metadata.
 */
class PrivacyManager(private val context: Context) {

    fun isMultiProfileSupported(): Boolean =
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    fun profileNameFor(source: VideoSource, privateMode: Boolean): String =
        if (privateMode) {
            "reelx_private_${source.id}"
        } else {
            "reelx_${source.id}"
        }

    fun clearHistory(webViews: Collection<WebView>) {
        webViews.forEach { wv ->
            wv.clearHistory()
            wv.clearCache(true)
            wv.clearFormData()
        }
        try {
            WebStorage.getInstance().deleteAllData()
        } catch (_: Throwable) {
        }
    }

    fun clearCookies(webViews: Collection<WebView>, onComplete: () -> Unit = {}) {
        if (isMultiProfileSupported()) {
            val store = ProfileStore.getInstance()
            val profileNames = buildList {
                VideoSource.entries.forEach { src ->
                    add(profileNameFor(src, privateMode = false))
                    add(profileNameFor(src, privateMode = true))
                }
            }
            profileNames.forEach { name ->
                try {
                    val profile = store.getProfile(name)
                    if (profile != null) {
                        profile.cookieManager.removeAllCookies(null)
                        profile.cookieManager.flush()
                        profile.webStorage.deleteAllData()
                    }
                } catch (_: Throwable) {
                }
            }
        }

        val cm = CookieManager.getInstance()
        cm.removeAllCookies {
            cm.flush()
            try {
                WebStorage.getInstance().deleteAllData()
            } catch (_: Throwable) {
            }
            webViews.forEach { wv ->
                wv.clearCache(true)
            }
            onComplete()
        }
    }

    fun clearPrivateSessionData(privateWebViews: Collection<WebView>) {
        privateWebViews.forEach { wv ->
            wv.clearHistory()
            wv.clearCache(true)
            wv.clearFormData()
        }
        if (isMultiProfileSupported()) {
            val store = ProfileStore.getInstance()
            VideoSource.entries.forEach { src ->
                val name = profileNameFor(src, privateMode = true)
                try {
                    store.getProfile(name)?.let { profile ->
                        profile.cookieManager.removeAllCookies(null)
                        profile.cookieManager.flush()
                        profile.webStorage.deleteAllData()
                    }
                    store.deleteProfile(name)
                } catch (_: Throwable) {
                }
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
