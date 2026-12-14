package com.pg.praanfit.ui.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pg.praanfit.data.spotify.NowPlaying
import com.pg.praanfit.data.spotify.PlaylistSong
import com.pg.praanfit.data.spotify.SpotifyConnectionState
import com.pg.praanfit.data.spotify.SpotifyPlaylistItem
import com.pg.praanfit.ui.common.LoadState
import com.pg.praanfit.ui.common.LoadStateContent

@Composable
fun SpotifyContent(viewModel: PlaylistViewModel, connectionState: SpotifyConnectionState) {
    val context = LocalContext.current

    // Connects right after login and on later visits. The button below is for retrying.
    LaunchedEffect(Unit) { viewModel.connectSpotify() }

    when (connectionState) {
        SpotifyConnectionState.APP_NOT_INSTALLED -> CenteredAction(
            message = "Spotify is not installed",
            buttonText = "Get Spotify",
            buttonColor = SpotifyGreen,
            onClick = { context.startActivity(viewModel.spotifyInstallIntent()) }
        )
        SpotifyConnectionState.NOT_LOGGED_IN -> CenteredAction(
            message = "Please log in to Spotify app first",
            buttonText = "Open Spotify",
            buttonColor = SpotifyGreen,
            onClick = {
                context.packageManager.getLaunchIntentForPackage("com.spotify.music")
                    ?.let { context.startActivity(it) }
            }
        )
        SpotifyConnectionState.DISCONNECTED, SpotifyConnectionState.ERROR -> CenteredAction(
            message = if (connectionState == SpotifyConnectionState.ERROR) {
                "Connection failed. Try again?"
            } else {
                "Connect to play workout music"
            },
            buttonText = "Connect to Spotify",
            buttonColor = SpotifyGreen,
            onClick = viewModel::connectSpotify
        )
        SpotifyConnectionState.CONNECTING -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = SpotifyGreen)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Connecting to Spotify...", style = MaterialTheme.typography.bodyLarge)
            }
        }
        SpotifyConnectionState.CONNECTED -> Player(viewModel)
    }
}

/** The playlists, or one playlist's songs, with what's playing pinned underneath. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Player(viewModel: PlaylistViewModel) {
    val playlists by viewModel.spotify.collectAsState()
    val open by viewModel.openPlaylist.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val nowPlaying by viewModel.nowPlaying.collectAsState()
    val isPlaying by viewModel.isSpotifyPlaying.collectAsState()
    val currentId by viewModel.currentSpotifyPlaylistId.collectAsState()
    val error by viewModel.playbackError.collectAsState()
    // Kept here so the list is where it was after coming back from a playlist.
    val listState = rememberLazyListState()
    // Bumped to scroll an already open song list back to the current song.
    var jumpToSong by remember { mutableIntStateOf(0) }

    fun playOrToggle(id: String) {
        if (id == currentId) viewModel.toggleSpotifyPlayback() else viewModel.playSpotifyPlaylist(id)
    }

    // Outside the transition, so the page that is animating away can't take the back press.
    BackHandler(enabled = open != null, onBack = viewModel::closePlaylist)

    // The playing song has one card. It sits in the bar, or in place of its row when that row
    // is on screen, and moves between the two.
    var songRowOnScreen by remember { mutableStateOf(false) }
    val docked = open != null && open?.id == currentId && songRowOnScreen

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        val layout = this
        val card: @Composable (AnimatedVisibilityScope, (() -> Unit)?) -> Unit = { visibility, onClick ->
            nowPlaying?.let {
                NowPlayingCard(
                    it, isPlaying,
                    onClick = onClick,
                    onPrevious = viewModel::skipPrevious,
                    onToggle = viewModel::toggleSpotifyPlayback,
                    onNext = viewModel::skipNext,
                    modifier = Shared(layout, visibility).bounds(Modifier, "now-playing")
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                modifier = Modifier.weight(1f),
                targetState = open,
                contentKey = { it?.id },
                label = "playlist"
            ) { playlist ->
                val transition = Shared(layout, this@AnimatedContent)
                if (playlist == null) {
                    LoadStateContent(playlists, viewModel::loadSpotifyPlaylists) { items ->
                        PlaylistList(
                            items, listState, currentId, isPlaying, transition,
                            onOpen = viewModel::openPlaylist,
                            onPlay = ::playOrToggle
                        )
                    }
                } else {
                    Column(modifier = transition.bounds(Modifier.fillMaxSize(), "card-${playlist.id}")) {
                        PlaylistHeader(
                            playlist,
                            playing = playlist.id == currentId && isPlaying,
                            transition = transition,
                            onBack = viewModel::closePlaylist,
                            onPlay = { playOrToggle(playlist.id) }
                        )
                        LoadStateContent(songs, viewModel::loadSongs) { list ->
                            SongList(
                                list,
                                current = nowPlaying.takeIf { playlist.id == currentId },
                                jumpToSong = jumpToSong,
                                docked = docked && playlist.id == open?.id,
                                onRowOnScreen = { songRowOnScreen = it },
                                card = { visibility -> card(visibility, null) },
                                onPlay = { viewModel.playSpotifyPlaylist(playlist.id, it.position) }
                            )
                        }
                    }
                }
            }
            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            AnimatedVisibility(visible = nowPlaying != null && !docked) {
                // Null when what's playing isn't one of the playlists listed here.
                val target = (playlists as? LoadState.Content)?.data?.find { p -> p.id == currentId }
                Box(modifier = Modifier.padding(top = 8.dp)) {
                    card(
                        this@AnimatedVisibility,
                        target?.let {
                            {
                                if (open?.id == it.id) jumpToSong++ else viewModel.openPlaylist(it)
                            }
                        }
                    )
                }
            }
        }
    }
}

/** Ties elements on the list to the same elements on the detail page, so they move between them. */
@OptIn(ExperimentalSharedTransitionApi::class)
private class Shared(
    private val layout: SharedTransitionScope,
    private val visibility: AnimatedVisibilityScope
) {
    /** For content that looks the same on both pages, like the cover. */
    @Composable
    fun element(modifier: Modifier, key: String): Modifier = with(layout) {
        modifier.sharedElement(rememberSharedContentState(key), visibility)
    }

    /** For containers and text whose look changes while they move. */
    @Composable
    fun bounds(modifier: Modifier, key: String): Modifier = with(layout) {
        modifier.sharedBounds(rememberSharedContentState(key), visibility)
    }
}

