package com.pg.pranfit.ui.videos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VideoItem(
    val id: String,
    val title: String,
    val thumbnailUrl: String,
    val channelTitle: String
)

data class VideosUiState(
    val videos: List<VideoItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class VideosViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(VideosUiState())
    val uiState: StateFlow<VideosUiState> = _uiState

    init {
        loadVideos()
    }

    private fun loadVideos() {
        _uiState.value = VideosUiState(
            videos = sampleWorkoutVideos(),
            isLoading = false
        )
    }

    private fun sampleWorkoutVideos(): List<VideoItem> = listOf(
        VideoItem("1", "Full Body Workout - 30 Min", "", "PranFit"),
        VideoItem("2", "Morning Yoga Routine", "", "PranFit"),
        VideoItem("3", "HIIT Cardio Blast", "", "PranFit"),
        VideoItem("4", "Stretching for Beginners", "", "PranFit"),
        VideoItem("5", "Core Strengthening", "", "PranFit"),
        VideoItem("6", "5 Minute Warm Up", "", "PranFit")
    )
}
