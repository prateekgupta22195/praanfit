package com.pg.praanfit.ui.playlist

import android.app.Activity
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.praanfit.data.remote.PraanFitRepository
import com.pg.praanfit.data.remote.model.PlaylistDto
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

enum class MusicSource { SPOTIFY, YOUTUBE_MUSIC }

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val repository: PraanFitRepository,
    private val spotifyManager: SpotifyManager
) : ViewModel() {

    private val _source = MutableStateFlow(MusicSource.YOUTUBE_MUSIC)
    val source: StateFlow<MusicSource> = _source

    // Each source has its own load state, so one can't affect the other.
    private val _youtube = MutableStateFlow<LoadState<List<PlaylistDto>>>(LoadState.Loading)
    val youtube: StateFlow<LoadState<List<PlaylistDto>>> = _youtube

    private val _spotify = MutableStateFlow<LoadState<List<SpotifyPlaylistItem>>>(LoadState.Loading)
    val spotify: StateFlow<LoadState<List<SpotifyPlaylistItem>>> = _spotify

    // null until the stored token has been read.
    val spotifyLoggedIn: StateFlow<Boolean?> = spotifyManager.hasStoredToken
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val spotifyConnectionState = spotifyManager.connectionState
    val spotifyLoginError = spotifyManager.loginError
    val isSpotifyPlaying = spotifyManager.isPlaying
    val currentSpotifyPlaylistId = spotifyManager.currentPlaylistId

    private var youtubeJob: Job? = null
    private var spotifyJob: Job? = null

    init {
        loadYoutubePlaylists()
        viewModelScope.launch {
            spotifyManager.hasStoredToken.distinctUntilChanged().collect { loggedIn ->
                if (loggedIn) {
                    loadSpotifyPlaylists()
                } else {
                    spotifyJob?.cancel()
                    _spotify.value = LoadState.Loading
                }
            }
        }
    }

    fun selectSource(source: MusicSource) {
        _source.value = source
    }

    fun loadYoutubePlaylists() {
        if (youtubeJob?.isActive == true) return
        youtubeJob = viewModelScope.launch {
            _youtube.load("Failed to load playlists") { repository.getAllPlaylists() }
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

    fun playSpotifyPlaylist(playlistId: String) = spotifyManager.playPlaylist(playlistId)

    fun toggleSpotifyPlayback() = spotifyManager.togglePlayback()

    override fun onCleared() {
        super.onCleared()
        spotifyManager.disconnect()
    }
}
