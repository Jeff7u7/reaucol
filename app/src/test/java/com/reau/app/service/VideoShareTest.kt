package com.reau.app.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The phone's screen for the dash ([VideoShare]): the 16:9 in the middle of a phone on its side fills the glass, and nothing but the standstill lets it on. */
class VideoShareTest {
    @Test
    fun `the capture has the shape of the phone on its side, however it is held`() {
        assertEquals(640, VideoShare.widthFor(1440, 3120))
        assertEquals(640, VideoShare.widthFor(3120, 1440))
        assertEquals("a tablet is never narrower than the dash", 526, VideoShare.widthFor(1600, 1200))
    }

    @Test
    fun `a full screen video on a long phone is cut to its own 16 by 9`() {
        assertEquals(57..582, VideoShare.middle(640, 296))
        assertEquals(0 until 400, VideoShare.middle(400, 296))
    }

    @Test
    fun `the only way to the dash asks for the bike standing still`() {
        val sides = File("src/main/java/com/reau/app/service/LiveSides.kt").readText()
        assertTrue(sides.contains("video = sharing && still,"))
        assertTrue(sides.contains("val still = standstill.see(nowMs, if (sharing) GpsWatch.speed(com.reau.app.scene.Standstill.FRESH_MS) else null)"))
        assertEquals("one place reads the phone's pictures", 1, Regex("VideoShare\\.frame\\(").findAll(sides).count())
        assertTrue(sides.contains("if (video) runCatching { VideoShare.frame() }"))
    }
}
