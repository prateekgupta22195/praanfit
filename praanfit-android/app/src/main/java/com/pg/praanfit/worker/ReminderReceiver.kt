package com.pg.praanfit.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.pg.praanfit.R
import com.pg.praanfit.model.JobType
import com.pg.praanfit.ui.MainActivity

/** Shows a reminder when its alarm fires and sets the next one. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val job = JobType.entries.find { it.jobName == intent.action } ?: return
        val interval = ReminderScheduler.intervalOf(context, job) ?: return

        ReminderScheduler.schedule(context, job, interval)
        // Android can deliver an alarm late, which may land it in sleep time.
        if (ReminderScheduler.sleepScheduleOf(context).isAsleep(System.currentTimeMillis())) return
        showNotification(context, job)
    }

    private fun showNotification(context: Context, job: JobType) {
        val manager = context.getSystemService(NotificationManager::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Health Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(job.title)
            .setContentText(job.message)
            .setSmallIcon(R.drawable.ic_stat_runner)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        manager.notify(job.title.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "praanfit_reminders"
    }
}
