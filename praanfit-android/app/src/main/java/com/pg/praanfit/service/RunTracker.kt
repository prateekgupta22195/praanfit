package com.pg.praanfit.service

import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class RunPhase { IDLE, STARTING, TRACKING, STOPPING }

data class RunState(
    val phase: RunPhase = RunPhase.IDLE,
    val startTime: Long = 0L,
    val steps: Int = 0,
    val distanceMeters: Int = 0,
    val routePoints: List<Pair<Double, Double>> = emptyList(),
    // False while Android reports no usable location, e.g. location switched off mid-run.
    val locationAvailable: Boolean = true
) {
    val isRunning: Boolean get() = phase != RunPhase.IDLE
}

/** Live state of the current run: written by the service, read by the UI. */
@Singleton
class RunTracker @Inject constructor() {
    val state = MutableStateFlow(RunState())
}
