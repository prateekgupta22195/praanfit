package com.pg.pranfit.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.pg.pranfit.model.JobType
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun schedule(context: Context, jobType: JobType, intervalMinutes: Int) {
        val data = Data.Builder()
            .putString("title", jobType.title)
            .putString("message", jobType.message)
            .build()

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(
            intervalMinutes.toLong(), TimeUnit.MINUTES
        )
            .setInputData(data)
            .addTag(jobType.jobName)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                jobType.jobName,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
    }

    fun cancel(context: Context, jobType: JobType) {
        WorkManager.getInstance(context).cancelUniqueWork(jobType.jobName)
    }

    fun scheduleAll(context: Context) {
        JobType.entries.forEach { job ->
            schedule(context, job, job.defaultIntervalMinutes)
        }
    }
}
