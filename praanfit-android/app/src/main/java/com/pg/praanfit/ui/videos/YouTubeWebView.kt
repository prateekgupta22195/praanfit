package com.pg.praanfit.ui.videos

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
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.pg.praanfit.BuildConfig

/**
 * A WebView running YouTube's IFrame Player for one video.
 * Returns null for an id that isn't safe to write into the page's script.
 */
@SuppressLint("SetJavaScriptEnabled")
fun youTubeWebView(
    context: Context,
    videoId: String,
    muted: Boolean,
    onReady: () -> Unit,
    onError: (Int) -> Unit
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
            // The page itself couldn't be loaded (the player's script failing is reported by the page).
            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) onError(NETWORK_ERROR)
            }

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
                Handler(Looper.getMainLooper()).post { onError(code) }
            }

            @JavascriptInterface
            fun onReady() {
                Handler(Looper.getMainLooper()).post { onReady() }
            }
        }, "PraanFit")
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

/** Not a YouTube error code: the player's page or script could not be loaded. */
const val NETWORK_ERROR = -1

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
      <script src="https://www.youtube.com/iframe_api" onerror="PraanFit.onError($NETWORK_ERROR)"></script>
      <script>
        function onYouTubeIframeAPIReady() {
          window.player = new YT.Player('player', {
            videoId: '$videoId',
            playerVars: {
              autoplay: 1,
              playsinline: 1,
              origin: 'https://${BuildConfig.APPLICATION_ID}'
            },
            events: {
              onReady: function (event) {
                if ($muted) event.target.mute();
                event.target.playVideo();
                PraanFit.onReady();
              },
              onError: function (event) { PraanFit.onError(event.data); }
            }
          });
        }
      </script>
    </body>
    </html>
""".trimIndent()
