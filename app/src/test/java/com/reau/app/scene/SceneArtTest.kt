package com.reau.app.scene

import com.reau.app.video.DashGlass
import com.reau.app.video.DashMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.sqrt

/**
 * The drawings of the full screens ([SceneArt]) on the dash's round glass: everything that is read is inside it, clear of the dash's own maneuver bubble, in letters big
 * enough and with contrast enough. It also writes each screen as an SVG in `build/scenes`, to look at the design with no phone (the CI keeps them).
 */
class SceneArtTest {
    private val scenes: Map<String, Scene> = mapOf(
        "bienvenida" to Scene.Welcome("Buenas tardes", "Sin lluvia en la próxima hora", "Celular al 80%"),
        "llamada" to Scene.Call("Camila", "Llamada entrante", dialing = false, answer = "Atender", decline = "Rechazar"),
        "llamada-sin-joystick" to Scene.Call("+57 300 000 0000", "Llamada entrante", dialing = false, answer = null, decline = null),
        "llamada-nombre-largo" to Scene.Call("Maria Eduarda da Silva Santos", "Llamando…", dialing = true, answer = null, decline = null),
        "musica-caratula" to Scene.Music("Noche en la vía", "Los Nocturnos", MusicStyle.COVER, 0.4f, null),
        "musica-letra" to Scene.Music("Noche en la vía", "Los Nocturnos", MusicStyle.WORDS, 0.4f, null),
        "musica-completa" to Scene.Music("Noche en la vía", "Los Nocturnos", MusicStyle.WHOLE, 0.4f, null),
        "musica-sin-datos" to Scene.Music("Una canción con un nombre larguísimo (versión en vivo)", "", MusicStyle.COVER, null, null),
        "menu-mapa" to Scene.Menu(HomeItem.MAP, "Mapa", "Google Maps o Waze"),
        "menu-musica" to Scene.Menu(HomeItem.MUSIC, "Música", "Una canción con un nombre larguísimo (versión en vivo)"),
        "menu-clima" to Scene.Menu(HomeItem.WEATHER, "Clima", "Sin lluvia por ahora"),
        "menu-video" to Scene.Menu(HomeItem.VIDEO, "Video", "Préndelo en el celular"),
        "menu-apps" to Scene.Menu(HomeItem.APPS, "Más apps", "Android Auto"),
        "nota-clima" to Scene.Note(HomeItem.WEATHER, "24 °C", "Sin lluvia en la próxima hora"),
        "nota-musica" to Scene.Note(HomeItem.MUSIC, "Nada suena", "Oprime el centro para oír"),
        "voz" to Scene.Listening("Te escucho", "“Pon rock en español”", null),
        "lluvia" to Scene.Rain("Lluvia en ~20 min", "Lluvia moderada", listOf(0.0, 0.3, 1.4, 2.4), "ahora", "1 h"),
    )

