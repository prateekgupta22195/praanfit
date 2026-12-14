package com.pg.praanfit.service

/** Decides which GPS fixes count towards a run, so jitter doesn't add distance. */
object RouteFilter {
    private const val MAX_ACCURACY_METERS = 20f
    private const val MIN_MOVE_METERS = 5f

    // Faster than any runner, so a jump like this is a GPS error.
    private const val MAX_SPEED_METERS_PER_SECOND = 12f

    fun isAccurate(accuracyMeters: Float): Boolean = accuracyMeters <= MAX_ACCURACY_METERS

    /**
     * Whether a move from the last counted point is real. A rejected fix leaves that point in
     * place, so slow movement still adds up and a later fix is judged against a longer time.
     */
    fun isRealMove(movedMeters: Float, seconds: Float, accuracyMeters: Float): Boolean =
        // The less accurate the fix, the further it has to be to count.
        movedMeters >= maxOf(MIN_MOVE_METERS, accuracyMeters / 2) &&
            movedMeters <= MAX_SPEED_METERS_PER_SECOND * maxOf(seconds, 1f)
}
