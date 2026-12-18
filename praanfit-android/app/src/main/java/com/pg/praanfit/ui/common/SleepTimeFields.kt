package com.pg.praanfit.ui.common

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pg.praanfit.model.SleepSchedule
import java.util.Calendar

/** Two buttons for the start and end of sleep, each opening a time picker. */
@Composable
fun SleepTimeFields(sleep: SleepSchedule, onChange: (SleepSchedule) -> Unit) {
    // null: closed, true: picking the start, false: picking the end.
    var pickingStart by rememberSaveable { mutableStateOf<Boolean?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        TimeField("Bedtime", sleep.startMinutes) { pickingStart = true }
        TimeField("Wake up", sleep.endMinutes) { pickingStart = false }
    }

    pickingStart?.let { isStart ->
        TimeDialog(
            initialMinutes = if (isStart) sleep.startMinutes else sleep.endMinutes,
            onConfirm = {
                onChange(if (isStart) sleep.copy(startMinutes = it) else sleep.copy(endMinutes = it))
                pickingStart = null
            },
            onDismiss = { pickingStart = null }
        )
    }
}

@Composable
private fun TimeField(label: String, minutes: Int, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onClick) { Text(formatTimeOfDay(minutes)) }
    }
}

/** Follows the device's 12 or 24 hour setting. */
@Composable
fun formatTimeOfDay(minutes: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minutes / 60)
        set(Calendar.MINUTE, minutes % 60)
    }
    return DateFormat.getTimeFormat(LocalContext.current).format(calendar.time)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initialMinutes: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
