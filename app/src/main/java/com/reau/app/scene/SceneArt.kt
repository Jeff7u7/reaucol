package com.reau.app.scene

import com.reau.app.video.DashGlass
import com.reau.app.weather.InfoRing

/** One thing to draw, in the pixels of the dash's 526×300 frame. Plain shapes in plain colours: the dash gets them as H.264 at a few frames a second. */
sealed interface Mark {
    data class Disc(val x: Float, val y: Float, val r: Float, val color: Int) : Mark

    data class Ring(val x: Float, val y: Float, val r: Float, val width: Float, val color: Int) : Mark

    /** A piece of a circle's outline, from [start] degrees (0 at three o'clock, clockwise) for [sweep]. */
    data class Arc(val x: Float, val y: Float, val r: Float, val width: Float, val start: Float, val sweep: Float, val color: Int) : Mark

    data class Bar(val left: Float, val top: Float, val right: Float, val bottom: Float, val radius: Float, val color: Int) : Mark

    /** A drawing of the 24-unit grid ([path], in SVG's letters) in a box of [size] with its corner at ([x], [y]). */
    data class Glyph(val path: String, val x: Float, val y: Float, val size: Float, val color: Int) : Mark

    /**
     * Words centred across on [x], their baseline at [y]. They are drawn at [size] when they fit [maxW]; the drawer shrinks them down to [minSize] and then cuts them
     * with an ellipsis ([SceneText.fit]).
     */
    data class Words(
        val text: String, val x: Float, val y: Float, val size: Float, val minSize: Float, val maxW: Float, val color: Int, val bold: Boolean,
    ) : Mark
}

/** The song's picture ([cover]; null: a plain plate) cut to fill the box, darkened by [shade] (0 to 1) so that words can go over it. */
data class Picture(val cover: Cover?, val left: Float, val top: Float, val right: Float, val bottom: Float, val radius: Float, val shade: Float) : Mark

/** The letters [Mark.Words] end up with. */
internal object SceneText {
    data class Fit(val text: String, val size: Float)

    /** [widthOf] gives the width of a text at a size. Never cuts an emoji in two. */
    fun fit(words: Mark.Words, widthOf: (text: String, size: Float) -> Float): Fit {
        val size = generateSequence(words.size) { it - 1f }.takeWhile { it >= words.minSize }.firstOrNull { widthOf(words.text, it) <= words.maxW }
        if (size != null) return Fit(words.text, size)
        val cut = (words.text.length downTo 1).filterNot { words.text[it - 1].isHighSurrogate() }
            .map { words.text.substring(0, it).trimEnd() + ELLIPSIS }
            .firstOrNull { widthOf(it, words.minSize) <= words.maxW } ?: ELLIPSIS
        return Fit(cut, words.minSize)
    }

    private const val ELLIPSIS = "…"
}

/**
 * The drawing of each [Scene], as a list of [Mark]s: the background first, then from back to front. No Android class: the same list is drawn on the phone's canvas
 * ([com.reau.app.video.SceneInk]) and written as an SVG by the tests, so a design is looked at without a phone or the bike.
 *
 * The glass is round and cuts the frame's two top corners ([DashGlass]); the dash may draw its own maneuver bubble over the bottom left ([com.reau.app.video.DashMask]).
 * Nothing that has to be read goes in either place; SceneArtTest measures it.
 */
object SceneArt {
    const val NIGHT = 0xFF0C0E11.toInt()
    const val BONE = 0xFFF4F0E8.toInt()
    const val ASH = 0xFFB3B0A9.toInt()
    const val WINE = 0xFFC8324F.toInt()
    const val WINE_DEEP = 0xFF4A1220.toInt()
    const val GO = 0xFF3FB873.toInt()
    const val STOP = 0xFFE2553F.toInt()
    const val RAIN = 0xFF6DB6EA.toInt()
    const val RAIN_DEEP = 0xFF20394C.toInt()

    internal const val MID = DashGlass.CENTER_X.toFloat()

    fun of(scene: Scene): List<Mark> = when (scene) {
        is Scene.Welcome -> welcome(scene)
        is Scene.Call -> call(scene)
        is Scene.Rain -> rain(scene)
        is Scene.Music -> MusicArt.music(scene)
        Scene.Video -> emptyList()
        is Scene.Menu -> HomeArt.menu(scene)
        is Scene.Note -> HomeArt.note(scene)
        is Scene.Listening -> MusicArt.listening(scene)
    }

    @Suppress("LongParameterList") // the text, its place, its room and its look
    internal fun words(text: String, x: Float, y: Float, size: Float, maxW: Float, color: Int, bold: Boolean = false): Mark.Words =
        Mark.Words(text, x, y, size, size * SMALLEST, maxW, color, bold)