    private class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val corners get() = listOf(left to top, right to top, left to bottom, right to bottom)
    }

    /** The most room a mark can take: a text may fill all its width. The rim's arcs are ornament, on the edge on purpose. */
    private fun boxOf(mark: Mark): Box? = when (mark) {
        is Mark.Arc -> null
        // The whole glass is the picture's on purpose; a smaller one is measured as anything else.
        is Picture -> Box(mark.left, mark.top, mark.right, mark.bottom).takeIf { mark.right - mark.left < DashGlass.FRAME_W }
        is Mark.Disc -> round(mark.x, mark.y, mark.r)
        is Mark.Ring -> round(mark.x, mark.y, mark.r + mark.width / 2)
        is Mark.Bar -> Box(mark.left, mark.top, mark.right, mark.bottom)
        is Mark.Glyph -> Box(mark.x, mark.y, mark.x + mark.size, mark.y + mark.size)
        is Mark.Words -> Box(mark.x - mark.maxW / 2, mark.y - mark.size * 0.75f, mark.x + mark.maxW / 2, mark.y + mark.size * 0.22f)
    }

    /** The square inside the circle: its corners are on the outline. */
    private fun round(x: Float, y: Float, r: Float) = (r / sqrt(2f)).let { Box(x - it, y - it, x + it, y + it) }

    private fun each(check: (String, Mark, Box) -> Unit) =
        scenes.forEach { (name, scene) -> SceneArt.of(scene).forEach { mark -> boxOf(mark)?.let { check("$name: $mark", mark, it) } } }

    @Test
    fun `everything that is read is on the glass, at least 4 px from its edge`() = each { what, _, box ->
        for ((x, y) in box.corners) {
            val dx = x - DashGlass.CENTER_X
            val dy = y - DashGlass.CENTER_Y
            assertTrue("$what at ($x, $y)", sqrt(dx * dx + dy * dy) <= DashGlass.RADIUS - 4 && y <= DashGlass.FRAME_H - 4)
        }
    }

    @Test
    fun `nothing goes under the dash's own maneuver bubble`() = each { what, _, box ->
        val nearX = DashMask.BUBBLE_X.coerceIn(box.left, box.right) - DashMask.BUBBLE_X
        val nearY = DashMask.BUBBLE_Y.coerceIn(box.top, box.bottom) - DashMask.BUBBLE_Y
        assertTrue(what, sqrt(nearX * nearX + nearY * nearY) >= DashMask.BUBBLE_R)
    }

    @Test
    fun `no letters are drawn under 18 px, and the main line is at least 34`() {
        for ((name, scene) in scenes) {
            val texts = SceneArt.of(scene).filterIsInstance<Mark.Words>()
            assertTrue(name, texts.all { it.size >= 18f })
            assertTrue(name, texts.maxOf { it.size } >= 34f)
        }
    }

    @Test
    fun `the words have a contrast of at least 7 to 1 with the background`() {
        fun light(color: Int): Double {
            fun part(shift: Int): Double = ((color shr shift and 0xFF) / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
            return 0.2126 * part(16) + 0.7152 * part(8) + 0.0722 * part(0)
        }
        for (color in listOf(SceneArt.BONE, SceneArt.ASH)) assertTrue((light(color) + 0.05) / (light(SceneArt.NIGHT) + 0.05) >= 7.0)
    }

    @Test
    fun `the answer is on the side of the joystick that answers`() {
        val marks = SceneArt.of(scenes.getValue("llamada"))
        fun x(word: String) = marks.filterIsInstance<Mark.Words>().first { it.text == word }.x
        assertTrue(x("Atender") < DashGlass.CENTER_X && x("Rechazar") > DashGlass.CENTER_X)
        assertEquals(SceneArt.GO, marks.filterIsInstance<Mark.Disc>().first { it.x == x("Atender") }.color)
    }

    @Test
    fun `a dry quarter has no bar, a drizzle a stub and heavy rain the whole of it`() {
        assertEquals(0f, SceneArt.barHeight(0.05), 0f)
        assertTrue(SceneArt.barHeight(0.1) > 10f)
        assertEquals(SceneArt.barHeight(1.9), SceneArt.barHeight(20.0), 0.01f)
    }

    @Test
    fun `a name too long is shrunk and then cut, never through an emoji`() {
        val words = Mark.Words("Ana", 0f, 0f, 34f, 24f, 100f, 0, bold = true)
        val width = { text: String, size: Float -> text.length * size / 2 }
        assertEquals(SceneText.Fit("Ana", 34f), SceneText.fit(words, width))
        assertEquals(SceneText.Fit("Camilita", 25f), SceneText.fit(words.copy(text = "Camilita"), width))
        val cut = SceneText.fit(words.copy(text = "Valeria🏍🏍🏍"), width)
        assertTrue(cut.text, cut.text.endsWith("…") && !cut.text.dropLast(1).last().isHighSurrogate())
    }

    @Test
    fun `the circle has the first letter of the name, and none for a name without letters`() {
        assertEquals("C", initialOf("camila"))
        assertEquals("5", initialOf("+57 300"))
        assertNull(initialOf("🏍"))
        assertNull(initialOf(""))
    }

    @Test
    fun `the greeting follows the hour`() {
        assertEquals(listOf(DayPart.EVENING, DayPart.MORNING, DayPart.AFTERNOON, DayPart.EVENING), listOf(4, 5, 12, 18).map(DayPart::at))
    }

    @Test
    fun `each screen is written as a picture to look at`() {
        val folder = File("build/scenes").apply { mkdirs() }
        for ((name, scene) in scenes) File(folder, "$name.svg").writeText(SceneSvg.of(SceneArt.of(scene)))
        assertEquals(scenes.size, folder.listFiles { f -> f.extension == "svg" && f.nameWithoutExtension in scenes }!!.size)
    }
}
