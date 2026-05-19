package com.cctv.tvplayer

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.fragment.app.FragmentActivity

class PlaybackActivity : FragmentActivity() {

    companion object {
        const val EXTRA_SHOW_TITLE = "extra_show_title"
        const val EXTRA_EPISODE_NUMBER = "extra_episode_number"
        const val EXTRA_VSETID = "extra_vsetid"
        const val EXTRA_BASE_URL = "extra_base_url"
        private const val SEEK_SECONDS = 15
    }

    private lateinit var webView: WebView
    private lateinit var loadingOverlay: View
    private lateinit var audioManager: AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var overlayDismissed = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playback)

        webView = findViewById(R.id.playback_webview)
        loadingOverlay = findViewById(R.id.loading_overlay)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val showTitle = intent.getStringExtra(EXTRA_SHOW_TITLE) ?: ""
        val episodeNumber = intent.getIntExtra(EXTRA_EPISODE_NUMBER, 1)
        val baseUrl = intent.getStringExtra(EXTRA_BASE_URL) ?: ""

        // Setup loading overlay
        findViewById<TextView>(R.id.loading_title)?.text = showTitle.replace(Regex("[《》]"), "")
        findViewById<TextView>(R.id.loading_episode)?.text = "第 $episodeNumber 集"

        setupWebView()

        if (baseUrl.isNotBlank()) {
            webView.loadUrl(baseUrl)
        } else {
            finish()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = userAgentString.replace("; wv", "")
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectFullscreenCss(view)
                startCheckingVideoPlaying()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {}

        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.requestFocus()
    }

    private fun startCheckingVideoPlaying() {
        val checkRunnable = object : Runnable {
            override fun run() {
                if (overlayDismissed) return
                webView.evaluateJavascript(
                    "(function() { var v = document.querySelector('video'); return v && !v.paused && v.currentTime > 0; })();"
                ) { result ->
                    if (result == "true") {
                        dismissOverlay()
                    } else {
                        handler.postDelayed(this, 300)
                    }
                }
            }
        }
        handler.postDelayed(checkRunnable, 500)

        // Safety: dismiss overlay after 20 seconds no matter what
        handler.postDelayed({ dismissOverlay() }, 20000)
    }

    private fun dismissOverlay() {
        if (overlayDismissed) return
        overlayDismissed = true
        loadingOverlay.animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction { loadingOverlay.visibility = View.GONE }
            .start()
    }

    private fun injectFullscreenCss(view: WebView?) {
        val js = """
            (function() {
                var video = document.querySelector('video');
                if (!video) return;

                var keep = video;
                while (keep.parentElement && keep.parentElement !== document.body) {
                    keep = keep.parentElement;
                }

                function containsVideo(node) {
                    return node === video || (node.querySelector && node.querySelector('video') !== null);
                }

                var bodyKids = Array.prototype.slice.call(document.body.children);
                for (var i = 0; i < bodyKids.length; i++) {
                    if (!containsVideo(bodyKids[i])) {
                        document.body.removeChild(bodyKids[i]);
                    }
                }

                function stripNonVideo(parent) {
                    var kids = Array.prototype.slice.call(parent.children);
                    for (var k = 0; k < kids.length; k++) {
                        if (!containsVideo(kids[k])) {
                            parent.removeChild(kids[k]);
                        } else if (kids[k] !== video) {
                            stripNonVideo(kids[k]);
                        }
                    }
                }
                stripNonVideo(keep);

                document.body.style.cssText = 'margin:0!important;padding:0!important;overflow:hidden!important;background:#000!important;';
                document.documentElement.style.cssText = 'margin:0!important;overflow:hidden!important;background:#000!important;';

                keep.style.cssText = 'position:fixed!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;z-index:99999!important;background:#000!important;margin:0!important;padding:0!important;';

                var node = video;
                while (node && node !== keep) {
                    node.style.cssText = 'width:100%!important;height:100%!important;max-width:none!important;max-height:none!important;margin:0!important;padding:0!important;display:block!important;position:relative!important;top:0!important;left:0!important;';
                    node = node.parentElement;
                }

                video.style.cssText = 'position:fixed!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;object-fit:contain!important;background:#000!important;z-index:999999!important;';
                video.play().catch(function(){});

                var obs = new MutationObserver(function(m) {
                    m.forEach(function(mu) {
                        Array.prototype.slice.call(mu.addedNodes).forEach(function(n) {
                            if (n !== keep && n.nodeType === 1) {
                                try { n.parentNode.removeChild(n); } catch(e) {}
                            }
                        });
                    });
                });
                obs.observe(document.body, {childList:true});

                window.scrollTo(0, 0);
            })();
        """.trimIndent()
        view?.evaluateJavascript(js, null)
        view?.postDelayed({ view.evaluateJavascript(js, null) }, 2000)
        view?.postDelayed({ view.evaluateJavascript(js, null) }, 4000)
    }

    private fun togglePlayPause() {
        webView.evaluateJavascript(
            "(function() { var v = document.querySelector('video'); if (!v) return; if (v.paused) { v.play(); } else { v.pause(); } })();",
            null
        )
    }

    private fun seek(forward: Boolean) {
        webView.evaluateJavascript(
            "(function() { var v = document.querySelector('video'); if (!v) return; v.currentTime = v.currentTime + (${if (forward) SEEK_SECONDS else -SEEK_SECONDS}); })();",
            null
        )
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        if (event?.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    seek(false)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    seek(true)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        webView.destroy()
        super.onDestroy()
    }
}
