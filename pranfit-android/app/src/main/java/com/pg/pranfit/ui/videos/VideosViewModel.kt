package com.pg.pranfit.ui.videos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.remote.PraanFitRepository
import com.pg.pranfit.data.remote.model.VideoDto
import com.pg.pranfit.ui.common.LoadState
import com.pg.pranfit.ui.common.isBusy
import com.pg.pranfit.ui.common.load
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VideosViewModel @Inject constructor(
    private val repository: PraanFitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoadState<List<VideoDto>>>(LoadState.Loading)
    val uiState: StateFlow<LoadState<List<VideoDto>>> = _uiState
    private var loading = false

    init {
        loadVideos()
    }

    fun loadVideos() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            _uiState.load("Failed to load videos") { repository.getAllVideos() }
            loading = false
        }
    }
}
