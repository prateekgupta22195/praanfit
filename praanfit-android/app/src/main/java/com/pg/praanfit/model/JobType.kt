package com.pg.praanfit.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

@Suppress("DEPRECATION")
enum class JobType(
    val icon: ImageVector,
    val title: String,
    val message: String,
    val jobName: String,
    val defaultIntervalMinutes: Int,
    val defaultEnabled: Boolean = true
) {
    WATER(
        icon = Icons.Default.WaterDrop,
        title = "Stay Hydrated",
        message = "Must be thirsty by now, have some water!",
        jobName = "job_water",
        defaultIntervalMinutes = 120
    ),

    EYE(
        icon = Icons.Default.RemoveRedEye,
        title = "Look Far",
        message = "Relax your eyes by viewing things located far away",
        jobName = "job_eye",
        defaultIntervalMinutes = 30
    ),

    STRETCH(
        icon = Icons.Default.SelfImprovement,
        title = "Stretch Hard",
        message = "Feeling lazy? Why don't you stretch a little!",
        jobName = "job_stretch",
        defaultIntervalMinutes = 720
    ),

    WALK(
        icon = Icons.Default.DirectionsWalk,
        title = "Walk Around",
        message = "Sitting since long? Let's move around!",
        jobName = "job_walk",
        defaultIntervalMinutes = 720
    )
}
