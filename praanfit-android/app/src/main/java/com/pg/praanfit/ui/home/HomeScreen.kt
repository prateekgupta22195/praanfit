package com.pg.praanfit.ui.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pg.praanfit.worker.ReminderScheduler

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val reminders by viewModel.reminders.collectAsState()
    var editing by remember { mutableStateOf<ReminderState?>(null) }

    editing?.let { reminder ->
        IntervalDialog(
            state = reminder,
            onSelect = {
                viewModel.updateInterval(reminder.jobType, it)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "PraanFit",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Health Reminders",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotificationPermissionPrompt()
        ExactAlarmPrompt()

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(reminders) { reminder ->
                ReminderCard(
                    state = reminder,
                    onToggle = { viewModel.toggleReminder(reminder.jobType, it) },
                    onEditInterval = { editing = reminder }
                )
            }
        }
    }
}

@Composable
private fun ReminderCard(
    state: ReminderState,
    onToggle: (Boolean) -> Unit,
    onEditInterval: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (state.enabled)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = state.jobType.icon,
                contentDescription = state.jobType.title,
                modifier = Modifier.size(40.dp),
                tint = if (state.enabled)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.jobType.title,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = state.jobType.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AssistChip(
                    onClick = onEditInterval,
                    label = { Text(formatInterval(state.intervalMinutes)) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Change interval",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            Switch(
                checked = state.enabled,
                onCheckedChange = onToggle
            )
        }
    }
}

private val intervalOptions = listOf(15, 30, 60, 120, 180, 240, 360, 720, 1440)

@Composable
private fun IntervalDialog(
    state: ReminderState,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(state.jobType.title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                intervalOptions.forEach { minutes ->
                    val selected = minutes == state.intervalMinutes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected, onClick = { onSelect(minutes) })
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(formatInterval(minutes))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun NotificationPermissionPrompt() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val permission = Manifest.permission.POST_NOTIFICATIONS
    fun isGranted() =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(isGranted()) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }

    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(permission)
    }
    LifecycleResumeEffect(Unit) {
        granted = isGranted()
        onPauseOrDispose { }
    }

    if (!granted) {
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        ) {
            Text("Notifications are off. Tap to turn them on.")
        }
    }
}

@Composable
private fun ExactAlarmPrompt() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val context = LocalContext.current
    var allowed by remember { mutableStateOf(ReminderScheduler.canScheduleExact(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = ReminderScheduler.canScheduleExact(context)
        // Switches the pending alarms to exact ones once the user allows it.
        ReminderScheduler.restore(context)
        onPauseOrDispose { }
    }

    if (!allowed) {
        // Android has no pop-up of its own for this permission, only a settings screen.
        var showDialog by rememberSaveable { mutableStateOf(true) }
        val openSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text("Get reminders on time") },
                text = { Text("Turn on \"Alarms & reminders\" so reminders arrive while your phone is idle.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDialog = false
                            openSettings()
                        }
                    ) { Text("Open settings") }
                },
                dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Not now") } }
            )
        }

        TextButton(onClick = openSettings) {
            Text("Reminders may arrive late. Tap to allow on-time alarms.")
        }
    }
}

private fun formatInterval(minutes: Int): String = when {
    minutes < 60 -> "Every $minutes min"
    minutes == 60 -> "Every hour"
    minutes < 1440 -> "Every ${minutes / 60}h"
    else -> "Daily"
}
