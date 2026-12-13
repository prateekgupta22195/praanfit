package com.pg.pranfit.service

import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class RunState(
    val isRunning: Boolean = false,
    val startTime: Long = 0L,
    val steps: Int = 0,
    val distanceMeters: Int = 0,
    val routePoints: List<Pair<Double, Double>> = emptyList()
)

/** Live state of the current run: written by the service, read by the UI. */
@Singleton
class RunTracker @Inject constructor() {
    val state = MutableStateFlow(RunState())
}
