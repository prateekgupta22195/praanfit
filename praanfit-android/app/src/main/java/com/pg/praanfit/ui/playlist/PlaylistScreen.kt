package com.pg.praanfit.ui.playlist

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.pg.praanfit.data.spotify.SpotifyConnectionState
import com.pg.praanfit.data.spotify.SpotifyPlaylistItem
import com.pg.praanfit.ui.common.LoadState
import com.pg.praanfit.ui.common.LoadStateContent
import com.pg.praanfit.ui.common.isBusy

private val SpotifyGreen = Color(0xFF1DB954)

@Composable
fun PlaylistScreen(viewModel: PlaylistViewModel = hiltViewModel()) {
    val spotify by viewModel.spotify.collectAsState()
    val loggedIn by viewModel.spotifyLoggedIn.collectAsState()
    val loginError by viewModel.spotifyLoginError.collectAsState()
    val spotifyState by viewModel.spotifyConnectionState.collectAsState()
    val isPlaying by viewModel.isSpotifyPlaying.collectAsState()
    val currentPlaylistId by viewModel.currentSpotifyPlaylistId.collectAsState()
    val context = LocalContext.current
    val loginLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { viewModel.onSpotifyLoginResult(it.resultCode, it.data) }
    val canRefresh = loggedIn == true && !spotify.isBusy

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
            Column {
                Text(
                    text = "Workout Music",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Music to power your workout",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canRefresh) {
                IconButton(onClick = viewModel::loadSpotifyPlaylists) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (loggedIn) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SpotifyGreen)
            }
            false -> CenteredAction(
                message = loginError ?: "Log in to see workout playlists",
                buttonText = "Log in with Spotify",
                buttonColor = SpotifyGreen,
                onClick = {
                    (context as? Activity)?.let { activity ->
                        viewModel.loginToSpotify(activity, loginLauncher::launch)
                    }
                }
            )
            true -> SpotifyContent(
                playlists = spotify,
                onRetry = viewModel::loadSpotifyPlaylists,
                connectionState = spotifyState,
                isPlaying = isPlaying,
                currentPlaylistId = currentPlaylistId,
                onConnect = viewModel::connectSpotify,
                onPlay = viewModel::playSpotifyPlaylist,
                onToggle = viewModel::toggleSpotifyPlayback,
                onGetSpotify = viewModel::spotifyInstallIntent
            )
        }
    }
}

@Composable
private fun SpotifyContent(
    playlists: LoadState<List<SpotifyPlaylistItem>>,
    onRetry: () -> Unit,
    connectionState: SpotifyConnectionState,
    isPlaying: Boolean,
    currentPlaylistId: String?,
    onConnect: () -> Unit,
    onPlay: (String) -> Unit,
    onToggle: () -> Unit,
    onGetSpotify: () -> Intent
) {
    val context = LocalContext.current

    // Connects right after login and on later visits. The button below is for retrying.
    LaunchedEffect(Unit) { onConnect() }

    when (connectionState) {
        SpotifyConnectionState.APP_NOT_INSTALLED -> {
            CenteredAction(
                message = "Spotify is not installed",
                buttonText = "Get Spotify",
                buttonColor = SpotifyGreen,
                onClick = { context.startActivity(onGetSpotify()) }
            )
        }
        SpotifyConnectionState.NOT_LOGGED_IN -> {
            CenteredAction(
                message = "Please log in to Spotify app first",
                buttonText = "Open Spotify",
                buttonColor = SpotifyGreen,
                onClick = {
                    val launchIntent = context.packageManager
                        .getLaunchIntentForPackage("com.spotify.music")
                    launchIntent?.let { context.startActivity(it) }
                }
            )
        }
        SpotifyConnectionState.DISCONNECTED, SpotifyConnectionState.ERROR -> {
            CenteredAction(
                message = if (connectionState == SpotifyConnectionState.ERROR)
                    "Connection failed. Try again?" else "Connect to play workout music",
                buttonText = "Connect to Spotify",
                buttonColor = SpotifyGreen,
                onClick = onConnect
            )
        }
        SpotifyConnectionState.CONNECTING -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SpotifyGreen)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Connecting to Spotify...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        SpotifyConnectionState.CONNECTED -> {
            LoadStateContent(playlists, onRetry) { items ->
                if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No workout playlists found", style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items, key = { it.id }) { playlist ->
                            SpotifyPlaylistCard(
                                playlist = playlist,
                                isCurrentlyPlaying = currentPlaylistId == playlist.id,
                                isPlaying = isPlaying,
                                onPlay = { onPlay(playlist.id) },
                                onToggle = onToggle
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyPlaylistCard(
    playlist: SpotifyPlaylistItem,
    isCurrentlyPlaying: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentlyPlaying)
                SpotifyGreen.copy(alpha = 0.1f)
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageUrl = playlist.bestImageUrl()
            if (imageUrl.isNotEmpty()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = playlist.name,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = SpotifyGreen
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrentlyPlaying) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                playlist.owner?.displayName?.let { owner ->
                    Text(
                        text = owner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                playlist.tracks?.total?.let { count ->
                    Text(
                        text = "$count tracks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                IconButton(onClick = {
                    if (isCurrentlyPlaying) onToggle() else onPlay()
                }) {
                    Icon(
                        if (isCurrentlyPlaying && isPlaying) Icons.Default.Pause
                        else Icons.Default.PlayArrow,
                        contentDescription = if (isCurrentlyPlaying && isPlaying) "Pause" else "Play",
                        tint = SpotifyGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredAction(
    message: String,
    buttonText: String,
    buttonColor: Color,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
            ) {
                Text(buttonText, color = Color.White)
            }
        }
    }
}
