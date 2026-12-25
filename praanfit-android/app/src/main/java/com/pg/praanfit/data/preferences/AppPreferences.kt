package com.pg.praanfit.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pg.praanfit.model.JobType
import com.pg.praanfit.model.SleepSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "praanfit_prefs")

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

    val sleepSchedule: Flow<SleepSchedule>
        get() = context.dataStore.data.map {
            SleepSchedule(
                it[Keys.SLEEP_START] ?: SleepSchedule.DEFAULT.startMinutes,
                it[Keys.SLEEP_END] ?: SleepSchedule.DEFAULT.endMinutes
            )
        }

    suspend fun setSleepSchedule(sleep: SleepSchedule) {
        context.dataStore.edit {
            it[Keys.SLEEP_START] = sleep.startMinutes
            it[Keys.SLEEP_END] = sleep.endMinutes
        }
    }

    fun getReminderEnabled(job: JobType): Flow<Boolean> =
        context.dataStore.data.map {
            it[booleanPreferencesKey("${job.jobName}_enabled")] ?: job.defaultEnabled
        }

    suspend fun setReminderEnabled(job: JobType, enabled: Boolean) {
        context.dataStore.edit { it[booleanPreferencesKey("${job.jobName}_enabled")] = enabled }
    }

    fun getReminderInterval(job: JobType): Flow<Int> =
        context.dataStore.data.map {
            it[intPreferencesKey("${job.jobName}_interval")] ?: job.defaultIntervalMinutes
        }

    suspend fun setReminderInterval(job: JobType, intervalMinutes: Int) {
        context.dataStore.edit { it[intPreferencesKey("${job.jobName}_interval")] = intervalMinutes }
    }

    fun getReminderFullScreen(job: JobType): Flow<Boolean> =
        context.dataStore.data.map {
            it[booleanPreferencesKey("${job.jobName}_full_screen")] ?: false
        }

    suspend fun setReminderFullScreen(job: JobType, fullScreen: Boolean) {
        context.dataStore.edit { it[booleanPreferencesKey("${job.jobName}_full_screen")] = fullScreen }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GENDER = stringPreferencesKey("gender")
        val WEIGHT = floatPreferencesKey("weight")
        val SLEEP_START = intPreferencesKey("sleep_start_minutes")
        val SLEEP_END = intPreferencesKey("sleep_end_minutes")
    }
}
