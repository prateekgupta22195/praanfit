package com.pg.praanfit.ui.running

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.pg.praanfit.service.RunPhase
import com.pg.praanfit.service.RunState
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

@Composable
fun RunningScreen(viewModel: RunningViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var showHistory by rememberSaveable { mutableStateOf(false) }

    if (showHistory) {
        BackHandler { showHistory = false }
        RunningHistoryScreen(
            viewModel = viewModel,
            onBack = { showHistory = false }
        )
    } else {
        val startIfLocationOn = rememberLocationSettingsCheck(onReady = viewModel::startRun)
        val location = rememberLocationAccess(onGranted = startIfLocationOn)
        // Ask on opening the screen too: the map can't show the user while location is off.
        val askForLocation = rememberLocationSettingsCheck(onReady = {})
        var asked by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(location.state) {
            if (location.state == LocationAccess.GRANTED && !asked) {
                asked = true
                askForLocation()
            }
        }
        RunningContent(
            uiState = uiState,
            locationAccess = location.state,
            onStart = location.requestAndStart,
            onStop = viewModel::stopRun,
            onShowHistory = { showHistory = true }
        )
    }
}

@Composable
private fun RunningContent(
    uiState: RunState,
    locationAccess: LocationAccess,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onShowHistory: () -> Unit
) {
    val cameraPositionState = rememberCameraPositionState {
        // The whole world until we know where the user is.
        position = CameraPosition.fromLatLngZoom(LatLng(20.0, 0.0), 1f)
    }

    val context = LocalContext.current
    val hasLocation = locationAccess == LocationAccess.GRANTED
    val latest = uiState.routePoints.lastOrNull()?.let { LatLng(it.first, it.second) }
    var myLocation by remember { mutableStateOf<LatLng?>(null) }
    // Turned off when the user drags the map, so we don't pull it away from them.
    var following by rememberSaveable { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    val target = latest ?: myLocation

    // Keeps trying: the first fix often fails indoors or just after GPS is switched on.
    LaunchedEffect(hasLocation) {
        while (hasLocation && myLocation == null) {
            myLocation = currentLocation(context)
            if (myLocation == null) delay(3000)
        }
    }
    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        ) {
            following = false
        }
    }
    LaunchedEffect(target, following) {
        if (target != null && following) {
            // Zoom in once, then keep whatever zoom the user chose.
            val zoom = if (zoomed) cameraPositionState.position.zoom else 16f
            cameraPositionState.position = CameraPosition.fromLatLngZoom(target, zoom)
            zoomed = true
        }
    }

    // The screen stays on while the map is showing, and locks as usual once you leave it.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // The map can stay blank after returning to the app, so give it a fresh view each time.
    // The camera position lives outside it and carries over.
    var mapGeneration by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { mapGeneration++ }

    Box(modifier = Modifier.fillMaxSize()) {
        key(mapGeneration) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = hasLocation),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)
            ) {
                if (uiState.routePoints.size >= 2) {
                    Polyline(
                        points = uiState.routePoints.map { LatLng(it.first, it.second) },
                        color = androidx.compose.ui.graphics.Color(0xFF4CAF50),
                        width = 8f
                    )
                }
            }
        }

        IconButton(
            onClick = onShowHistory,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            Icon(
                Icons.Default.History,
                contentDescription = "History",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        if (!following && hasLocation) {
            SmallFloatingActionButton(
                onClick = { following = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Follow my location")
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (locationAccess == LocationAccess.DENIED) {
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                        )
                    }
                ) {
                    Text("Precise location is needed to track a run. Tap to allow it.")
                }
            }

            if (uiState.isRunning) {
                StatsCard(uiState)
                Spacer(modifier = Modifier.height(16.dp))
            }

            FloatingActionButton(
                onClick = {
                    when (uiState.phase) {
                        RunPhase.IDLE -> onStart()
                        RunPhase.STARTING, RunPhase.TRACKING -> onStop()
                        RunPhase.STOPPING -> Unit
                    }
                },
                shape = CircleShape,
                modifier = Modifier.size(72.dp),
                containerColor = if (uiState.isRunning)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = if (uiState.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (uiState.isRunning) "Stop" else "Start",
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
private fun StatsCard(uiState: RunState) {
    var elapsed by remember { mutableStateOf("00:00") }

    LaunchedEffect(uiState.isRunning, uiState.startTime) {
        if (uiState.isRunning && uiState.startTime > 0) {
            while (true) {
                val diff = System.currentTimeMillis() - uiState.startTime
                val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
                val seconds = TimeUnit.MILLISECONDS.toSeconds(diff) % 60
                elapsed = "%02d:%02d".format(minutes, seconds)
                delay(1000)
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem("Time", elapsed)
            StatItem("Steps", "${uiState.steps}")
            StatItem("Distance", "${uiState.distanceMeters} m")
        }
        if (!uiState.locationAvailable) {
            Text(
                text = "GPS signal lost. Check that location is on. Your run is still timing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private enum class LocationAccess { NOT_ASKED, GRANTED, DENIED }

private class LocationRequester(
    val state: LocationAccess,
    val requestAndStart: () -> Unit
)

private fun hasFineLocation(context: Context) = ContextCompat.checkSelfPermission(
    context, Manifest.permission.ACCESS_FINE_LOCATION
) == PackageManager.PERMISSION_GRANTED

@Composable
private fun rememberLocationAccess(onGranted: () -> Unit): LocationRequester {
    val context = LocalContext.current
    fun current(otherwise: LocationAccess) =
        if (hasFineLocation(context)) LocationAccess.GRANTED else otherwise

    var state by rememberSaveable { mutableStateOf(current(LocationAccess.NOT_ASKED)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Steps are optional, location is not.
        state = current(LocationAccess.DENIED)
        if (state == LocationAccess.GRANTED) onGranted()
    }
    // Permission can change in system settings while we're away.
    LifecycleResumeEffect(Unit) {
        state = current(if (state == LocationAccess.GRANTED) LocationAccess.NOT_ASKED else state)
        onPauseOrDispose { }
    }

    return LocationRequester(state) {
        val wanted = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }
        launcher.launch(wanted.toTypedArray())
    }
}

/** A run with the phone's location switched off records nothing, so ask to turn it on first. */
@Composable
private fun rememberLocationSettingsCheck(onReady: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) onReady()
    }

    return {
        val request = LocationSettingsRequest.Builder()
            .addLocationRequest(
                LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L).build()
            )
            .build()
        LocationServices.getSettingsClient(context)
            .checkLocationSettings(request)
            .addOnSuccessListener { onReady() }
            .addOnFailureListener {
                if (it is ResolvableApiException) {
                    launcher.launch(IntentSenderRequest.Builder(it.resolution).build())
                } else {
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
            }
    }
}

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): LatLng? = try {
    val client = LocationServices.getFusedLocationProviderClient(context)
    val location = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
        ?: client.lastLocation.await()
    location?.let { LatLng(it.latitude, it.longitude) }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
