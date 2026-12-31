package com.imayx.reelx

import android.webkit.WebView
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Coordinates visible-only playback, muted preference, playback position memory,
 * and safe metadata/direct-URL queries (no DRM/HLS/DASH extraction).
 */
class VideoPlaybackManager(private val settingsManager: SettingsManager) {

    data class ActiveMediaInfo(val url: String, val title: String, val thumbnail: String, val directVideoUrl: String)

    fun isMuted(): Boolean = settingsManager.mutedByDefault

    fun installPlaybackController(webView: WebView) {
        val muteFlag = if (settingsManager.mutedByDefault) "true" else "false"
        val autoPlayFlag = if (settingsManager.autoPlay) "true" else "false"
        val speedVal = settingsManager.playbackSpeed.removeSuffix("x").toFloatOrNull() ?: 1.0f
        webView.evaluateJavascript(
            "window.__reelxMuted=$muteFlag;window.__reelxAutoPlay=$autoPlayFlag;window.__reelxSpeed=$speedVal;$CONTROLLER_SCRIPT",
            null
        )
    }

    fun setMuted(webView: WebView, muted: Boolean) {
        if (settingsManager.rememberMute) settingsManager.mutedByDefault = muted
        val flag = if (muted) "true" else "false"
        webView.evaluateJavascript(
            "try{window.__reelxMuted=$flag;document.querySelectorAll('video').forEach(function(v){v.muted=$flag;});}catch(e){}",
            null
        )
    }

