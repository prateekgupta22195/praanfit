package com.pg.praanfit.model

import java.util.Calendar
import java.util.TimeZone

/**
 * The hours in which no reminder may show, as minutes after midnight. The window may cross
 * midnight. Equal values mean there is no window.
 */
data class SleepSchedule(val startMinutes: Int, val endMinutes: Int) {

    fun isAsleep(time: Long, zone: TimeZone = TimeZone.getDefault()): Boolean {
        val calendar = Calendar.getInstance(zone).apply { timeInMillis = time }
        val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return if (startMinutes <= endMinutes) {
            minute >= startMinutes && minute < endMinutes
        } else {
            minute >= startMinutes || minute < endMinutes
        }
    }

    /** [time] itself when awake, otherwise the moment this sleep window ends. */
    fun nextAwakeTime(time: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        if (!isAsleep(time, zone)) return time
        val wake = Calendar.getInstance(zone).apply {
            timeInMillis = time
            set(Calendar.HOUR_OF_DAY, endMinutes / 60)
            set(Calendar.MINUTE, endMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (wake.timeInMillis <= time) wake.add(Calendar.DAY_OF_MONTH, 1)
        return wake.timeInMillis
    }

    companion object {
        val DEFAULT = SleepSchedule(startMinutes = 23 * 60, endMinutes = 7 * 60)
    }
}
