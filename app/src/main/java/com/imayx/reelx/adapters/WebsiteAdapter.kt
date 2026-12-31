package com.imayx.reelx.adapters

import com.imayx.reelx.AdBlocker
import com.imayx.reelx.VideoSource
import org.json.JSONObject

interface WebsiteAdapter {
    val source: VideoSource
    val cleanModeHideSelectors: List<String>
    val preservedSelectors: List<String>
    val feedContainerSelectors: List<String>
    val additionalCleanCss: String
    val postLoadScript: String
    val extraAllowedNavigationHosts: Set<String>
        get() = emptySet()
    val blocksCrossOriginIframeEmbedding: Boolean
        get() = false

    fun buildCleanModeCss(): String {
        val sb = StringBuilder()
        sb.append("html, body { background: #000000 !important; overscroll-behavior-y: contain; margin: 0 !important; padding: 0 !important; }\n")
        // One rule per selector so a renamed/invalid selector never discards the rest.
        for (selector in cleanModeHideSelectors) {
            sb.append(selector)
                .append(" { display: none !important; visibility: hidden !important; opacity: 0 !important;")
                .append(" pointer-events: none !important; height: 0 !important; max-height: 0 !important;")
                .append(" width: 0 !important; overflow: hidden !important; }\n")
        }
        // Cosmetic ad-slot removal (does not affect age gates, login, consent, or video playback).
        for (selector in AdBlocker.COSMETIC_AD_SELECTORS) {
            sb.append(selector)
                .append(" { display: none !important; visibility: hidden !important; opacity: 0 !important;")
                .append(" pointer-events: none !important; height: 0 !important; max-height: 0 !important; overflow: hidden !important; }\n")
        }
        sb.append(additionalCleanCss)
        return sb.toString()
    }

    fun buildInjectScript(cleanModeEnabled: Boolean): String {
        val styleId = "reelx-clean-style-${source.id}"
        val quotedId = JSONObject.quote(styleId)
        val observerKey = "__reelxCleanObs_${source.id}"
        if (!cleanModeEnabled) {
            return """
                (function() {
                  try {
                    if (window.$observerKey) { window.$observerKey.disconnect(); window.$observerKey = null; }
                    var el = document.getElementById($quotedId);
                    if (el && el.parentNode) { el.parentNode.removeChild(el); }
                  } catch (e) {}
                })();
            """.trimIndent()
        }
        val quotedCss = JSONObject.quote(buildCleanModeCss())
        return """
            (function() {
              try {
                var id = $quotedId;
                var css = $quotedCss;
                function apply() {
                  var root = document.head || document.documentElement;
                  if (!root) return;
                  var el = document.getElementById(id);
                  if (!el) {
                    el = document.createElement('style');
                    el.id = id;
                    root.appendChild(el);
                  }
                  if (el.textContent !== css) {
                    el.textContent = css;
                  } else if (el.parentNode && el !== el.parentNode.lastChild) {
                    el.parentNode.appendChild(el);
                  }
                }
                apply();
                $postLoadScript
                if (!window.$observerKey && 'MutationObserver' in window) {
                  var obs = new MutationObserver(function() {
                    if (!document.getElementById(id)) { apply(); }
                  });
                  obs.observe(document.documentElement, { childList: true, subtree: true });
                  window.$observerKey = obs;
                }
              } catch (e) {}
            })();
        """.trimIndent()
    }
}
