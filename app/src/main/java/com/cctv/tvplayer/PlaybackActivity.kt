package com.cctv.tvplayer

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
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
        private const val TAG = "PlaybackActivity"
        private const val SEEK_SECONDS = 15
        private const val OVERLAY_AUTO_DISMISS_MS = 15000L
        private const val INJECT_RETRY_DELAY_MS = 500L
        private const val INJECT_MAX_RETRIES = 10
    }

    private lateinit var webView: WebView
    private lateinit var loadingOverlay: View
    private lateinit var audioManager: AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var overlayDismissed = false
    private var isDestroyed = false
    private var cssInjected = false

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

        findViewById<TextView>(R.id.loading_title)?.text = showTitle.replace(Regex("[《》]"), "")
        findViewById<TextView>(R.id.loading_episode)?.text = "第 $episodeNumber 集"

        setupWebView()

        // Safety: dismiss overlay after timeout even if injection fails
        handler.postDelayed({ dismissOverlay() }, OVERLAY_AUTO_DISMISS_MS)

        if (baseUrl.isNotBlank()) {
            webView.loadUrl(baseUrl)
        } else {
            Log.w(TAG, "baseUrl is blank, finishing")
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
                Log.d(TAG, "onPageFinished: $url")
                cssInjected = false
                injectFullscreenCssWithRetry(0)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {}

        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.requestFocus()
    }

    /**
     * Retry wrapper: inject CSS into page. If video element is not found yet,
     * retry after delay. Only runs once successfully (cssInjected guard).
     */
    private fun injectFullscreenCssWithRetry(attempt: Int) {
        if (isDestroyed || cssInjected) return
        if (attempt >= INJECT_MAX_RETRIES) {
            Log.w(TAG, "CSS injection: max retries reached, falling back to timeout")
            return
        }

        webView.evaluateJavascript(FULLSCREEN_JS) { result ->
            if (isDestroyed) return@evaluateJavascript

            val trimmed = result?.trim()?.trim('"') ?: "null"
            when {
                trimmed == "injected" -> {
                    Log.d(TAG, "CSS injection succeeded on attempt $attempt")
                    cssInjected = true
                    dismissOverlay()
                }
                trimmed == "no_video" -> {
                    Log.d(TAG, "Video element not found, retry ${attempt + 1}")
                    handler.postDelayed(
                        { injectFullscreenCssWithRetry(attempt + 1) },
                        INJECT_RETRY_DELAY_MS
                    )
                }
                else -> {
                    Log.w(TAG, "CSS injection unexpected result: $trimmed, retrying")
                    handler.postDelayed(
                        { injectFullscreenCssWithRetry(attempt + 1) },
                        INJECT_RETRY_DELAY_MS
                    )
                }
            }
        }
    }

    private fun dismissOverlay() {
        if (overlayDismissed) return
        overlayDismissed = true
        loadingOverlay.animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                if (!isDestroyed) loadingOverlay.visibility = View.GONE
            }
            .start()
    }

    /**
     * Fullscreen injection JS — pure CSS approach, no DOM removal.
     *
     * Key differences from old version:
     * 1. Hides elements via CSS class, not removeChild — player's DOM stays intact
     * 2. No MutationObserver — doesn't interfere with player's dynamic nodes
     * 3. Returns a status string for retry logic
     * 4. Idempotent: safe to call multiple times (style tag is reused)
     */
    private val FULLSCREEN_JS = """
    (function() {
        var video = document.querySelector('video');
        if (!video) return 'no_video';

        // Find the highest ancestor of video that is a direct child of body
        var keep = video;
        while (keep.parentElement && keep.parentElement !== document.body) {
            keep = keep.parentElement;
        }

        // Inject or reuse a style tag (idempotent)
        var styleId = 'cctv-tvlib-fullscreen';
        var style = document.getElementById(styleId);
        if (!style) {
            style = document.createElement('style');
            style.id = styleId;
        }

        // Build CSS: hide all body children except 'keep', using nth-child selector
        var css = '';
        var bodyKids = document.body.children;
        for (var i = 0; i < bodyKids.length; i++) {
            if (bodyKids[i] === keep) {
                css += 'body > :nth-child(' + (i + 1) + ') { display: block !important; }';
            } else {
                css += 'body > :nth-child(' + (i + 1) + ') { display: none !important; }';
            }
        }

        css += 'body, html { margin:0!important; padding:0!important; overflow:hidden!important; background:#000!important; }';
        css += 'body > ' + keep.tagName.toLowerCase() + ' { '
            + 'position:fixed!important; top:0!important; left:0!important; '
            + 'width:100vw!important; height:100vh!important; z-index:99999!important; '
            + 'background:#000!important; margin:0!important; padding:0!important; }';
        css += 'video { '
            + 'position:fixed!important; top:0!important; left:0!important; '
            + 'width:100vw!important; height:100vh!important; '
            + 'object-fit:contain!important; background:#000!important; z-index:999999!important; '
            + 'max-width:none!important; max-height:none!important; }';

        style.textContent = css;
        if (!style.parentNode) document.head.appendChild(style);

        window.scrollTo(0, 0);
        return 'injected';
    })();
    """.trimIndent()

    override fun onResume() {
        super.onResume()
        webView.onResume()
        // If CSS was already injected, it persists (style tag is in DOM)
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onDestroy() {
        isDestroyed = true
        handler.removeCallbacksAndMessages(null)
        webView.destroy()
        super.onDestroy()
    }

    // ── D-pad controls ──────────────────────────────────────────────

    private fun togglePlayPause() {
        webView.evaluateJavascript(
            "(function() { var v = document.querySelector('video'); if (!v) return 'no_video'; v.paused ? v.play() : v.pause(); return v.paused ? 'paused' : 'playing'; })();",
            null
        )
    }

    private fun seek(forward: Boolean) {
        val delta = if (forward) SEEK_SECONDS else -SEEK_SECONDS
        webView.evaluateJavascript(
            "(function() { var v = document.querySelector('video'); if (!v) return; v.currentTime += $delta; })();",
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
}
