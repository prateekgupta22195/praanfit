package com.pg.pranfit.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.remote.PranfitRepository
import com.pg.pranfit.data.remote.model.PlaylistDto
import com.pg.pranfit.data.spotify.SpotifyConnectionState
import com.pg.pranfit.data.spotify.SpotifyManager
import com.pg.pranfit.data.spotify.SpotifyPlaylistItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MusicSource { SPOTIFY, YOUTUBE_MUSIC }

data class PlaylistUiState(
    val selectedSource: MusicSource = MusicSource.YOUTUBE_MUSIC,
    val youtubePlaylists: List<PlaylistDto> = emptyList(),
    val spotifyPlaylists: List<SpotifyPlaylistItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val repository: PranfitRepository,
    val spotifyManager: SpotifyManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlaylistUiState(isLoading = true))
    val uiState: StateFlow<PlaylistUiState> = _uiState

    val spotifyConnectionState = spotifyManager.connectionState
    val isSpotifyPlaying = spotifyManager.isPlaying
    val currentSpotifyPlaylistId = spotifyManager.currentPlaylistId

    val hasSpotifyToken = spotifyManager.hasStoredToken
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        loadYoutubePlaylists()
    }

    fun selectSource(source: MusicSource) {
        _uiState.value = _uiState.value.copy(selectedSource = source)
        when (source) {
            MusicSource.YOUTUBE_MUSIC -> loadYoutubePlaylists()
            MusicSource.SPOTIFY -> loadSpotifyPlaylists()
        }
    }

    fun loadYoutubePlaylists() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val playlists = repository.getAllPlaylists()
                _uiState.value = _uiState.value.copy(
                    youtubePlaylists = playlists,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load playlists"
                )
            }
        }
    }

    fun loadSpotifyPlaylists() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val playlists = spotifyManager.searchWorkoutPlaylists()
                _uiState.value = _uiState.value.copy(
                    spotifyPlaylists = playlists,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load Spotify playlists"
                )
            }
        }
    }

    fun connectSpotify() {
        spotifyManager.connectToSpotify()
    }

    fun playSpotifyPlaylist(playlistId: String) {
        spotifyManager.playPlaylist(playlistId)
    }

    fun toggleSpotifyPlayback() {
        spotifyManager.togglePlayback()
    }

    fun handleSpotifyAuthCode(code: String) {
        viewModelScope.launch {
            if (spotifyManager.handleAuthCallback(code)) {
                loadSpotifyPlaylists()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        spotifyManager.disconnect()
    }
}