@Composable
private fun PlaylistList(
    playlists: List<SpotifyPlaylistItem>,
    state: LazyListState,
    currentId: String?,
    isPlaying: Boolean,
    transition: Shared,
    onOpen: (SpotifyPlaylistItem) -> Unit,
    onPlay: (String) -> Unit
) {
    if (playlists.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No workout playlists found", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    LazyColumn(state = state, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(playlists, key = { it.id }) { playlist ->
            val current = playlist.id == currentId
            Card(
                onClick = { onOpen(playlist) },
                modifier = transition.bounds(Modifier.fillMaxWidth(), "card-${playlist.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = if (current) {
                        SpotifyGreen.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cover(
                        playlist.bestImageUrl(), 64,
                        transition.element(Modifier, "cover-${playlist.id}")
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (current) {
                            Text(
                                text = if (isPlaying) "Now playing" else "Paused",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SpotifyGreen
                            )
                        }
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = transition.bounds(Modifier, "title-${playlist.id}")
                        )
                        Text(
                            text = listOfNotNull(
                                playlist.owner?.displayName,
                                playlist.tracks?.total?.let { "$it songs" }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onPlay(playlist.id) }) {
                        Icon(
                            if (current && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (current && isPlaying) "Pause" else "Play",
                            tint = SpotifyGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistHeader(
    playlist: SpotifyPlaylistItem,
    playing: Boolean,
    transition: Shared,
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Cover(
            playlist.bestImageUrl(), 56,
            transition.element(Modifier, "cover-${playlist.id}")
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = transition.bounds(Modifier.weight(1f), "title-${playlist.id}")
        )
        Button(
            onClick = onPlay,
            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen)
        ) {
            Text(if (playing) "Pause" else "Play", color = Color.White)
        }
    }
}

@Composable
private fun SongList(
    songs: List<PlaylistSong>,
    current: NowPlaying?,
    jumpToSong: Int,
    docked: Boolean,
    onRowOnScreen: (Boolean) -> Unit,
    card: @Composable (AnimatedVisibilityScope) -> Unit,
    onPlay: (PlaylistSong) -> Unit
) {
    if (songs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "Spotify doesn't share this playlist's song list with the app. You can still play it.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }
    // Opens at the current song. It doesn't follow later songs, which would fight scrolling.
    val currentIndex = songs.indexOfFirst { it.title == current?.title }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex.coerceAtLeast(0))
    LaunchedEffect(jumpToSong) {
        if (jumpToSong > 0 && currentIndex >= 0) state.animateScrollToItem(currentIndex)
    }
    val onScreen by remember(currentIndex) {
        derivedStateOf { state.layoutInfo.visibleItemsInfo.any { it.index == currentIndex } }
    }
    LaunchedEffect(onScreen) { onRowOnScreen(onScreen) }
    DisposableEffect(Unit) { onDispose { onRowOnScreen(false) } }

    LazyColumn(state = state) {
        itemsIndexed(songs, key = { _, song -> song.position }) { index, song ->
            // The player reports the song, not its place, so match on the title.
            val playing = index == currentIndex
            AnimatedContent(targetState = playing && docked, label = "song") { showCard ->
            if (showCard) {
                card(this)
            } else Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlay(song) }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (playing) FontWeight.Bold else FontWeight.Normal,
                        color = if (playing) SpotifyGreen else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "%d:%02d".format(song.durationMs / 60_000, song.durationMs / 1000 % 60),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            }
        }
    }
}

@Composable
private fun NowPlayingCard(
    song: NowPlaying,
    isPlaying: Boolean,
    onClick: (() -> Unit)?,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = onClick != null) { onClick?.invoke() }
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val artwork = song.artwork
            if (artwork != null) {
                Image(
                    bitmap = artwork.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                )
            } else {
                Cover("", 48)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
            }
            IconButton(onClick = onToggle) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play"
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next")
            }
        }
    }
}

@Composable
private fun Cover(url: String, sizeDp: Int, modifier: Modifier = Modifier) {
    if (url.isNotEmpty()) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = modifier.size(sizeDp.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Icon(
            Icons.Default.MusicNote,
            contentDescription = null,
            modifier = modifier.size(sizeDp.dp),
            tint = SpotifyGreen
        )
    }
}
