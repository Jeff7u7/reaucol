package com.reau.app.video

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.reau.app.scene.Mark
import com.reau.app.scene.Picture
import com.reau.app.scene.Scene
import com.reau.app.scene.SceneArt
import com.reau.app.scene.SceneText

/**
 * A full screen of REau's own ([Scene]) drawn as a picture for the compositor to lay over the whole of the dash's video. It only follows the list of [SceneArt];
 * what goes where is decided there, with the tests. Drawn once when the scene changes, not at each frame.
 */
internal object SceneInk {
    private const val GRID = 24f
    private const val OPAQUE = 255

    fun render(scene: Scene): Bitmap {
        // The stream's picture is a little larger than the glass's frame (528x304): the background fills all of it, so no edge of the map shows.
        val area = com.reau.app.dash.DashConfig.VIDEO_FRAME
        val bitmap = createBitmap(area.width, area.height)
        val canvas = Canvas(bitmap)
        canvas.drawColor(SceneArt.NIGHT)
        SceneArt.of(scene).forEach { draw(canvas, it) }
        return bitmap
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun line(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun draw(canvas: Canvas, mark: Mark) {
        when (mark) {
            is Mark.Disc -> canvas.drawCircle(mark.x, mark.y, mark.r, fill(mark.color))
            is Mark.Ring -> canvas.drawCircle(mark.x, mark.y, mark.r, line(mark.color, mark.width))
            is Mark.Arc -> canvas.drawArc(
                RectF(mark.x - mark.r, mark.y - mark.r, mark.x + mark.r, mark.y + mark.r), mark.start, mark.sweep, false, line(mark.color, mark.width),
            )
            is Mark.Bar -> canvas.drawRoundRect(RectF(mark.left, mark.top, mark.right, mark.bottom), mark.radius, mark.radius, fill(mark.color))
            is Mark.Glyph -> canvas.withTranslation(mark.x, mark.y) {
                scale(mark.size / GRID, mark.size / GRID)
                drawPath(PathParser.createPathFromPathData(mark.path), fill(mark.color))
            }
            is Mark.Words -> drawWords(canvas, mark)
            is Picture -> drawPicture(canvas, mark)
        }
    }

    /** The picture fills its box, cut at the longer side; one that is missing or cannot be read leaves a plain plate. */
    private fun drawPicture(canvas: Canvas, mark: Picture) {
        val box = RectF(mark.left, mark.top, mark.right, mark.bottom)
        canvas.drawRoundRect(box, mark.radius, mark.radius, fill(SceneArt.WINE_DEEP))
        val bytes = mark.cover?.bytes ?: return
        val picture = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
        val factor = maxOf(box.width() / picture.width, box.height() / picture.height)
        val place = Matrix().apply {
            setScale(factor, factor)
            postTranslate(box.centerX() - picture.width * factor / 2, box.centerY() - picture.height * factor / 2)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(place) }
        canvas.drawRoundRect(box, mark.radius, mark.radius, paint)
        if (mark.shade > 0f) canvas.drawRoundRect(box, mark.radius, mark.radius, fill(SceneArt.NIGHT).apply { alpha = (mark.shade * OPAQUE).toInt() })
        picture.recycle()
    }

    private fun drawWords(canvas: Canvas, words: Mark.Words) {
        val paint = fill(words.color).apply {
            typeface = if (words.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = Paint.Align.CENTER
        }
        val fit = SceneText.fit(words) { text, size ->
            paint.textSize = size
            paint.measureText(text)
        }
        paint.textSize = fit.size
        canvas.drawText(fit.text, words.x, words.y, paint)
    }
}
