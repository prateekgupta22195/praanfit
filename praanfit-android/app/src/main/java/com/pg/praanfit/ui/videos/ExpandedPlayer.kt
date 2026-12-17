package com.pg.praanfit.ui.videos

import android.app.Activity
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** Full screen view of the shared player, drawn over the whole app. */
@Composable
fun ExpandedPlayer(player: SharedPlayer) {
    if (!player.expanded) return
    val context = LocalContext.current
    val videoId = player.videoId ?: return

    BackHandler {
        if (player.fullscreenView != null) player.exitFullscreen() else player.collapse()
    }

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            PlayerSlot(player, Modifier.fillMaxSize())
            if (player.status == PlayerStatus.FAILED) {
                Button(
                    onClick = { player.retry(context) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                ) {
                    Text("Couldn't load the video. Tap to retry")
                }
            } else if (videoId in player.unplayable) {
                Button(
                    onClick = {
                        openExternally(context, Uri.parse("https://www.youtube.com/watch?v=$videoId"))
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                ) {
                    Text("Can't play here. Open in YouTube")
                }
            }
        }
    }

    player.fullscreenView?.let { FullscreenVideo(it) }
}

// The player's own fullscreen button hands us a view to show without system bars.
@Composable
private fun FullscreenVideo(view: View) {
    val activity = LocalContext.current as? Activity ?: return
    DisposableEffect(view) {
        val root = activity.window.decorView as ViewGroup
        val bars = WindowCompat.getInsetsController(activity.window, root)
        root.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            root.removeView(view)
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
