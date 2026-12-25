package com.pg.praanfit.ui.home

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pg.praanfit.ui.common.SleepTimeFields
import com.pg.praanfit.ui.common.formatTimeOfDay

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val reminders by viewModel.reminders.collectAsState()
    var editing by remember { mutableStateOf<ReminderState?>(null) }
    val setup = rememberReminderSetup()
    val sleep by viewModel.sleepSchedule.collectAsState()
    var editingSleep by remember { mutableStateOf(false) }

    sleep?.takeIf { editingSleep }?.let { current ->
        AlertDialog(
            onDismissRequest = { editingSleep = false },
            title = { Text("Sleep time") },
            text = { SleepTimeFields(current, viewModel::updateSleepSchedule) },
            confirmButton = { TextButton(onClick = { editingSleep = false }) { Text("Done") } }
        )
    }

    // Only a reminder that is on needs the full-screen permission.
    SideEffect { setup.fullScreenWanted = reminders.any { it.enabled && it.fullScreen } }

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

        sleep?.let {
            AssistChip(
                onClick = { editingSleep = true },
                label = {
                    Text(
                        if (it.startMinutes == it.endMinutes) "No quiet hours"
                        else "Quiet ${formatTimeOfDay(it.startMinutes)} – ${formatTimeOfDay(it.endMinutes)}"
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Change sleep time",
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }

        ReminderSetupCard(setup)

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(reminders) { reminder ->
                ReminderCard(
                    state = reminder,
                    onToggle = {
                        viewModel.toggleReminder(reminder.jobType, it)
                        if (it) setup.onReminderTurnedOn()
                    },
                    onEditInterval = { editing = reminder },
                    onFullScreen = {
                        viewModel.setFullScreen(reminder.jobType, it)
                        if (it && reminder.enabled) {
                            setup.fullScreenWanted = true
                            setup.onReminderTurnedOn()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ReminderCard(
    state: ReminderState,
    onToggle: (Boolean) -> Unit,
    onEditInterval: () -> Unit,
    onFullScreen: (Boolean) -> Unit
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
                Column {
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
                    FilterChip(
                        selected = state.fullScreen,
                        onClick = { onFullScreen(!state.fullScreen) },
                        label = { Text("Full screen") }
                    )
                }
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

private fun formatInterval(minutes: Int): String = when {
    minutes < 60 -> "Every $minutes min"
    minutes == 60 -> "Every hour"
    minutes < 1440 -> "Every ${minutes / 60}h"
    else -> "Daily"
}
