package com.pg.praanfit.ui.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.praanfit.data.preferences.AppPreferences
import com.pg.praanfit.model.SleepSchedule
import com.pg.praanfit.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppState { LOADING, ONBOARDING, MAIN }

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: AppPreferences
) : ViewModel() {

    val appState: StateFlow<AppState> = prefs.onboardingCompleted
        .map { if (it) AppState.MAIN else AppState.ONBOARDING }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppState.LOADING)

    fun completeOnboarding(gender: String, weight: Float, sleep: SleepSchedule) {
        viewModelScope.launch {
            prefs.setGender(gender)
            prefs.setWeight(weight)
            prefs.setSleepSchedule(sleep)
            ReminderScheduler.setSleepSchedule(context, sleep)
            prefs.setOnboardingCompleted(true)
        }
    }
}
