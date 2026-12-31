package com.imayx.reelx

import android.webkit.WebView
import org.json.JSONTokener

/**
 * Coordinates visible-only muted autoplay, native mute toggle, playback position
 * memory across scroll/tab switches, and direct unprotected video URL inspection
 * for the user-initiated Download button (no DRM/blob/HLS extraction).
 */
class VideoPlaybackManager {

    var isMutedByDefault: Boolean = true
        private set

    fun installPlaybackController(webView: WebView) {
        val muteFlag = if (isMutedByDefault) "true" else "false"
        webView.evaluateJavascript("window.__reelxMuted=$muteFlag;$CONTROLLER_SCRIPT", null)
    }

    fun setMuted(webView: WebView, muted: Boolean) {
        isMutedByDefault = muted
        val flag = if (muted) "true" else "false"
        webView.evaluateJavascript(
            "try{window.__reelxMuted=$flag;document.querySelectorAll('video').forEach(function(v){v.muted=$flag;});}catch(e){}",
            null
        )
    }

    fun queryActiveDirectVideoUrl(webView: WebView, callback: (String?) -> Unit) {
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
                if (!best) return '';
                var src = best.currentSrc || best.src || '';
                if (!src) {
                  var s = best.querySelector('source[src]');
                  if (s) src = s.src || '';
                }
                return src;
              } catch (e) { return ''; }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            val result = try {
                if (raw != null && raw.startsWith("\"")) {
                    JSONTokener(raw).nextValue().toString()
                } else {
                    raw.orEmpty()
                }
            } catch (_: Throwable) {
                ""
            }
            callback(result.takeIf { it.isNotBlank() })
        }
    }

    fun pauseAll(webView: WebView) {
        webView.evaluateJavascript(PAUSE_ALL_SCRIPT, null)
    }

    fun resumeVisible(webView: WebView) {
        webView.evaluateJavascript(RESUME_VISIBLE_SCRIPT, null)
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

              var savedPositions = new WeakMap();
              var userPaused = new WeakSet();
              var observed = new WeakSet();
              var activeVideo = null;

              function pauseOthers(keep) {
                var all = document.querySelectorAll('video');
                for (var i = 0; i < all.length; i++) {
                  var v = all[i];
                  if (v !== keep && !v.paused) {
                    try {
                      if (isFinite(v.currentTime) && v.currentTime > 0) {
                        savedPositions.set(v, v.currentTime);
                      }
                      v.dataset.reelxSysPause = '1';
                      v.pause();
                    } catch (e) {}
                  }
                }
              }

              function tryPlay(v) {
                if (!v || userPaused.has(v)) return;
                if (activeVideo && activeVideo !== v) { pauseOthers(v); }
                try {
                  v.muted = !!window.__reelxMuted;
                  var saved = savedPositions.get(v);
                  if (saved && v.readyState >= 1 && Math.abs(v.currentTime - saved) > 1.0 && !v.ended) {
                    v.currentTime = saved;
                  }
                } catch (e) {}
                activeVideo = v;
                try {
                  var p = v.play();
                  if (p && typeof p.catch === 'function') { p.catch(function() {}); }
                } catch (e) {}
              }

              var ratios = new Map();
              var observer = ('IntersectionObserver' in window) ? new IntersectionObserver(function(entries) {
                for (var i = 0; i < entries.length; i++) {
                  var entry = entries[i];
                  var v = entry.target;
                  ratios.set(v, entry.isIntersecting ? entry.intersectionRatio : 0);
                  if (!entry.isIntersecting || entry.intersectionRatio < 0.35) {
                    if (!v.paused) {
                      try {
                        if (isFinite(v.currentTime) && v.currentTime > 0) {
                          savedPositions.set(v, v.currentTime);
                        }
                        v.dataset.reelxSysPause = '1';
                        v.pause();
                      } catch (e) {}
                    }
                    if (!entry.isIntersecting) { userPaused.delete(v); }
                  }
                }
                var best = null, bestRatio = 0.55;
                ratios.forEach(function(ratio, vid) {
                  if (!document.contains(vid)) { ratios.delete(vid); return; }
                  if (ratio > bestRatio) { bestRatio = ratio; best = vid; }
                });
                if (best) { tryPlay(best); }
              }, { threshold: [0, 0.25, 0.35, 0.55, 0.75, 0.95] }) : null;

              function attachVideo(v) {
                if (!v || observed.has(v)) return;
                observed.add(v);
                try {
                  v.setAttribute('playsinline', '');
                  v.setAttribute('webkit-playsinline', '');
                  v.defaultMuted = !!window.__reelxMuted;
                  v.muted = !!window.__reelxMuted;
                } catch (e) {}
                v.addEventListener('play', function() {
                  userPaused.delete(v);
                  activeVideo = v;
                  pauseOthers(v);
                }, true);
                v.addEventListener('pause', function() {
                  if (isFinite(v.currentTime) && v.currentTime > 0) {
                    savedPositions.set(v, v.currentTime);
                  }
                  if (v.dataset.reelxSysPause === '1') {
                    delete v.dataset.reelxSysPause;
                  } else if (!v.ended) {
                    userPaused.add(v);
                  }
                }, true);
                if (observer) { observer.observe(v); }
              }

              function scanVideos() {
                var list = document.querySelectorAll('video');
                for (var i = 0; i < list.length; i++) { attachVideo(list[i]); }
              }

              window.__reelxScanVideos = scanVideos;
              window.__reelxPauseAll = function() { pauseOthers(null); };
              window.__reelxResumeVisible = function() {
                scanVideos();
                var best = null, bestRatio = 0.55;
                ratios.forEach(function(ratio, vid) {
                  if (document.contains(vid) && ratio > bestRatio) {
                    bestRatio = ratio; best = vid;
                  }
                });
                if (best) { tryPlay(best); }
              };

              scanVideos();
              if ('MutationObserver' in window && document.documentElement) {
                var mo = new MutationObserver(function() { scanVideos(); });
                mo.observe(document.documentElement, { childList: true, subtree: true });
              }
            })();
        """.trimIndent()

        private const val PAUSE_ALL_SCRIPT =
            "try{if(window.__reelxPauseAll){window.__reelxPauseAll();}else{document.querySelectorAll('video').forEach(function(v){try{v.pause();}catch(e){}});}}catch(e){}"

        private const val RESUME_VISIBLE_SCRIPT =
            "try{if(window.__reelxResumeVisible){window.__reelxResumeVisible();}}catch(e){}"
    }
}
