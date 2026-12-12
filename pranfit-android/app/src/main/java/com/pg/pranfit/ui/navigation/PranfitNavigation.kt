package com.pg.pranfit.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.ui.graphics.vector.ImageVector

enum class PranfitScreen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Default.Home),
    VIDEOS("videos", "Videos", Icons.Default.OndemandVideo),
    RUNNING("running", "Running", Icons.Default.DirectionsRun),
    PLAYLIST("playlist", "Music", Icons.Default.MusicNote);

    companion object {
        fun fromRoute(route: String?): PranfitScreen =
            entries.find { it.route == route } ?: HOME
    }
}
