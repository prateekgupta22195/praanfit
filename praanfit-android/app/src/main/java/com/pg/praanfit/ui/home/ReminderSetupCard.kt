package com.pg.praanfit.ui.home

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pg.praanfit.worker.ReminderReceiver
import com.pg.praanfit.worker.ReminderScheduler

/**
 * What a reminder needs to arrive on time, and whether each piece is in place.
 *
 * - Notifications: any Android version (24+). The runtime dialog exists on 13+; before that the user
 *   can still switch notifications, or the reminder channel (26+), off in settings.
 * - Exact alarms: only a permission on 12+ (31+). Earlier versions always allow them.
 * - Battery optimisation: Doze exists from 6.0 (23), below our minSdk, so it applies everywhere.
 */
@Stable
class ReminderSetup internal constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("ui_prompts", Context.MODE_PRIVATE)

    var notificationsOk by mutableStateOf(true)
        private set
    var alarmsOk by mutableStateOf(true)
        private set
    var batteryOk by mutableStateOf(true)
        private set
    var fullScreenAllowed by mutableStateOf(true)
        private set
    /** True when a reminder that is on uses the full screen. */
    var fullScreenWanted by mutableStateOf(false)
    val fullScreenOk get() = !fullScreenWanted || fullScreenAllowed
    var collapsed by mutableStateOf(prefs.getBoolean(KEY_COLLAPSED, false))
        private set

    /** Set by [rememberReminderSetup]; asks for the Android 13+ notification permission. */
    internal var requestNotificationPermission: (fromUserTap: Boolean) -> Unit = {}

    val showsAlarmRow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val needsAttention get() = !notificationsOk || !alarmsOk || !batteryOk || !fullScreenOk

    fun refresh() {
        notificationsOk = notificationsEnabled()
        alarmsOk = ReminderScheduler.canScheduleExact(context)
        fullScreenAllowed = ReminderReceiver.canUseFullScreen(context)
        batteryOk = context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    fun collapse(value: Boolean) {
        collapsed = value
        prefs.edit().putBoolean(KEY_COLLAPSED, value).apply()
    }

    /** Call when the user turns a reminder on: the best moment to ask. */
    fun onReminderTurnedOn() {
        refresh()
        if (!needsAttention) return
        collapse(false)
        if (!notificationsOk && needsRuntimePermission() && !hasRuntimePermission()) {
            requestNotificationPermission(false)
        }
    }

    internal fun needsRuntimePermission() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    internal fun hasRuntimePermission() =
        !needsRuntimePermission() || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    // The reminder channel is only created when the first reminder fires, so a missing one is fine.
    private fun notificationsEnabled(): Boolean {
        if (!hasRuntimePermission()) return false
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        val channel = manager.getNotificationChannelCompat(ReminderReceiver.CHANNEL_ID)
        return channel == null || channel.importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    private companion object {
        const val KEY_COLLAPSED = "reminder_setup_collapsed"
    }
}

private const val INSTANT_ANSWER_MS = 400L

@Composable
fun rememberReminderSetup(): ReminderSetup {
    val context = LocalContext.current
    val setup = remember { ReminderSetup(context).also { it.refresh() } }

    var askedAt by remember { mutableLongStateOf(0L) }
    var fromTap by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        setup.refresh()
        // After two refusals Android skips the dialog and answers at once. When the user tapped
        // "Allow" and got an instant "no", the only way forward is the settings screen.
        val instant = SystemClock.elapsedRealtime() - askedAt < INSTANT_ANSWER_MS
        if (!granted && fromTap && instant) openNotificationSettings(context)
    }

    setup.requestNotificationPermission = { userTap ->
        fromTap = userTap
        askedAt = SystemClock.elapsedRealtime()
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LifecycleResumeEffect(Unit) {
        setup.refresh()
        // Switches pending alarms to exact ones once the user allows it.
        ReminderScheduler.restore(context)
        onPauseOrDispose { }
    }
    return setup
}

@Composable
fun ReminderSetupCard(setup: ReminderSetup) {
    if (!setup.needsAttention) return

    val context = LocalContext.current

    // Without notifications nothing shows at all, so that state can never be collapsed.
    val collapsed = setup.collapsed && setup.notificationsOk

    if (collapsed) {
        TextButton(onClick = { setup.collapse(false) }) {
            Text("Reminder setup is incomplete. Tap to fix.")
        }
        return
    }

    val missing = listOf(setup.notificationsOk, setup.alarmsOk || !setup.showsAlarmRow, setup.batteryOk, setup.fullScreenOk)
        .count { !it }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!setup.notificationsOk)
                MaterialTheme.colorScheme.errorContainer
            else
                MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Finish setting up reminders ($missing left)",
                style = MaterialTheme.typography.titleMedium
            )

            SetupRow(
                done = setup.notificationsOk,
                title = "Notifications",
                reason = "Needed to show your reminders.",
                onAllow = {
                    if (setup.needsRuntimePermission() && !setup.hasRuntimePermission()) {
                        setup.requestNotificationPermission(true)
                    } else {
                        openNotificationSettings(context)
                    }
                }
            )

            if (setup.showsAlarmRow) {
                SetupRow(
                    done = setup.alarmsOk,
                    enabled = setup.notificationsOk,
                    title = "On-time alarms",
                    reason = "Lets reminders arrive on time while your phone is idle.",
                    onAllow = { openExactAlarmSettings(context) }
                )
            }

            SetupRow(
                done = setup.batteryOk,
                enabled = setup.notificationsOk,
                title = "Background activity",
                reason = "Stops battery saving from delaying reminders. Pick PraanFit and choose \"Don't optimize\".",
                onAllow = { openBatterySettings(context) }
            )

            // Android 14+ only; older versions always allow it.
            if (setup.fullScreenWanted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                SetupRow(
                    done = setup.fullScreenAllowed,
                    enabled = setup.notificationsOk,
                    title = "Full-screen reminders",
                    reason = "Lets reminders open over your lock screen. Without it they show as notifications.",
                    onAllow = { openFullScreenSettings(context) }
                )
            }

            if (setup.notificationsOk) {
                TextButton(
                    onClick = { setup.collapse(true) },
                    modifier = Modifier.align(Alignment.End)
                ) { Text("Not now") }
            }
        }
    }
}

@Composable
private fun SetupRow(
    done: Boolean,
    title: String,
    reason: String,
    onAllow: () -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (done) "✓" else "○",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (!done) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!done) {
            TextButton(onClick = onAllow, enabled = enabled) { Text("Allow") }
        }
    }
}

private fun openNotificationSettings(context: Context) {
    // The dedicated screen exists from Android 8; older versions get the app's details page.
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        appDetailsIntent(context)
    }
    launchSettings(context, intent)
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    launchSettings(
        context,
        Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.fromParts("package", context.packageName, null)
        )
    )
}

private fun openFullScreenSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    launchSettings(
        context,
        Intent(
            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
            Uri.fromParts("package", context.packageName, null)
        )
    )
}

private fun openBatterySettings(context: Context) {
    launchSettings(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
}

private fun appDetailsIntent(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.fromParts("package", context.packageName, null))

/** Some manufacturers remove or rename these screens, so fall back to the app's details page. */
private fun launchSettings(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(appDetailsIntent(context))
        } catch (_: ActivityNotFoundException) {
            // Nothing more we can open.
        }
    } catch (_: SecurityException) {
        // A few ROMs block the screen for third-party apps.
    }
}
