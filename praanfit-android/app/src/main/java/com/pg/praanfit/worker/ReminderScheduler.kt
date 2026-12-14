package com.pg.praanfit.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pg.praanfit.data.preferences.AppPreferences
import com.pg.praanfit.model.JobType
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Reminders use AlarmManager because Doze holds WorkManager jobs back until the phone is used.
 * Each alarm fires once; [ReminderReceiver] sets the next one.
 */
object ReminderScheduler {

    /** Starts a new countdown of [intervalMinutes]. */
    fun schedule(context: Context, jobType: JobType, intervalMinutes: Int) {
        alarms(context).edit().putInt(intervalKey(jobType), intervalMinutes).apply()
        setAlarm(context, jobType, nextTime(intervalMinutes))
    }

    fun cancel(context: Context, jobType: JobType) {
        alarms(context).edit()
            .remove(intervalKey(jobType))
            .remove(timeKey(jobType))
            .apply()
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, jobType))
    }

    /**
     * Sets the alarms again, keeping countdowns that are still running. Needed after a reboot or
     * app update, and when the exact alarm permission changes.
     */
    fun restore(context: Context) {
        JobType.entries.forEach { job ->
            val interval = intervalOf(context, job) ?: return@forEach
            val saved = alarms(context).getLong(timeKey(job), 0)
            setAlarm(
                context,
                job,
                if (saved > System.currentTimeMillis()) saved else nextTime(interval)
            )
        }
    }

    /** Brings the alarms in line with the saved settings. */
    suspend fun sync(context: Context, prefs: AppPreferences) {
        JobType.entries.forEach { job ->
            if (prefs.getReminderEnabled(job).first()) {
                val interval = prefs.getReminderInterval(job).first()
                if (intervalOf(context, job) != interval) schedule(context, job, interval)
            } else {
                cancel(context, job)
            }
        }
        restore(context)
    }

    /** The interval of an active reminder, or null if it is off. */
    fun intervalOf(context: Context, jobType: JobType): Int? =
        alarms(context).getInt(intervalKey(jobType), 0).takeIf { it > 0 }

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun setAlarm(context: Context, jobType: JobType, time: Long) {
        alarms(context).edit().putLong(timeKey(jobType), time).apply()
        val manager = context.getSystemService(AlarmManager::class.java)
        val intent = pendingIntent(context, jobType)
        if (canScheduleExact(context)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
        }
    }

    // The action keeps each reminder's PendingIntent separate.
    private fun pendingIntent(context: Context, jobType: JobType): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(jobType.jobName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun nextTime(intervalMinutes: Int): Long =
        System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(intervalMinutes.toLong())

    private fun alarms(context: Context) =
        context.getSharedPreferences("reminder_alarms", Context.MODE_PRIVATE)

    private fun intervalKey(jobType: JobType) = "${jobType.jobName}_interval"

    private fun timeKey(jobType: JobType) = "${jobType.jobName}_time"
}
