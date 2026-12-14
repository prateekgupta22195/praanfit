package com.pg.praanfit.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteFilterTest {

    @Test
    fun rejectsInaccurateFixes() {
        assertTrue(RouteFilter.isAccurate(20f))
        assertFalse(RouteFilter.isAccurate(21f))
    }

    @Test
    fun ignoresJitterWhileStandingStill() {
        assertFalse(RouteFilter.isRealMove(movedMeters = 4f, seconds = 3f, accuracyMeters = 5f))
        assertFalse(RouteFilter.isRealMove(movedMeters = 8f, seconds = 3f, accuracyMeters = 18f))
    }

    @Test
    fun countsRunning() {
        assertTrue(RouteFilter.isRealMove(movedMeters = 9f, seconds = 3f, accuracyMeters = 8f))
    }

    @Test
    fun rejectsImpossibleJumps() {
        assertFalse(RouteFilter.isRealMove(movedMeters = 200f, seconds = 3f, accuracyMeters = 10f))
        // The same distance is fine after a long gap without signal.
        assertTrue(RouteFilter.isRealMove(movedMeters = 200f, seconds = 60f, accuracyMeters = 10f))
    }
}
