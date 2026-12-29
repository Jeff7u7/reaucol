package com.reau.app.scene

import com.reau.app.video.DashGlass
import com.reau.app.video.DashMask
import java.awt.Font
import java.awt.font.FontRenderContext
import kotlin.math.cos
import kotlin.math.sin

/** A drawing of [SceneArt] as an SVG, cut by the round glass, with the place of the dash's own maneuver bubble dashed. The fonts are not the phone's: near, not equal. */
internal object SceneSvg {
    private val context = FontRenderContext(null, true, true)

    private fun Int.hex() = "#%06X".format(this and 0xFFFFFF)

    private fun widthOf(words: Mark.Words, text: String, size: Float): Float =
        Font("SansSerif", if (words.bold) Font.BOLD else Font.PLAIN, 1).deriveFont(size).getStringBounds(text, context).width.toFloat()

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;")

    fun of(marks: List<Mark>): String = buildString {
        append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ${DashGlass.FRAME_W} ${DashGlass.FRAME_H}\" width=\"1052\" height=\"600\">")
        append("<defs><clipPath id=\"g\"><circle cx=\"${DashGlass.CENTER_X}\" cy=\"${DashGlass.CENTER_Y}\" r=\"${DashGlass.RADIUS}\"/></clipPath></defs>")
        append("<g clip-path=\"url(#g)\"><rect width=\"526\" height=\"300\" fill=\"${SceneArt.NIGHT.hex()}\"/>")
        marks.forEach { append(one(it)) }
        append("<circle cx=\"${DashMask.BUBBLE_X}\" cy=\"${DashMask.BUBBLE_Y}\" r=\"${DashMask.BUBBLE_R}\" fill=\"none\" stroke=\"#555\" stroke-dasharray=\"4 5\"/></g></svg>")
    }

    private fun one(m: Mark): String = when (m) {
        is Mark.Disc -> "<circle cx=\"${m.x}\" cy=\"${m.y}\" r=\"${m.r}\" fill=\"${m.color.hex()}\"/>"
        is Mark.Ring -> "<circle cx=\"${m.x}\" cy=\"${m.y}\" r=\"${m.r}\" fill=\"none\" stroke=\"${m.color.hex()}\" stroke-width=\"${m.width}\"/>"
        is Mark.Bar -> "<rect x=\"${m.left}\" y=\"${m.top}\" width=\"${m.right - m.left}\" height=\"${m.bottom - m.top}\" rx=\"${m.radius}\" fill=\"${m.color.hex()}\"/>"
        is Mark.Glyph -> "<path d=\"${m.path}\" transform=\"translate(${m.x} ${m.y}) scale(${m.size / 24})\" fill=\"${m.color.hex()}\"/>"
        is Mark.Arc -> {
            fun at(degrees: Float) = Math.toRadians(degrees.toDouble()).let { "${m.x + m.r * cos(it)} ${m.y + m.r * sin(it)}" }
            "<path d=\"M${at(m.start)} A${m.r} ${m.r} 0 ${if (m.sweep > 180) 1 else 0} 1 ${at(m.start + m.sweep)}\" fill=\"none\" stroke=\"${m.color.hex()}\" " +
                "stroke-width=\"${m.width}\" stroke-linecap=\"round\"/>"
        }
        is Picture -> "<g class=\"picture\" data-shade=\"${m.shade}\"><rect x=\"${m.left}\" y=\"${m.top}\" width=\"${m.right - m.left}\" height=\"${m.bottom - m.top}\" " +
            "rx=\"${m.radius}\" fill=\"${SceneArt.WINE_DEEP.hex()}\"/></g>"
        is Mark.Words -> {
            val fit = SceneText.fit(m) { text, size -> widthOf(m, text, size) }
            "<text x=\"${m.x}\" y=\"${m.y}\" font-family=\"Roboto, sans-serif\" font-size=\"${fit.size}\" font-weight=\"${if (m.bold) 700 else 400}\" " +
                "text-anchor=\"middle\" fill=\"${m.color.hex()}\">${escape(fit.text)}</text>"
        }
    }
}
