package com.pg.praanfit.ui.reminder

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pg.praanfit.model.JobType
import com.pg.praanfit.ui.theme.PraanFitTheme
import com.pg.praanfit.worker.ReminderReceiver
import com.pg.praanfit.worker.ReminderScheduler

/** A reminder shown over the lock screen. It rings for a short while, then stays quietly. */
class ReminderAlarmActivity : ComponentActivity() {

    private var job by mutableStateOf<JobType?>(null)
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ringUntil = 0L
    private val stopRinging = Runnable { silence() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        if (!load(intent)) return

        setContent {
            PraanFitTheme {
                job?.let { AlarmContent(it) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        silence()
        if (load(intent) && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
            ring()
        }
    }

    override fun onStart() {
        super.onStart()
        ring()
    }

    override fun onStop() {
        silence()
        super.onStop()
    }

    private fun load(intent: Intent): Boolean {
        val next = JobType.entries.find { it.jobName == intent.getStringExtra(EXTRA_JOB) }
        if (next == null) {
            finish()
            return false
        }
        job = next
        ringUntil = SystemClock.elapsedRealtime() + RING_MS
        return true
    }

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun ring() {
        val left = ringUntil - SystemClock.elapsedRealtime()
        if (left <= 0 || player != null) return
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val alarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        player = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { uri ->
            val media = MediaPlayer()
            try {
                media.setAudioAttributes(alarm)
                media.setDataSource(this, uri)
                media.isLooping = true
                media.prepare()
                media.start()
                media
            } catch (_: Exception) {
                // An unreadable ringtone still leaves the screen and vibration.
                media.release()
                null
            }
        }

        val vibrator = getSystemService(Vibrator::class.java)
        val pattern = longArrayOf(0, 600, 900)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), alarm)
        } else {
            vibrator.vibrate(pattern, 0, alarm)
        }

        handler.postDelayed(stopRinging, left)
    }

    private fun silence() {
        handler.removeCallbacks(stopRinging)
        player?.release()
        player = null
        getSystemService(Vibrator::class.java).cancel()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun close(job: JobType) {
        getSystemService(NotificationManager::class.java)
            .cancel(ReminderReceiver.notificationId(job))
        finish()
    }

    @androidx.compose.runtime.Composable
    private fun AlarmContent(job: JobType) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = job.icon,
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = job.message,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(48.dp))
                Button(onClick = { close(job) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Done")
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        ReminderScheduler.snooze(this@ReminderAlarmActivity, job)
                        close(job)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Snooze ${ReminderScheduler.SNOOZE_MINUTES} min")
                }
            }
        }
    }

    companion object {
        private const val EXTRA_JOB = "job"
        private const val RING_MS = 30_000L

        fun intent(context: Context, job: JobType): Intent =
            Intent(context, ReminderAlarmActivity::class.java)
                .putExtra(EXTRA_JOB, job.jobName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
