package com.pg.pranfit.ui.running

import android.Manifest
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@Composable
fun RunningScreen(viewModel: RunningViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var showHistory by remember { mutableStateOf(false) }

    if (showHistory) {
        RunningHistoryScreen(
            viewModel = viewModel,
            onBack = { showHistory = false }
        )
    } else {
        RunningContent(
            uiState = uiState,
            onStart = viewModel::startRun,
            onStop = viewModel::stopRun,
            onShowHistory = { showHistory = true }
        )
    }
}

@Composable
private fun RunningContent(
    uiState: RunningUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onShowHistory: () -> Unit
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(0.0, 0.0), 15f)
    }

    LaunchedEffect(uiState.currentLat, uiState.currentLng) {
        if (uiState.currentLat != 0.0 || uiState.currentLng != 0.0) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(
                LatLng(uiState.currentLat, uiState.currentLng), 16f
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            if (uiState.routePoints.size >= 2) {
                Polyline(
                    points = uiState.routePoints.map { LatLng(it.first, it.second) },
                    color = androidx.compose.ui.graphics.Color(0xFF4CAF50),
                    width = 8f
                )
            }
        }

        IconButton(
            onClick = onShowHistory,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            Icon(
                Icons.Default.History,
                contentDescription = "History",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.isRunning) {
                StatsCard(uiState)
                Spacer(modifier = Modifier.height(16.dp))
            }

            FloatingActionButton(
                onClick = { if (uiState.isRunning) onStop() else onStart() },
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
private fun StatsCard(uiState: RunningUiState) {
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
