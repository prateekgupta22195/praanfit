package com.pg.pranfit.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pg.pranfit.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: AppPreferences
) : ViewModel() {

    val onboardingCompleted: Flow<Boolean> = prefs.onboardingCompleted

    fun completeOnboarding(gender: String, weight: Float) {
        viewModelScope.launch {
            prefs.setGender(gender)
            prefs.setWeight(weight)
            prefs.setOnboardingCompleted(true)
        }
    }
}
