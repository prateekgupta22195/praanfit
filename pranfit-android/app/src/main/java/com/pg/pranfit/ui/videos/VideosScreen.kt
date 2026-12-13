package com.pg.pranfit.ui.videos

import android.view.View
import android.webkit.WebView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import coil.compose.AsyncImage
import com.pg.pranfit.data.remote.model.VideoDto
import com.pg.pranfit.ui.common.LoadStateContent
import com.pg.pranfit.ui.common.isBusy
import kotlin.math.abs
import kotlinx.coroutines.flow.filterNotNull

@Composable
fun VideosScreen(viewModel: VideosViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Workout Videos",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (!uiState.isBusy) {
                IconButton(onClick = { viewModel.loadVideos() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LoadStateContent(uiState, onRetry = viewModel::loadVideos) { videos ->
            if (videos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No videos available yet", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                VideoFeed(videos)
            }
        }
    }
}

@Composable
private fun VideoFeed(videos: List<VideoDto>) {
    val listState = rememberLazyListState()
    var playingId by remember { mutableStateOf<String?>(null) }
    val unplayable = remember { mutableStateListOf<String>() }

    // Choose once scrolling settles: the item more than half visible, nearest the centre.
    LaunchedEffect(listState, videos) {
        snapshotFlow {
            if (listState.isScrollInProgress) return@snapshotFlow null
            val layout = listState.layoutInfo
            val centre = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .filter {
                    val visible = minOf(it.offset + it.size, layout.viewportEndOffset) -
                        maxOf(it.offset, layout.viewportStartOffset)
                    visible * 2 > it.size
                }
                .minByOrNull { abs(it.offset + it.size / 2 - centre) }
                ?.key as? String
        }.filterNotNull().collect { playingId = it }
    }
    // Stop as soon as the playing item is mostly off screen.
    val playingVisible by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            layout.visibleItemsInfo.any {
                it.key == playingId &&
                    (minOf(it.offset + it.size, layout.viewportEndOffset) -
                        maxOf(it.offset, layout.viewportStartOffset)) * 2 > it.size
            }
        }
    }

    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(videos, key = { it.id }) { video ->
            VideoCard(
                video = video,
                playing = playingVisible && playingId == video.id && video.id !in unplayable,
                onUnplayable = { unplayable.add(video.id) }
            )
        }
    }
}

@Composable
private fun InlinePlayer(videoId: String, onUnplayable: () -> Unit) {
    var player by remember { mutableStateOf<WebView?>(null) }

    // Nothing may play while the list isn't on screen.
    LifecycleResumeEffect(player) {
        player?.onResume()
        onPauseOrDispose { player?.onPause() }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            youTubeWebView(context, videoId, muted = true, onError = onUnplayable)
                ?.also { player = it }
                ?: View(context)
        },
        onRelease = { (it as? WebView)?.destroy() }
    )
}

@Composable
private fun VideoCard(video: VideoDto, playing: Boolean, onUnplayable: () -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { context.startActivity(VideoPlayerActivity.intent(context, video.id)) }
    ) {
        Column {
            // YouTube requires an embedded player to be at least 200dp each way.
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(max(maxWidth * 9 / 16, 200.dp))) {
                    if (playing) {
                        InlinePlayer(video.id, onUnplayable)
                    } else {
                        val thumbnailUrl = video.bestThumbnailUrl()
                        if (thumbnailUrl.isNotEmpty()) {
                            AsyncImage(
                                model = thumbnailUrl,
                                contentDescription = video.title,
                                modifier = Modifier
                                    .fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Card(
                                modifier = Modifier
                                    .fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PlayCircle,
                                        contentDescription = "Play",
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.OndemandVideo,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = video.title ?: "Untitled",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.channelTitle ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
