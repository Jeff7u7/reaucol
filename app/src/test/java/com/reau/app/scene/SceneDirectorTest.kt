package com.reau.app.scene

import com.reau.app.dash.CallCard
import com.reau.app.dash.CallCards
import com.reau.app.dash.CallNotice
import com.reau.app.dash.CallPhase
import com.reau.app.dash.CallWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** When each full screen shows ([SceneDirector]): the map comes first, each screen ends by itself, and a press takes a notice away. */
class SceneDirectorTest {
    private val hello = Scene.Welcome("Buenas tardes", "Sin lluvia en la próxima hora", "Celular al 80%")
    private val coming = Scene.Rain("Lluvia en ~20 min", "Lluvia ligera", listOf(0.0, 0.3, 0.5, 0.2), "ahora", "1 h")
    private val words = CallWords("Atender", "Rechazar", { "En llamada $it" }, "Colgar", "Llamando…", { "Finalizada · $it" }, "Llamada perdida", "Llamada entrante")
    private val afterWelcome = SceneDirector.WELCOME_MS + 1_000

    private fun call(phase: CallPhase, byJoystick: Boolean = true) = CallCards.notice(CallCard(phase, "Ana"), words, byJoystick)

    @Suppress("LongParameterList") // what a look is made of, each with its usual value
    private fun SceneDirector.at(
        ms: Long, video: Boolean = false, music: Scene.Music? = null, on: Boolean = true, streaming: Boolean = true, route: Boolean = false, maneuverM: Int = -1, call: CallNotice? = null, rain: Scene.Rain? = null,
    ): Scene? = scene(SceneDirector.Look(ms, on, streaming, route, maneuverM, call, "Llamada entrante", { hello }, { rain }, video, music))

    @Test
    fun `the welcome shows once, for its six seconds from the first picture the dash takes`() {
        val d = SceneDirector()
        assertNull("no dash yet", d.at(0, streaming = false))
        assertEquals(hello, d.at(10_000))
        assertEquals(hello, d.at(10_000 + SceneDirector.WELCOME_MS - 1))
        assertNull(d.at(10_000 + SceneDirector.WELCOME_MS))
        assertNull("the dash dropped and came back: not again", d.at(60_000))
    }

    @Test
    fun `with the switch off nothing shows`() {
        assertNull(SceneDirector().at(0, on = false, call = call(CallPhase.RINGING), rain = coming))
    }

    @Test
    fun `a ringing call takes the whole screen only with no route`() {
        val d = SceneDirector()
        val shown = d.at(0, call = call(CallPhase.RINGING)) as Scene.Call
        assertEquals("Ana", shown.name)
        assertEquals("Llamada entrante", shown.status)
        assertEquals("Atender" to "Rechazar", shown.answer to shown.decline)
        assertNull("the map is never covered by a call, however far the maneuver", d.at(100, route = true, maneuverM = 50_000, call = call(CallPhase.RINGING)))
    }

    @Test
    fun `once answered, over or missed, the call leaves the screen to the small card`() {
        for (phase in listOf(CallPhase.IN_CALL, CallPhase.ENDED, CallPhase.MISSED)) assertNull("$phase", SceneDirector().at(0, call = call(phase)).takeIf { it is Scene.Call })
        val dialing = SceneDirector().at(0, call = call(CallPhase.DIALING)) as Scene.Call
        assertTrue(dialing.dialing)
        assertEquals("Llamando…", dialing.status)
    }

    @Test
    fun `a call the joystick cannot act on offers no buttons`() {
        val shown = SceneDirector().at(0, call = call(CallPhase.RINGING, byJoystick = false)) as Scene.Call
        assertNull(shown.answer)
        assertNull(shown.decline)
        assertEquals("Llamada entrante", shown.status)
    }

    @Test
    fun `the battery's and the lock's pills are no calls`() {
        assertNull(SceneDirector.callOf(CallCards.batteryNotice("15 %", "x"), ""))
        assertNull(SceneDirector.callOf(CallCards.lockNotice("x", "y"), ""))
    }

    @Test
    fun `the rain shows for its eight seconds and not again for half an hour`() {
        val d = SceneDirector()
        d.at(0)
        assertEquals(coming, d.at(afterWelcome, rain = coming))
        assertEquals("it stays even if the forecast changes", coming, d.at(afterWelcome + SceneDirector.RAIN_MS - 1))
        assertNull(d.at(afterWelcome + SceneDirector.RAIN_MS, rain = coming))
        assertNull(d.at(afterWelcome + SceneDirector.RAIN_AGAIN_MS - 1, rain = coming))
        assertNotNull(d.at(afterWelcome + SceneDirector.RAIN_AGAIN_MS, rain = coming))
    }

