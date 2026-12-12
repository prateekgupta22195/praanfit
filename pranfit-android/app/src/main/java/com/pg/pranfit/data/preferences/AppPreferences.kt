package com.pg.pranfit.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pranfit_prefs")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val onboardingCompleted: Flow<Boolean>
        get() = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    val gender: Flow<String>
        get() = context.dataStore.data.map { it[Keys.GENDER] ?: "" }

    suspend fun setGender(gender: String) {
        context.dataStore.edit { it[Keys.GENDER] = gender }
    }

    val weight: Flow<Float>
        get() = context.dataStore.data.map { it[Keys.WEIGHT] ?: 70f }

    suspend fun setWeight(weight: Float) {
        context.dataStore.edit { it[Keys.WEIGHT] = weight }
    }

    fun getReminderEnabled(jobName: String): Flow<Boolean> =
        context.dataStore.data.map { it[booleanPreferencesKey("${jobName}_enabled")] ?: true }

    suspend fun setReminderEnabled(jobName: String, enabled: Boolean) {
        context.dataStore.edit { it[booleanPreferencesKey("${jobName}_enabled")] = enabled }
    }

    fun getReminderInterval(jobName: String): Flow<Int> =
        context.dataStore.data.map { it[intPreferencesKey("${jobName}_interval")] ?: 120 }

    suspend fun setReminderInterval(jobName: String, intervalMinutes: Int) {
        context.dataStore.edit { it[intPreferencesKey("${jobName}_interval")] = intervalMinutes }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GENDER = stringPreferencesKey("gender")
        val WEIGHT = floatPreferencesKey("weight")
    }
}
