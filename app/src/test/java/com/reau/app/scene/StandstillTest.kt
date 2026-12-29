package com.reau.app.scene

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The phone's video needs a sure standstill ([Standstill]): five seconds of it, and any doubt is moving. */
class StandstillTest {
    private val still = Standstill()

    @Test
    fun `it takes five seconds of still readings`() {
        assertFalse(still.see(0, 0f))
        assertFalse(still.see(4_999, 0.4f))
        assertTrue(still.see(5_000, 0.4f))
    }

    @Test
    fun `the first moving reading ends it at once, and the five seconds start again`() {
        still.see(0, 0f)
        assertTrue(still.see(6_000, 0f))
        assertFalse(still.see(6_250, 1.1f))
        assertFalse(still.see(6_500, 0f))
        assertFalse(still.see(11_499, 0f))
        assertTrue(still.see(11_500, 0f))
    }

    @Test
    fun `no speed is moving, never still`() {
        still.see(0, 0f)
        assertFalse(still.see(9_000, null))
        assertFalse(still.see(9_250, 0f))
        assertFalse(still.see(60_000, Float.NaN))
    }
}
