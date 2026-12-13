package com.pg.pranfit.ui.videos

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.pg.pranfit.BuildConfig

/**
 * A WebView running YouTube's IFrame Player for one video.
 * Returns null for an id that isn't safe to write into the page's script.
 */
@SuppressLint("SetJavaScriptEnabled")
fun youTubeWebView(
    context: Context,
    videoId: String,
    muted: Boolean,
    onError: () -> Unit
): WebView? {
    if (!videoId.matches(Regex("[A-Za-z0-9_-]+"))) return null

    return WebView(context).apply {
        // Without this the page is laid out with no height inside Compose.
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundColor(Color.BLACK)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                openExternally(context, request.url)
                return true
            }
        }
        addJavascriptInterface(object {
            // Called off the main thread, e.g. when the owner has disabled embedding.
            @JavascriptInterface
            fun onError(code: Int) {
                Handler(Looper.getMainLooper()).post { onError() }
            }
        }, "PranFit")
        // YouTube identifies embedding apps by a Referer built from the application id.
        loadDataWithBaseURL(
            "https://${BuildConfig.APPLICATION_ID}",
            playerPage(videoId, muted),
            "text/html",
            "utf-8",
            null
        )
    }
}

fun openExternally(context: Context, uri: Uri) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
    }
}

private fun playerPage(videoId: String, muted: Boolean) = """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <style>html, body, #player { margin: 0; width: 100%; height: 100%; background: #000; }</style>
    </head>
    <body>
      <div id="player"></div>
      <script src="https://www.youtube.com/iframe_api"></script>
      <script>
        function onYouTubeIframeAPIReady() {
          new YT.Player('player', {
            videoId: '$videoId',
            playerVars: {
              autoplay: 1,
              playsinline: 1,
              fs: ${if (muted) 0 else 1},
              origin: 'https://${BuildConfig.APPLICATION_ID}'
            },
            events: {
              onReady: function (event) {
                if ($muted) event.target.mute();
                event.target.playVideo();
              },
              onError: function (event) { PranFit.onError(event.data); }
            }
          });
        }
      </script>
    </body>
    </html>
""".trimIndent()
