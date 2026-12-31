package com.imayx.reelx

import android.net.Uri
import android.webkit.WebView
import com.imayx.reelx.adapters.GenericVideoSiteAdapter
import com.imayx.reelx.adapters.TikPornAdapter
import com.imayx.reelx.adapters.WebsiteAdapter
import com.imayx.reelx.adapters.XXXFollowAdapter
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

class WebsiteManager(private val settingsManager: SettingsManager) {

    private val adapters: Map<VideoSource, WebsiteAdapter> = buildMap {
        put(VideoSource.TIK_PORN, TikPornAdapter())
        put(VideoSource.XXX_FOLLOW, XXXFollowAdapter())
        VideoSource.entries.forEach { src ->
            if (!containsKey(src)) {
                put(
                    src,
                    GenericVideoSiteAdapter(
                        source = src,
                        blocksCrossOriginIframeEmbedding = src == VideoSource.PORN_TOK
                    )
                )
            }
        }
    }

    fun adapterFor(source: VideoSource): WebsiteAdapter =
        adapters[source] ?: error("No WebsiteAdapter registered for $source")

    fun isAllowedNavigation(source: VideoSource, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        if (AdBlocker.isBlockedHost(host)) return false
        if (source.matchesHost(host)) return true
        return adapterFor(source).extraAllowedNavigationHosts.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }

    fun applyCleanMode(webView: WebView, source: VideoSource) {
        val script = adapterFor(source).buildInjectScript(settingsManager.cleanModeEnabled)
        webView.evaluateJavascript(script, null)
    }

    fun inspectPageHealth(
        webView: WebView,
        source: VideoSource,
        onResult: (hasVideosOrFeed: Boolean, hasDialogOrGate: Boolean, isChallengeOrEmpty: Boolean) -> Unit
    ) {
        val selectorsJson = JSONArray(adapterFor(source).feedContainerSelectors).toString()
        val js = """
            (function() {
              try {
                var selectors = $selectorsJson;
                var hasVideo = document.querySelectorAll('video').length > 0;
                var hasFeed = hasVideo;
                if (!hasFeed) {
                  for (var i = 0; i < selectors.length; i++) {
                    if (document.querySelector(selectors[i])) { hasFeed = true; break; }
                  }
                }
                var hasGate = !!document.querySelector(
                  '[role="dialog"], [aria-modal="true"], [class*="ageVerif"], [class*="age-gate"], [class*="consent"], [class*="login"]'
                );
                var text = (document.body && document.body.innerText || '').trim();
                var emptyOrChallenge = text.length < 20 || /Just a moment|cf-browser-verification/i.test(document.title || '');
                return JSON.stringify({ hasFeed: hasFeed, hasGate: hasGate, empty: emptyOrChallenge });
              } catch (e) {
                return JSON.stringify({ hasFeed: true, hasGate: false, empty: false });
              }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { raw ->
            try {
                val jsonString = if (raw != null && raw.startsWith("\"")) {
                    JSONTokener(raw).nextValue().toString()
                } else {
                    raw ?: "{}"
                }
                val unwrapped = JSONObject(jsonString)
                onResult(
                    unwrapped.optBoolean("hasFeed", true),
                    unwrapped.optBoolean("hasGate", false),
                    unwrapped.optBoolean("empty", false)
                )
            } catch (_: Throwable) {
                onResult(true, false, false)
            }
        }
    }
}