    fun queryActiveMediaInfo(webView: WebView, callback: (ActiveMediaInfo) -> Unit) {
        val js = """
            (function(){
              try {
                var list = document.querySelectorAll('video');
                var best = null, bestArea = 0;
                for (var i = 0; i < list.length; i++) {
                  var v = list[i];
                  var r = v.getBoundingClientRect();
                  var vw = Math.max(0, Math.min(r.right, window.innerWidth) - Math.max(r.left, 0));
                  var vh = Math.max(0, Math.min(r.bottom, window.innerHeight) - Math.max(r.top, 0));
                  var area = vw * vh;
                  if (area > bestArea) { bestArea = area; best = v; }
                }
                var src = '';
                var poster = '';
                if (best) {
                  src = best.currentSrc || best.src || '';
                  if (!src) { var s = best.querySelector('source[src]'); if (s) src = s.src || ''; }
                  poster = best.poster || '';
                }
                return JSON.stringify({
                  url: window.location.href || '',
                  title: document.title || '',
                  thumbnail: poster,
                  directVideoUrl: src
                });
              } catch (e) {
                return JSON.stringify({ url: '', title: '', thumbnail: '', directVideoUrl: '' });
              }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            try {
                val str = if (raw != null && raw.startsWith("\"")) JSONTokener(raw).nextValue().toString() else (raw ?: "{}")
                val o = JSONObject(str)
                callback(
                    ActiveMediaInfo(
                        url = o.optString("url"),
                        title = o.optString("title"),
                        thumbnail = o.optString("thumbnail"),
                        directVideoUrl = o.optString("directVideoUrl")
                    )
                )
            } catch (_: Throwable) {
                callback(ActiveMediaInfo(webView.url.orEmpty(), webView.title.orEmpty(), "", ""))
            }
        }
    }

    fun pauseAll(webView: WebView) {
        webView.evaluateJavascript(PAUSE_ALL_SCRIPT, null)
    }

    fun resumeVisible(webView: WebView) {
        if (settingsManager.autoPlay) {
            webView.evaluateJavascript(RESUME_VISIBLE_SCRIPT, null)
        }
    }

    companion object {
        private val CONTROLLER_SCRIPT = """
            (function() {
              if (window.__reelxPlaybackInstalled) {
                if (window.__reelxScanVideos) { window.__reelxScanVideos(); }
                return;
              }
              window.__reelxPlaybackInstalled = true;
              if (typeof window.__reelxMuted !== 'boolean') { window.__reelxMuted = true; }
              if (typeof window.__reelxAutoPlay !== 'boolean') { window.__reelxAutoPlay = true; }
              var saved = new WeakMap(), userPaused = new WeakSet(), observed = new WeakSet(), active = null;
              function pauseOthers(keep) {
                var all = document.querySelectorAll('video');
                for (var i = 0; i < all.length; i++) {
                  var v = all[i];
                  if (v !== keep && !v.paused) {
                    try {
                      if (isFinite(v.currentTime) && v.currentTime > 0) saved.set(v, v.currentTime);
                      v.dataset.reelxSysPause = '1'; v.pause();
                    } catch (e) {}
                  }
                }
              }
              function tryPlay(v) {
                if (!v || !window.__reelxAutoPlay || userPaused.has(v)) return;
                if (active && active !== v) pauseOthers(v);
                try {
                  v.muted = !!window.__reelxMuted;
                  if (window.__reelxSpeed) v.playbackRate = window.__reelxSpeed;
                  var pos = saved.get(v);
                  if (pos && v.readyState >= 1 && Math.abs(v.currentTime - pos) > 1.0 && !v.ended) v.currentTime = pos;
                } catch (e) {}
                active = v;
                try { var p = v.play(); if (p && p.catch) p.catch(function(){}); } catch (e) {}
              }
              var ratios = new Map();
              var obs = ('IntersectionObserver' in window) ? new IntersectionObserver(function(entries) {
                for (var i = 0; i < entries.length; i++) {
                  var e = entries[i], v = e.target;
                  ratios.set(v, e.isIntersecting ? e.intersectionRatio : 0);
                  if (!e.isIntersecting || e.intersectionRatio < 0.35) {
                    if (!v.paused) {
                      try {
                        if (isFinite(v.currentTime) && v.currentTime > 0) saved.set(v, v.currentTime);
                        v.dataset.reelxSysPause = '1'; v.pause();
                      } catch (err) {}
                    }
                    if (!e.isIntersecting) userPaused.delete(v);
                  }
                }
                var best = null, bestR = 0.55;
                ratios.forEach(function(r, vid) {
                  if (!document.contains(vid)) { ratios.delete(vid); return; }
                  if (r > bestR) { bestR = r; best = vid; }
                });
                if (best) tryPlay(best);
              }, { threshold: [0, 0.25, 0.35, 0.55, 0.75, 0.95] }) : null;
              function attach(v) {
                if (!v || observed.has(v)) return;
                observed.add(v);
                try {
                  v.setAttribute('playsinline', ''); v.setAttribute('webkit-playsinline', '');
                  v.defaultMuted = !!window.__reelxMuted; v.muted = !!window.__reelxMuted;
                  if (window.__reelxSpeed) v.playbackRate = window.__reelxSpeed;
                } catch (e) {}
                v.addEventListener('play', function() { userPaused.delete(v); active = v; pauseOthers(v); }, true);
                v.addEventListener('pause', function() {
                  if (isFinite(v.currentTime) && v.currentTime > 0) saved.set(v, v.currentTime);
                  if (v.dataset.reelxSysPause === '1') delete v.dataset.reelxSysPause;
                  else if (!v.ended) userPaused.add(v);
                }, true);
                if (obs) obs.observe(v);
              }
              function scan() { var list = document.querySelectorAll('video'); for (var i = 0; i < list.length; i++) attach(list[i]); }
              window.__reelxScanVideos = scan;
              window.__reelxPauseAll = function() { pauseOthers(null); };
              window.__reelxResumeVisible = function() {
                scan(); var best = null, bestR = 0.55;
                ratios.forEach(function(r, vid) { if (document.contains(vid) && r > bestR) { bestR = r; best = vid; } });
                if (best) tryPlay(best);
              };
              scan();
              if ('MutationObserver' in window && document.documentElement) {
                new MutationObserver(scan).observe(document.documentElement, { childList: true, subtree: true });
              }
            })();
        """.trimIndent()
        private const val PAUSE_ALL_SCRIPT = "try{if(window.__reelxPauseAll){window.__reelxPauseAll();}else{document.querySelectorAll('video').forEach(function(v){try{v.pause();}catch(e){}});}}catch(e){}"
        private const val RESUME_VISIBLE_SCRIPT = "try{if(window.__reelxResumeVisible){window.__reelxResumeVisible();}}catch(e){}"
    }
}
