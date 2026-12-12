package com.pg.pranfit.ui.running

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.local.dao.LocationDao
import com.pg.pranfit.data.local.dao.RaceDao
import com.pg.pranfit.data.local.entity.LocationEntity
import com.pg.pranfit.data.local.entity.RaceEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RunningUiState(
    val isRunning: Boolean = false,
    val startTime: Long = 0L,
    val steps: Int = 0,
    val distanceMeters: Int = 0,
    val currentLat: Double = 0.0,
    val currentLng: Double = 0.0,
    val routePoints: List<Pair<Double, Double>> = emptyList()
)

@HiltViewModel
class RunningViewModel @Inject constructor(
    private val raceDao: RaceDao,
    private val locationDao: LocationDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(RunningUiState())
    val uiState: StateFlow<RunningUiState> = _uiState

    val raceHistory = raceDao.getAllRaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun startRun() {
        viewModelScope.launch {
            val race = RaceEntity(startTime = System.currentTimeMillis())
            val id = raceDao.insert(race)
            _uiState.value = RunningUiState(
                isRunning = true,
                startTime = race.startTime
            )
        }
    }

    fun stopRun() {
        viewModelScope.launch {
            val state = _uiState.value
            raceDao.getActiveRace()?.let { race ->
                raceDao.update(
                    race.copy(
                        endTime = System.currentTimeMillis(),
                        totalSteps = state.steps,
                        distanceMeters = state.distanceMeters
                    )
                )
            }
            _uiState.value = RunningUiState()
        }
    }

    fun updateLocation(lat: Double, lng: Double) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.isRunning) {
                raceDao.getActiveRace()?.let { race ->
                    locationDao.insert(
                        LocationEntity(
                            latitude = lat,
                            longitude = lng,
                            timestamp = System.currentTimeMillis(),
                            raceId = race.id
                        )
                    )
                    val locations = locationDao.getLocationsForRace(race.id)
                    _uiState.value = state.copy(
                        currentLat = lat,
                        currentLng = lng,
                        routePoints = locations.map { it.latitude to it.longitude }
                    )
                }
            } else {
                _uiState.value = state.copy(currentLat = lat, currentLng = lng)
            }
        }
    }

    fun updateSteps(totalSteps: Int) {
        val state = _uiState.value
        _uiState.value = state.copy(
            steps = totalSteps,
            distanceMeters = (totalSteps * 0.75).toInt()
        )
    }
}
