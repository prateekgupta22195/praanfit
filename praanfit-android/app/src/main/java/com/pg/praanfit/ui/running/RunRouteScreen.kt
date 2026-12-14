package com.pg.praanfit.ui.running

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.pg.praanfit.data.local.entity.RaceEntity

/** The track of one finished run. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunRouteScreen(
    race: RaceEntity,
    viewModel: RunningViewModel,
    onBack: () -> Unit
) {
    // null while loading.
    var route by remember(race.id) { mutableStateOf<List<LatLng>?>(null) }
    LaunchedEffect(race.id) { route = viewModel.route(race.id) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${race.distanceMeters} m, ${race.totalSteps} steps") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            val points = route
            when {
                points == null -> CircularProgressIndicator()
                points.isEmpty() -> Text(
                    text = "No location was recorded for this run",
                    style = MaterialTheme.typography.bodyLarge
                )
                else -> RouteMap(points)
            }
        }
    }
}

@Composable
private fun RouteMap(points: List<LatLng>) {
    val camera = rememberCameraPositionState()
    var loaded by remember { mutableStateOf(false) }
    // A fresh map after returning to the app, as on the live screen.
    var mapGeneration by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        mapGeneration++
        loaded = false
    }

    // Fitting the whole track needs the map's size, so wait until it has loaded.
    LaunchedEffect(loaded) {
        if (!loaded) return@LaunchedEffect
        val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
        camera.move(
            // A very short track would otherwise zoom in as far as the map goes.
            if (bounds.northeast == bounds.southwest) {
                CameraUpdateFactory.newLatLngZoom(points.first(), 17f)
            } else {
                CameraUpdateFactory.newLatLngBounds(bounds, 120)
            }
        )
        if (camera.position.zoom > 18f) camera.move(CameraUpdateFactory.zoomTo(18f))
    }

    key(mapGeneration) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = camera,
            uiSettings = MapUiSettings(zoomControlsEnabled = false),
            onMapLoaded = { loaded = true }
        ) {
            Polyline(points = points, color = Color(0xFF4CAF50), width = 12f)
            Marker(
                state = remember(points) { MarkerState(points.first()) },
                title = "Start",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
            )
            if (points.size > 1) {
                Marker(
                    state = remember(points) { MarkerState(points.last()) },
                    title = "Finish"
                )
            }
        }
    }
}
