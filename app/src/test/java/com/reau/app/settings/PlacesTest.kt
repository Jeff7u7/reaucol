package com.reau.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** The places one tap away ([Places]): the last ones first, none twice, and home and work only on their own buttons. */
class PlacesTest {
    private val places = Places(home = "Calle 1", work = "Carrera 2")

    @Test
    fun `the last places are four, the newest first and none twice`() {
        val now = listOf("A", "B", "C", "D", "E", "b").fold(places) { all, one -> all.went(one) }
        assertEquals(listOf("b", "E", "D", "C"), now.recent)
    }

    @Test
    fun `home, work and nothing typed are not last places`() {
        for (one in listOf("calle 1", " Carrera 2 ", "  ")) assertSame(places, places.went(one))
    }
}
