package com.pg.praanfit.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SleepScheduleTest {

    private val zone = TimeZone.getTimeZone("UTC")
    private val night = SleepSchedule(23 * 60, 7 * 60)

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(2026, Calendar.MARCH, day, hour, minute)
        }.timeInMillis

    @Test
    fun windowAcrossMidnight() {
        assertFalse(night.isAsleep(at(1, 22, 59), zone))
        assertTrue(night.isAsleep(at(1, 23), zone))
        assertTrue(night.isAsleep(at(2, 6, 59), zone))
        assertFalse(night.isAsleep(at(2, 7), zone))
    }

    @Test
    fun movesToTheEndOfTheWindow() {
        assertEquals(at(2, 7), night.nextAwakeTime(at(1, 23, 30), zone))
        assertEquals(at(2, 7), night.nextAwakeTime(at(2, 3), zone))
        assertEquals(at(1, 12), night.nextAwakeTime(at(1, 12), zone))
    }

    @Test
    fun windowWithinOneDay() {
        val nap = SleepSchedule(9 * 60, 17 * 60)
        assertEquals(at(1, 17), nap.nextAwakeTime(at(1, 10), zone))
        assertFalse(nap.isAsleep(at(1, 20), zone))
    }

    @Test
    fun equalTimesMeanNoWindow() {
        assertFalse(SleepSchedule(480, 480).isAsleep(at(1, 8), zone))
    }
}
