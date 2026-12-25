package com.pg.praanfit.worker

import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.pg.praanfit.R
import com.pg.praanfit.model.JobType
import com.pg.praanfit.ui.MainActivity
import com.pg.praanfit.ui.reminder.ReminderAlarmActivity

/** Shows a reminder when its alarm fires and sets the next one. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val snoozed = action.endsWith(ReminderScheduler.SNOOZE_SUFFIX)
        val name = action.removeSuffix(ReminderScheduler.SNOOZE_SUFFIX)
        val job = JobType.entries.find { it.jobName == name } ?: return
        val interval = ReminderScheduler.intervalOf(context, job) ?: return

        if (!snoozed) ReminderScheduler.schedule(context, job, interval)
        // Android can deliver an alarm late, which may land it in sleep time.
        if (ReminderScheduler.sleepScheduleOf(context).isAsleep(System.currentTimeMillis())) return
        showNotification(context, job)
    }

    private fun showNotification(context: Context, job: JobType) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val fullScreen = ReminderScheduler.isFullScreen(context, job) && canUseFullScreen(context)
        // Android opens the full screen only while the phone is locked or its screen is off.
        val takesOver = fullScreen && (
            !context.getSystemService(PowerManager::class.java).isInteractive ||
                context.getSystemService(KeyguardManager::class.java).isKeyguardLocked
            )
        val channel = when {
            takesOver -> ALARM_CHANNEL_ID
            fullScreen -> POPUP_CHANNEL_ID
            else -> CHANNEL_ID
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(channel(channel))
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channel)
            .setContentTitle(job.title)
            .setContentText(job.message)
            .setSmallIcon(R.drawable.ic_stat_runner)
            .setContentIntent(openApp)
            .setAutoCancel(true)

        if (fullScreen) {
            val alarmScreen = PendingIntent.getActivity(
                context,
                job.ordinal,
                ReminderAlarmActivity.intent(context, job),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(alarmScreen, true)
        }

        // A repeat of the same notification would not open the full screen again.
        manager.cancel(notificationId(job))
        manager.notify(notificationId(job), builder.build())
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun channel(id: String): NotificationChannel = when (id) {
        // Silent: the full screen rings by itself, and stops by itself.
        ALARM_CHANNEL_ID -> NotificationChannel(
            id, "Full-screen reminders", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setSound(null, null)
            enableVibration(false)
        }
        POPUP_CHANNEL_ID -> NotificationChannel(
            id, "Pop-up reminders", NotificationManager.IMPORTANCE_HIGH
        )
        else -> NotificationChannel(id, "Health Reminders", NotificationManager.IMPORTANCE_DEFAULT)
    }

    companion object {
        const val CHANNEL_ID = "praanfit_reminders"
        private const val ALARM_CHANNEL_ID = "praanfit_reminders_full_screen"
        private const val POPUP_CHANNEL_ID = "praanfit_reminders_popup"

        fun notificationId(job: JobType): Int = job.title.hashCode()

        fun canUseFullScreen(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    }
}
