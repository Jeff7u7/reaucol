package com.reau.app.scene

import com.reau.app.scene.SceneArt.ASH
import com.reau.app.scene.SceneArt.BONE
import com.reau.app.scene.SceneArt.MID
import com.reau.app.scene.SceneArt.WINE
import com.reau.app.scene.SceneArt.words
import com.reau.app.video.DashGlass

/** The drawings of the song's screen, in each [MusicStyle], and of the one that says REau is listening: under the same rules of the glass as [SceneArt]. */
internal object MusicArt {
    fun music(s: Scene.Music): List<Mark> = when (s.style) {
        MusicStyle.COVER -> buildList {
            add(Picture(s.cover, MID - 62f, 26f, MID + 62f, 150f, 12f, 0f))
            add(words(s.song, MID, 190f, 34f, 232f, BONE, bold = true))
            if (s.artist.isNotBlank()) add(words(s.artist, MID, 219f, 21f, 226f, ASH))
            s.progress?.let { line(it, s.accent) }
        }
        MusicStyle.WORDS -> buildList {
            s.progress?.let { rim(it, s.accent) }
            add(words(s.song, MID, 126f, 44f, 340f, BONE, bold = true))
            if (s.artist.isNotBlank()) add(words(s.artist, MID, 159f, 25f, 300f, ASH))
        }
        MusicStyle.WHOLE -> buildList {
            add(Picture(s.cover, 0f, 0f, DashGlass.FRAME_W.toFloat(), DashGlass.FRAME_H.toFloat(), 0f, WHOLE_SHADE))
            add(words(s.song, MID, 190f, 36f, 232f, BONE, bold = true))
            if (s.artist.isNotBlank()) add(words(s.artist, MID, 220f, 22f, 226f, BONE))
            s.progress?.let { line(it, s.accent) }
        }
    }

    /** The song's progress as a line under the words, clear of the dash's bubble. */
    private fun MutableList<Mark>.line(progress: Float, color: Int) {
        val left = MID - LINE_HALF
        add(Mark.Bar(left, 240f, MID + LINE_HALF, 246f, 3f, TRACK))
        val end = left + 2 * LINE_HALF * progress.coerceIn(0f, 1f)
        if (end - left >= 6f) add(Mark.Bar(left, 240f, end, 246f, 3f, color))
    }

    /** The same progress along the edge of the glass. */
    private fun MutableList<Mark>.rim(progress: Float, color: Int) {
        val r = DashGlass.RADIUS - SceneArt.RIM_IN
        add(Mark.Arc(MID, DashGlass.CENTER_Y.toFloat(), r, 10f, 205f, 130f, TRACK))
        val sweep = 130f * progress.coerceIn(0f, 1f)
        if (sweep >= 1f) add(Mark.Arc(MID, DashGlass.CENTER_Y.toFloat(), r, 10f, 205f, sweep, color))
    }

    fun listening(s: Scene.Listening): List<Mark> = buildList {
        add(Mark.Disc(MID, 82f, 40f, WINE))
        add(Mark.Glyph(MICROPHONE, MID - 24f, 58f, 48f, BONE))
        add(words(s.heard ?: s.prompt, MID, 174f, 34f, 250f, BONE, bold = true))
        add(words(s.example, MID, 208f, 20f, 226f, ASH))
    }

    private const val MICROPHONE = "M12 2C10.3 2 9 3.3 9 5L9 11C9 12.7 10.3 14 12 14C13.7 14 15 12.7 15 11L15 5C15 3.3 13.7 2 12 2Z " +
        "M5.5 11L7.3 11C7.3 13.6 9.4 15.7 12 15.7C14.6 15.7 16.7 13.6 16.7 11 " +
        "L18.5 11C18.5 14.3 16.1 17 12.9 17.4L12.9 21L11.1 21L11.1 17.4C7.9 17 5.5 14.3 5.5 11Z"
    private const val TRACK = 0xFF3A3D42.toInt()
    private const val WHOLE_SHADE = 0.62f
    private const val LINE_HALF = 108f
}
