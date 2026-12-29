package com.reau.app.scene

/**
 * Whether the bike stands still, from the speed the phone's GPS says. It is what lets the phone's video on the dash, so it answers no whenever it is not sure:
 * no speed (no GPS, no permission, an old fix) is moving, one reading over [MOVING_MPS] is moving at once, and still takes [STILL_MS] of nothing but still readings.
 */
class Standstill {
    private var stillSinceMs: Long? = null

    /** [speedMps]: the speed of a fresh fix, null when there is none. True once the bike has stood still for [STILL_MS]. */
    @Synchronized
    fun see(nowMs: Long, speedMps: Float?): Boolean {
        if (speedMps == null || speedMps.isNaN() || speedMps > MOVING_MPS) {
            stillSinceMs = null
            return false
        }
        val since = stillSinceMs ?: nowMs.also { stillSinceMs = it }
        return nowMs - since >= STILL_MS
    }

    companion object {
        /** Some 3.6 km/h: a standing phone's GPS wanders below it. */
        const val MOVING_MPS = 1f
        const val STILL_MS = 5_000L

        /** A fix older than this says nothing of whether the bike moves now (the GPS gives one a second). */
        const val FRESH_MS = 2_500L
    }
}
