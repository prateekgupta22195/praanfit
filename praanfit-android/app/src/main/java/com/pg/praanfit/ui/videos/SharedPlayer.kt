package com.pg.praanfit.ui.videos

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * The one YouTube player shared by the list and the full screen view. Moving the same
 * WebView between them keeps position, sound and play state without reloading.
 */
enum class PlayerStatus {
    /** No video is loaded. */
    NONE,
    /** The page and YouTube's player script are still loading. */
    LOADING,
    /** The player answers commands. */
    READY,
    /** The player couldn't load, usually no network. Trying again can help. */
    FAILED
}

private const val LOAD_TIMEOUT_MS = 15_000L

class SharedPlayer {
    var videoId: String? by mutableStateOf(null)
        private set
    var expanded by mutableStateOf(false)
        private set
    var fullscreenView: View? by mutableStateOf(null)
        private set
    var status by mutableStateOf(PlayerStatus.NONE)
        private set
    // Videos YouTube refuses to play here. Unlike FAILED, trying again won't help.
    val unplayable = mutableStateListOf<String>()

    // What the user last asked for, so a command sent before the player is ready isn't lost.
    private var wantPlaying = true
    private val handler = Handler(Looper.getMainLooper())
    private val loadTimeout = Runnable {
        if (status == PlayerStatus.LOADING) status = PlayerStatus.FAILED
    }

    private var webView: WebView? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private val chromeClient = object : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            fullscreenView = view
            fullscreenCallback = callback
        }

        override fun onHideCustomView() = exitFullscreen()
    }

    fun exitFullscreen() {
        if (fullscreenView == null) return
        fullscreenView = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
    }

    /** Autoplay in the list: muted for a new video, unchanged state for the current one. */
    fun playInline(context: Context, id: String) {
        wantPlaying = true
        if (id == videoId && status != PlayerStatus.FAILED) run("playVideo") else load(context, id, muted = true)
    }

    /** Opens full screen. A video already loaded carries on exactly as it was. */
    fun expand(context: Context, id: String) {
        if (id != videoId || status == PlayerStatus.FAILED) load(context, id, muted = false)
        expanded = true
    }

    /** Loads the current video again after a failure. */
    fun retry(context: Context) {
        val id = videoId ?: return
        load(context, id, muted = false)
    }

    fun collapse() {
        exitFullscreen()
        expanded = false
    }

    fun pause() {
        wantPlaying = false
        run("pauseVideo")
    }

    fun onHostPause() {
        webView?.onPause()
    }

    fun onHostResume() {
        webView?.onResume()
    }

    fun release() {
        collapse()
        webView?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        webView = null
        videoId = null
        handler.removeCallbacks(loadTimeout)
        status = PlayerStatus.NONE
    }

    fun attachTo(container: FrameLayout) {
        val view = webView ?: return
        if (view.parent === container) return
        (view.parent as? ViewGroup)?.removeView(view)
        container.addView(view)
    }

    private fun load(context: Context, id: String, muted: Boolean) {
        release()
        wantPlaying = true
        val view = youTubeWebView(
            context, id, muted,
            onReady = { if (id == videoId) onReady() },
            onError = { code -> onError(id, code) }
        )?.also { it.webChromeClient = chromeClient }
        webView = view
        videoId = id
        if (view == null) {
            status = PlayerStatus.FAILED
        } else {
            status = PlayerStatus.LOADING
            handler.postDelayed(loadTimeout, LOAD_TIMEOUT_MS)
        }
    }

    private fun onReady() {
        handler.removeCallbacks(loadTimeout)
        status = PlayerStatus.READY
        // The page starts playing as soon as it is ready; undo that if the user has moved on.
        if (!wantPlaying) run("pauseVideo")
    }

    private fun onError(id: String, code: Int) {
        if (id != videoId) return
        handler.removeCallbacks(loadTimeout)
        if (code == NETWORK_ERROR) {
            status = PlayerStatus.FAILED
        } else if (id !in unplayable) {
            unplayable.add(id)
        }
    }

    private fun run(command: String) {
        if (status != PlayerStatus.READY) return
        webView?.evaluateJavascript("window.player && player.$command && player.$command()", null)
    }
}

/** The place where the shared player is currently shown. */
@Composable
fun PlayerSlot(player: SharedPlayer, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { FrameLayout(it) },
        update = { container ->
            player.videoId // recompose when the video changes
            player.attachTo(container)
        }
    )
}
