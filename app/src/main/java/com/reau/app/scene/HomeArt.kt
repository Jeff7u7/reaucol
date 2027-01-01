package com.reau.app.scene

import com.reau.app.scene.SceneArt.ASH
import com.reau.app.scene.SceneArt.BONE
import com.reau.app.scene.SceneArt.MID
import com.reau.app.scene.SceneArt.WINE
import com.reau.app.scene.SceneArt.words

/** The drawings of REau's menu on the dash ([DashHome]): one large item at a time, so that it is read at a glance, under the same rules of the glass as [SceneArt]. */
internal object HomeArt {
    fun menu(s: Scene.Menu): List<Mark> = buildList {
        // On the side of the joystick that brings each one.
        neighbour(MID - ASIDE, s.item.previous())
        neighbour(MID + ASIDE, s.item.next())
        add(Mark.Disc(MID, MAIN_Y, 52f, WINE))
        add(Mark.Glyph(glyphOf(s.item), MID - 29f, MAIN_Y - 29f, 58f, BONE))
        add(words(s.label, MID, 184f, 38f, 236f, BONE, bold = true))
        if (s.line.isNotBlank()) add(words(s.line, MID, 213f, 22f, 226f, ASH))
        HomeItem.entries.forEachIndexed { i, item ->
            val x = MID + (i - (HomeItem.entries.size - 1) / 2f) * DOT_GAP
            add(Mark.Disc(x, 242f, if (item == s.item) 6f else 4f, if (item == s.item) BONE else PLATE_EDGE))
        }
    }

    fun note(s: Scene.Note): List<Mark> = buildList {
        add(Mark.Glyph(glyphOf(s.item), MID - 26f, 24f, 52f, if (s.item == HomeItem.WEATHER) SceneArt.RAIN else WINE))
        add(words(s.title, MID, 118f, 40f, 340f, BONE, bold = true))
        if (s.line.isNotBlank()) add(words(s.line, MID, 149f, 24f, 340f, ASH))
    }

    private fun MutableList<Mark>.neighbour(x: Float, item: HomeItem) {
        add(Mark.Disc(x, ASIDE_Y, 31f, PLATE))
        add(Mark.Glyph(glyphOf(item), x - 16f, ASIDE_Y - 16f, 32f, ASH))
    }

    /** Drawn for REau on the 24-unit grid. */
    private fun glyphOf(item: HomeItem): String = when (item) {
        HomeItem.MAP -> "M12 2L20 21L12 17L4 21Z"
        HomeItem.MUSIC -> "M9 5L20 3L20 6.4L11.4 8L11.4 17C11.4 19.3 9.4 21 7.2 21C5 21 3 19.3 3 17C3 14.7 5 13 7.2 13C7.9 13 8.5 13.1 9 13.4Z"
        HomeItem.WEATHER -> "M7 19C4.2 19 2 16.8 2 14C2 11.4 4 9.3 6.5 9C7.4 6.6 9.7 5 12.3 5C15.7 5 18.5 7.6 18.9 10.9 " +
            "C20.7 11.3 22 12.9 22 14.8C22 17.1 20.1 19 17.8 19Z"
        HomeItem.VIDEO -> "M3 5L21 5L21 19L3 19Z M10 8L10 16L16 12Z"
        HomeItem.APPS -> "M4 4L10 4L10 10L4 10Z M14 4L20 4L20 10L14 10Z M4 14L10 14L10 20L4 20Z M14 14L20 14L20 20L14 20Z"
    }

    private const val PLATE = 0xFF23272C.toInt()
    private const val PLATE_EDGE = 0xFF5A5F66.toInt()
    private const val MAIN_Y = 90f
    private const val ASIDE = 122f
    private const val ASIDE_Y = 106f
    private const val DOT_GAP = 20f
}