    /** The wine line follows the edge of the glass, as a horizon over the road. */
    private fun welcome(s: Scene.Welcome): List<Mark> = buildList {
        val rim = DashGlass.RADIUS - RIM_IN
        add(Mark.Arc(MID, DashGlass.CENTER_Y.toFloat(), rim, 10f, 205f, 130f, WINE_DEEP))
        add(Mark.Arc(MID, DashGlass.CENTER_Y.toFloat(), rim, 10f, 205f, 65f, WINE))
        add(words(s.greeting, MID, 118f, 46f, 360f, BONE, bold = true))
        add(words(s.sky, MID, 154f, 25f, 340f, BONE))
        s.battery?.let { add(words(it, MID, 200f, 21f, 226f, ASH)) }
    }

    private fun call(s: Scene.Call): List<Mark> = buildList {
        add(Mark.Disc(MID, FACE_Y, 44f, WINE_DEEP))
        add(Mark.Ring(MID, FACE_Y, 47f, 5f, GO))
        val letter = initialOf(s.name)
        if (letter != null) add(words(letter, MID, FACE_Y + 17f, 48f, 80f, BONE, bold = true))
        else add(Mark.Glyph(HANDSET, MID - 22f, FACE_Y - 22f, 44f, BONE))
        add(words(s.name, MID, 186f, 34f, 236f, BONE, bold = true))
        if (s.status.isNotBlank()) add(words(s.status, MID, 217f, 22f, 226f, ASH))
        // On the side of the joystick that does it.
        s.answer?.let { side(LEFT_X, it, GO, HANDSET, pointsLeft = true) }
        s.decline?.let { side(DashGlass.FRAME_W - LEFT_X, it, STOP, HANG_UP, pointsLeft = false) }
    }

    private fun MutableList<Mark>.side(x: Float, word: String, color: Int, glyph: String, pointsLeft: Boolean) {
        add(Mark.Disc(x, SIDE_Y, 27f, color))
        add(Mark.Glyph(glyph, x - 15f, SIDE_Y - 15f, 30f, NIGHT))
        add(Mark.Glyph(if (pointsLeft) POINTS_LEFT else POINTS_RIGHT, if (pointsLeft) x - 47f else x + 27f, SIDE_Y - 10f, 20f, color))
        add(words(word, x, SIDE_Y + 49f, 20f, 112f, BONE))
    }

    private fun rain(s: Scene.Rain): List<Mark> = buildList {
        add(Mark.Glyph(DROP, MID - 22f, 24f, 44f, RAIN))
        add(words(s.title, MID, 116f, 38f, 350f, BONE, bold = true))
        add(words(s.strength, MID, 147f, 23f, 340f, ASH))
        val shown = s.quarters.take(QUARTERS)
        shown.forEachIndexed { i, mm ->
            val left = BARS_LEFT + i * (BAR_W + BAR_GAP)
            add(Mark.Bar(left, BARS_BOTTOM - BAR_MAX_H, left + BAR_W, BARS_BOTTOM, 5f, RAIN_DEEP))
            val high = barHeight(mm)
            if (high > 0f) add(Mark.Bar(left, BARS_BOTTOM - high, left + BAR_W, BARS_BOTTOM, 5f, RAIN))
        }
        if (shown.isNotEmpty()) {
            add(words(s.now, BARS_LEFT + BAR_W / 2, 254f, 18f, 58f, ASH))
            add(words(s.later, BARS_LEFT + (QUARTERS - 1) * (BAR_W + BAR_GAP) + BAR_W / 2, 254f, 18f, 58f, ASH))
        }
    }

    /** The height of the bar of a quarter with [mm]: none when dry, a visible stub for a drizzle, full from heavy rain on ([InfoRing.HEAVY_MM_PER_HOUR]). */
    internal fun barHeight(mm: Double): Float {
        if (mm < InfoRing.WET_MM_PER_QUARTER) return 0f
        val share = (mm * QUARTERS / InfoRing.HEAVY_MM_PER_HOUR).coerceAtMost(1.0).toFloat()
        return BAR_MIN_H + (BAR_MAX_H - BAR_MIN_H) * share
    }

    /** How many quarters of an hour are drawn: the next hour. */
    const val QUARTERS = 4

    private const val SMALLEST = 0.7f
    internal const val RIM_IN = 18f
    private const val FACE_Y = 88f
    private const val LEFT_X = 124f
    private const val SIDE_Y = 100f
    private const val BAR_W = 46f
    private const val BAR_GAP = 10f
    private const val BAR_MAX_H = 62f
    private const val BAR_MIN_H = 10f
    private const val BARS_BOTTOM = 230f
    private const val BARS_LEFT = MID - (QUARTERS * BAR_W + (QUARTERS - 1) * BAR_GAP) / 2

    /** Material's handset (Apache-2.0, as the call card's), and the same one hung up. */
    private const val HANDSET =
        "M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20" +
            "c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"
    private const val HANG_UP = "M2 15C2 9.5 22 9.5 22 15L22 16.5L16.5 16.5L16.5 13.6C14 12.8 10 12.8 7.5 13.6L7.5 16.5L2 16.5Z"
    private const val POINTS_LEFT = "M17 4L6 12L17 20Z"
    private const val POINTS_RIGHT = "M7 4L18 12L7 20Z"
    internal const val DROP = "M12 2C12 2 5 10.5 5 15C5 19 8.1 22 12 22C15.9 22 19 19 19 15C19 10.5 12 2 12 2Z"
}
