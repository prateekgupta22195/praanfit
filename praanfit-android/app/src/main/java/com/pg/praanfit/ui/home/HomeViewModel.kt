package com.pg.praanfit.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.praanfit.data.preferences.AppPreferences
import com.pg.praanfit.model.JobType
import com.pg.praanfit.model.SleepSchedule
import com.pg.praanfit.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReminderState(
    val jobType: JobType,
    val enabled: Boolean,
    val intervalMinutes: Int,
    val fullScreen: Boolean
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: AppPreferences
) : ViewModel() {

    val reminders: StateFlow<List<ReminderState>> = combine(
        JobType.entries.map { job ->
            combine(
                prefs.getReminderEnabled(job),
                prefs.getReminderInterval(job),
                prefs.getReminderFullScreen(job)
            ) { enabled, interval, fullScreen ->
                ReminderState(job, enabled, interval, fullScreen)
            }
        }
    ) { it.toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sleepSchedule: StateFlow<SleepSchedule?> = prefs.sleepSchedule
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun updateSleepSchedule(sleep: SleepSchedule) {
        viewModelScope.launch {
            prefs.setSleepSchedule(sleep)
            ReminderScheduler.setSleepSchedule(context, sleep)
        }
    }

    fun toggleReminder(jobType: JobType, enabled: Boolean) {
        viewModelScope.launch {
            prefs.setReminderEnabled(jobType, enabled)
            if (enabled) reschedule(jobType) else ReminderScheduler.cancel(context, jobType)
        }
    }

    fun setFullScreen(jobType: JobType, fullScreen: Boolean) {
        viewModelScope.launch {
            prefs.setReminderFullScreen(jobType, fullScreen)
            ReminderScheduler.setFullScreen(context, jobType, fullScreen)
        }
    }

    fun updateInterval(jobType: JobType, intervalMinutes: Int) {
        viewModelScope.launch {
            prefs.setReminderInterval(jobType, intervalMinutes)
            if (prefs.getReminderEnabled(jobType).first()) reschedule(jobType)
        }
    }

    private suspend fun reschedule(jobType: JobType) {
        ReminderScheduler.schedule(context, jobType, prefs.getReminderInterval(jobType).first())
    }
}
