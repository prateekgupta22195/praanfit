package com.pg.pranfit.ui.playlist

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

data class PlaylistItem(
    val id: String,
    val name: String,
    val trackCount: Int,
    val imageUrl: String = ""
)

data class PlaylistUiState(
    val playlists: List<PlaylistItem> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class PlaylistViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(
        PlaylistUiState(
            playlists = samplePlaylists()
        )
    )
    val uiState: StateFlow<PlaylistUiState> = _uiState

    private fun samplePlaylists(): List<PlaylistItem> = listOf(
        PlaylistItem("1", "High Energy Cardio", 25),
        PlaylistItem("2", "Yoga & Meditation", 18),
        PlaylistItem("3", "Running Beats", 30),
        PlaylistItem("4", "Strength Training", 22),
        PlaylistItem("5", "Cool Down & Stretch", 15),
        PlaylistItem("6", "Morning Motivation", 20)
    )
}
