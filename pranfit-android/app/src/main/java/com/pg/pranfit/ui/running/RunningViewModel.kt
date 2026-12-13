package com.pg.pranfit.ui.running

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.local.dao.RaceDao
import com.pg.pranfit.service.LocationForegroundService
import com.pg.pranfit.service.RunState
import com.pg.pranfit.service.RunTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class RunningViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    raceDao: RaceDao,
    tracker: RunTracker
) : ViewModel() {

    val uiState: StateFlow<RunState> = tracker.state

    val raceHistory = raceDao.getAllRaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun startRun() = LocationForegroundService.start(context)

    fun stopRun() = LocationForegroundService.stop(context)
}
