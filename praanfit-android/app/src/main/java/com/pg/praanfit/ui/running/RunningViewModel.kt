package com.pg.praanfit.ui.running

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.pg.praanfit.data.local.dao.LocationDao
import com.pg.praanfit.data.local.dao.RaceDao
import com.pg.praanfit.data.local.entity.RaceEntity
import com.pg.praanfit.service.LocationForegroundService
import com.pg.praanfit.service.RunState
import com.pg.praanfit.service.RunTracker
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
    private val locationDao: LocationDao,
    tracker: RunTracker
) : ViewModel() {

    val uiState: StateFlow<RunState> = tracker.state

    // null until the first read, so the screen can tell "loading" from "no runs".
    val raceHistory: StateFlow<List<RaceEntity>?> = raceDao.getAllRaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    suspend fun route(raceId: Long): List<LatLng> =
        locationDao.getLocationsForRace(raceId).map { LatLng(it.latitude, it.longitude) }

    fun startRun() = LocationForegroundService.start(context)

    fun stopRun() = LocationForegroundService.stop(context)
}
