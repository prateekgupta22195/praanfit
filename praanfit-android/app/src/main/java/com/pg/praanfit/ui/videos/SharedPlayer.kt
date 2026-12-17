package com.pg.praanfit.ui.videos

import android.content.Context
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
class SharedPlayer {
    var videoId: String? by mutableStateOf(null)
        private set
    var expanded by mutableStateOf(false)
        private set
    var fullscreenView: View? by mutableStateOf(null)
        private set
    val unplayable = mutableStateListOf<String>()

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
        if (id == videoId) run("playVideo") else load(context, id, muted = true)
    }

    /** Opens full screen. A video already loaded carries on exactly as it was. */
    fun expand(context: Context, id: String) {
        if (id != videoId) load(context, id, muted = false)
        expanded = true
    }

    fun collapse() {
        exitFullscreen()
        expanded = false
    }

    fun pause() = run("pauseVideo")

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
    }

    fun attachTo(container: FrameLayout) {
        val view = webView ?: return
        if (view.parent === container) return
        (view.parent as? ViewGroup)?.removeView(view)
        container.addView(view)
    }

    private fun load(context: Context, id: String, muted: Boolean) {
        release()
        webView = youTubeWebView(context, id, muted) { if (id !in unplayable) unplayable.add(id) }
            ?.also { it.webChromeClient = chromeClient }
        videoId = id
    }

    private fun run(command: String) {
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
