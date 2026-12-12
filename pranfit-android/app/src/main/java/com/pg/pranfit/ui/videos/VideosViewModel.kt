package com.pg.pranfit.ui.videos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.remote.PranfitRepository
import com.pg.pranfit.data.remote.model.VideoDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VideosUiState(
    val videos: List<VideoDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class VideosViewModel @Inject constructor(
    private val repository: PranfitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideosUiState(isLoading = true))
    val uiState: StateFlow<VideosUiState> = _uiState

    init {
        loadVideos()
    }

    fun loadVideos() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val videos = repository.getAllVideos()
                _uiState.value = VideosUiState(videos = videos)
            } catch (e: Exception) {
                _uiState.value = VideosUiState(error = e.message ?: "Failed to load videos")
            }
        }
    }
}