    @Test
    fun `with a route the rain waits for a clear kilometre, and gives the map back the moment there is none`() {
        val d = SceneDirector()
        d.at(0)
        assertNull("the maneuver is near", d.at(afterWelcome, route = true, maneuverM = 999, rain = coming))
        assertNull("the distance is not known", d.at(afterWelcome, route = true, maneuverM = -1, rain = coming))
        assertEquals(coming, d.at(afterWelcome, route = true, maneuverM = 1_000, rain = coming))
        assertNull(d.at(afterWelcome + 1_000, route = true, maneuverM = 990, rain = coming))
    }

    @Test
    fun `a route begun during the welcome takes it away`() {
        val d = SceneDirector()
        assertEquals(hello, d.at(0))
        assertNull(d.at(500, route = true, maneuverM = 5_000))
    }

    @Test
    fun `a press takes the welcome or the rain away at once, and a call not`() {
        val d = SceneDirector()
        d.at(0)
        d.dismiss()
        assertNull(d.at(100))
        assertEquals(coming, d.at(200, rain = coming))
        d.dismiss()
        assertNull(d.at(300, rain = coming))
        assertNotNull(d.at(400, call = call(CallPhase.RINGING)))
        d.dismiss()
        assertNotNull(d.at(500, call = call(CallPhase.RINGING)))
    }

    private val first = Scene.Music("Uno", "Ana", MusicStyle.COVER, null, null)
    private val second = first.copy(song = "Dos")

    @Test
    fun `the phone's video shows only while the bike stands still, and the song takes its place when it moves`() {
        val d = SceneDirector()
        d.at(0)
        assertEquals(first, d.at(afterWelcome, music = first))
        val later = afterWelcome + 60_000
        assertNull(d.at(later, music = first))
        assertEquals(Scene.Video, d.at(later + 250, video = true, music = first))
        assertEquals(Scene.Video, d.at(later + 600_000, video = true, music = first))
        assertEquals("the bike moves", first, d.at(later + 600_250, music = first))
        assertEquals(first, d.at(later + 600_250 + SceneDirector.MUSIC_MS - 1, music = first))
        assertNull(d.at(later + 600_250 + SceneDirector.MUSIC_MS, music = first))
    }

    @Test
    fun `a route or a call keeps the video away, standing still or not`() {
        val d = SceneDirector()
        d.at(0)
        assertNull(d.at(afterWelcome, video = true, route = true, maneuverM = 5_000))
        assertNull(d.at(afterWelcome, video = true, route = true, maneuverM = 50))
        assertTrue(d.at(afterWelcome, video = true, call = call(CallPhase.RINGING)) is Scene.Call)
        assertEquals(Scene.Video, d.at(afterWelcome, video = true))
    }

    @Test
    fun `a press takes the video away until the next stop`() {
        val d = SceneDirector()
        d.at(0)
        assertEquals(Scene.Video, d.at(afterWelcome, video = true))
        d.dismiss()
        assertNull(d.at(afterWelcome + 250, video = true))
        assertNull(d.at(afterWelcome + 9_000, video = true))
        assertNull(d.at(afterWelcome + 9_250))
        assertEquals(Scene.Video, d.at(afterWelcome + 20_000, video = true))
    }

    @Test
    fun `the song shows for eight seconds when it changes, and with a route only on a clear road`() {
        val d = SceneDirector()
        d.at(0)
        assertEquals(first, d.at(afterWelcome, music = first))
        assertNull(d.at(afterWelcome + SceneDirector.MUSIC_MS, music = first))
        assertNull("a maneuver is near", d.at(afterWelcome + 20_000, music = second, route = true, maneuverM = 300))
        assertEquals(second, d.at(afterWelcome + 21_000, music = second, route = true, maneuverM = 3_000))
        d.dismiss()
        assertNull(d.at(afterWelcome + 21_250, music = second))
    }

    @Test
    fun `the song asked for from the phone stays until a press, and still gives way to a near maneuver`() {
        val d = SceneDirector()
        d.at(0)
        d.at(afterWelcome, music = first)
        val later = afterWelcome + 60_000
        assertNull(d.at(later, music = first))
        d.pinSong()
        assertEquals(first, d.at(later + 250, music = first))
        assertEquals(first, d.at(later + 600_000, music = first))
        assertNull("the map first", d.at(later + 600_250, music = first, route = true, maneuverM = 400))
        assertEquals(first, d.at(later + 600_500, music = first))
        d.dismiss()
        assertNull(d.at(later + 600_750, music = first))
    }
}
