package com.pg.praanfit.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.praanfit.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppState { LOADING, ONBOARDING, MAIN }

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: AppPreferences
) : ViewModel() {

    val appState: StateFlow<AppState> = prefs.onboardingCompleted
        .map { if (it) AppState.MAIN else AppState.ONBOARDING }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppState.LOADING)

    fun completeOnboarding(gender: String, weight: Float) {
        viewModelScope.launch {
            prefs.setGender(gender)
            prefs.setWeight(weight)
            prefs.setOnboardingCompleted(true)
        }
    }
}
