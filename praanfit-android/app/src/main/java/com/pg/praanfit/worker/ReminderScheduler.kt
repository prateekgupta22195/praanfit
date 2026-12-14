package com.pg.praanfit.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.pg.praanfit.data.preferences.AppPreferences
import com.pg.praanfit.model.JobType
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun schedule(
        context: Context,
        jobType: JobType,
        intervalMinutes: Int,
        policy: ExistingPeriodicWorkPolicy
    ) {
        val data = Data.Builder()
            .putString("title", jobType.title)
            .putString("message", jobType.message)
            .build()

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(
            intervalMinutes.toLong(), TimeUnit.MINUTES
        )
            .setInitialDelay(intervalMinutes.toLong(), TimeUnit.MINUTES)
            .setInputData(data)
            .addTag(jobType.jobName)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(jobType.jobName, policy, request)
    }

    fun cancel(context: Context, jobType: JobType) {
        WorkManager.getInstance(context).cancelUniqueWork(jobType.jobName)
    }

    // KEEP so that opening the app doesn't restart running countdowns.
    suspend fun sync(context: Context, prefs: AppPreferences) {
        JobType.entries.forEach { job ->
            if (prefs.getReminderEnabled(job).first()) {
                schedule(context, job, prefs.getReminderInterval(job).first(), ExistingPeriodicWorkPolicy.KEEP)
            } else {
                cancel(context, job)
            }
        }
    }
}
