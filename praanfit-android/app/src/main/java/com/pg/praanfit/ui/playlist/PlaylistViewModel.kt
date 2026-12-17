package com.pg.praanfit.ui.playlist

import android.app.Activity
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.praanfit.data.spotify.PlaylistSong
import com.pg.praanfit.data.spotify.SpotifyManager
import com.pg.praanfit.data.spotify.SpotifyPlaylistItem
import com.pg.praanfit.ui.common.LoadState
import com.pg.praanfit.ui.common.load
import com.spotify.sdk.android.auth.AuthorizationClient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import retrofit2.HttpException

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val spotifyManager: SpotifyManager
) : ViewModel() {

    private val _spotify = MutableStateFlow<LoadState<List<SpotifyPlaylistItem>>>(LoadState.Loading)
    val spotify: StateFlow<LoadState<List<SpotifyPlaylistItem>>> = _spotify

    // null until the stored token has been read.
    val spotifyLoggedIn: StateFlow<Boolean?> = spotifyManager.hasStoredToken
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val spotifyConnectionState = spotifyManager.connectionState
    val spotifyLoginError = spotifyManager.loginError
    val isSpotifyPlaying = spotifyManager.isPlaying
    val currentSpotifyPlaylistId = spotifyManager.currentPlaylistId

    val nowPlaying = spotifyManager.nowPlaying
    val playbackError = spotifyManager.playbackError

    // The playlist whose songs are on screen, or null while the list is showing.
    private val _openPlaylist = MutableStateFlow<SpotifyPlaylistItem?>(null)
    val openPlaylist: StateFlow<SpotifyPlaylistItem?> = _openPlaylist

    private val _songs = MutableStateFlow<LoadState<List<PlaylistSong>>>(LoadState.Loading)
    val songs: StateFlow<LoadState<List<PlaylistSong>>> = _songs
    private var songsJob: Job? = null

    private var spotifyJob: Job? = null

    init {
        viewModelScope.launch {
            spotifyManager.hasStoredToken.distinctUntilChanged().collect { loggedIn ->
                if (loggedIn) {
                    loadSpotifyPlaylists()
                } else {
                    spotifyJob?.cancel()
                    _spotify.value = LoadState.Loading
                    closePlaylist()
                }
            }
        }
    }

    fun loadSpotifyPlaylists() {
        if (spotifyJob?.isActive == true) return
        spotifyJob = viewModelScope.launch {
            _spotify.load("Failed to load Spotify playlists") { spotifyManager.searchWorkoutPlaylists() }
        }
    }

    fun loginToSpotify(activity: Activity, launch: (Intent) -> Unit) {
        viewModelScope.launch { launch(spotifyManager.createLoginIntent(activity)) }
    }

    fun onSpotifyLoginResult(resultCode: Int, data: Intent?) {
        viewModelScope.launch {
            spotifyManager.handleAuthResponse(AuthorizationClient.getResponse(resultCode, data))
        }
    }

    fun spotifyInstallIntent() = spotifyManager.getSpotifyInstallIntent()

    fun connectSpotify() = spotifyManager.connectToSpotify()

    fun openPlaylist(playlist: SpotifyPlaylistItem) {
        _openPlaylist.value = playlist
        _songs.value = LoadState.Loading
        loadSongs()
    }

    fun closePlaylist() {
        songsJob?.cancel()
        _openPlaylist.value = null
    }

    fun loadSongs() {
        val id = _openPlaylist.value?.id ?: return
        songsJob?.cancel()
        songsJob = viewModelScope.launch {
            _songs.load("Failed to load songs") {
                try {
                    spotifyManager.playlistSongs(id)
                } catch (e: HttpException) {
                    // Spotify only lists the songs of some playlists. Playing still works.
                    if (e.code() == 403 || e.code() == 404) emptyList() else throw e
                }
            }
        }
    }

    fun playSpotifyPlaylist(playlistId: String, position: Int? = null) =
        spotifyManager.playPlaylist(playlistId, position)

    fun toggleSpotifyPlayback() = spotifyManager.togglePlayback()

    fun skipNext() = spotifyManager.skipNext()

    fun skipPrevious() = spotifyManager.skipPrevious()

    override fun onCleared() {
        super.onCleared()
        spotifyManager.disconnect()
    }
}
