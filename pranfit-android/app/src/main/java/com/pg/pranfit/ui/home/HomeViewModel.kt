package com.pg.pranfit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.preferences.AppPreferences
import com.pg.pranfit.model.JobType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReminderState(
    val jobType: JobType,
    val enabled: Boolean = true,
    val intervalMinutes: Int = 120
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val prefs: AppPreferences
) : ViewModel() {

    private val _reminders = MutableStateFlow<List<ReminderState>>(emptyList())
    val reminders: StateFlow<List<ReminderState>> = _reminders

    init {
        loadReminders()
    }

    private fun loadReminders() {
        viewModelScope.launch {
            val states = JobType.entries.map { job ->
                ReminderState(
                    jobType = job,
                    enabled = prefs.getReminderEnabled(job.jobName).first(),
                    intervalMinutes = prefs.getReminderInterval(job.jobName).first()
                )
            }
            _reminders.value = states
        }
    }

    fun toggleReminder(jobType: JobType, enabled: Boolean) {
        viewModelScope.launch {
            prefs.setReminderEnabled(jobType.jobName, enabled)
            _reminders.value = _reminders.value.map {
                if (it.jobType == jobType) it.copy(enabled = enabled) else it
            }
        }
    }

    fun updateInterval(jobType: JobType, intervalMinutes: Int) {
        viewModelScope.launch {
            prefs.setReminderInterval(jobType.jobName, intervalMinutes)
            _reminders.value = _reminders.value.map {
                if (it.jobType == jobType) it.copy(intervalMinutes = intervalMinutes) else it
            }
        }
    }
}
