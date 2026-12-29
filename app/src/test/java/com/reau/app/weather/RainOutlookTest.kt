package com.reau.app.weather

import com.reau.app.service.DayNight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

/** What the full screens are told of the rain ([InfoRing.rainOutlook]): the same rain as the ring's page, with the quarters of the next hour. */
class RainOutlookTest {
    private val now = LocalDateTime.of(2026, 12, 29, 15, 0)
    private val wall = now.toEpochSecond(ZoneOffset.UTC) * 1_000L
    private val bogota = DayNight.Place(4.7, -74.1)
    private val berlin = DayNight.Place(52.5, 13.4)

    private fun snapshot(vararg mm: Double?, ageMs: Long = 0L) = WeatherKeeper.Snapshot(
        PointForecast(
            current = null, hourly = emptyList(), daily = emptyList(),
            minutely = mm.mapIndexed { i, rain -> MinutelyWeather(now.plusMinutes(15L * (i + 1)).toString(), rain, null, null) },
            utcOffsetSeconds = 0,
        ),
        fetchedAtMs = wall - ageMs,
    )

    private fun outlook(s: WeatherKeeper.Snapshot?, place: DayNight.Place? = bogota) = InfoRing.rainOutlook(s, wall, 0L, place)

    @Test
    fun `rain to come says its minutes, round and with a tilde where the quarters are only an estimate`() {
        val s = snapshot(0.0, 0.0, 0.4, 0.8, 9.0)
        assertEquals("~30", outlook(s)!!.startsIn)
        assertEquals("30", outlook(s, berlin)!!.startsIn)
        assertFalse(outlook(s)!!.falling)
        assertEquals("the next hour only", listOf(0.0, 0.0, 0.4, 0.8), outlook(s)!!.quarters)
    }

    @Test
    fun `rain that falls now, and a dry hour, start nothing`() {
        assertTrue(outlook(snapshot(0.5, 0.5, 0.0, 0.0))!!.let { it.falling && it.startsIn == null })
        assertTrue(outlook(snapshot(0.0, null, 0.0, 0.0))!!.let { !it.falling && it.startsIn == null })
    }

    @Test
    fun `with no forecast, one too old or one with no quarters there is no outlook`() {
        assertNull(outlook(null))
        assertNull(outlook(snapshot(0.5, ageMs = WeatherKeeper.USABLE_MS + 1)))
        assertNull(outlook(snapshot()))
    }
}
