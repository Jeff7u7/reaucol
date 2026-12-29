package com.reau.app.service

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.media.Image
import android.media.ImageReader
import android.view.Surface
import com.reau.app.dash.DashConfig
import com.reau.app.scene.SceneArt
import com.reau.app.video.DashGlass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The phone's screen as the dash's video, while the rider shares it ([VideoShareService], with Android's own question each time). Only the last picture is kept, in memory;
 * nothing is recorded or sent anywhere but to the dash, and it reaches it only when [com.reau.app.scene.SceneDirector] says so: with the bike standing still.
 */
internal object VideoShare {
    private val on = MutableStateFlow(false)

    /** Whether the phone's screen is being shared now. */
    val sharing: StateFlow<Boolean> = on.asStateFlow()

    private var reader: ImageReader? = null

    /**
     * Where Android draws the phone's screen, of [width] pixels: the shape of the phone on its side, so a video that fills the phone fills the dash.
     */
    @Synchronized
    fun open(width: Int): Surface {
        close()
        val made = ImageReader.newInstance(width, HEIGHT, PixelFormat.RGBA_8888, BUFFERS)
        reader = made
        on.value = true
        return made.surface
    }

    @Synchronized
    fun close() {
        on.value = false
        reader?.close()
        reader = null
    }

    /** The newest picture of the phone cut for the dash's frame, the caller's to recycle; null when the screen has not changed since the last one. */
    @Synchronized
    fun frame(): Bitmap? = reader?.acquireLatestImage()?.use(::forDash)

    private fun forDash(image: Image): Bitmap {
        val plane = image.planes[0]
        // A row may carry more pixels than the picture has.
        val whole = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, image.height, Bitmap.Config.ARGB_8888)
        whole.copyPixelsFromBuffer(plane.buffer)
        val area = DashConfig.VIDEO_FRAME
        val out = Bitmap.createBitmap(area.width, area.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(SceneArt.NIGHT)
        val cut = middle(image.width, image.height)
        canvas.drawBitmap(whole, Rect(cut.first, 0, cut.last + 1, image.height), Rect(0, TOP, DashGlass.FRAME_W, TOP + HEIGHT), Paint(Paint.FILTER_BITMAP_FLAG))
        whole.recycle()
        return out
    }

    /** The columns of a picture of [width] by [height] that make a 16:9 in its middle, or all of them when it is narrower. */
    internal fun middle(width: Int, height: Int): IntRange {
        val wanted = (height * WIDE / HIGH).coerceAtMost(width)
        val left = (width - wanted) / 2
        return left until left + wanted
    }

    /** The width of a capture [HEIGHT] pixels high of a phone whose sides are [a] and [b], held on its side. */
    internal fun widthFor(a: Int, b: Int): Int {
        val short = minOf(a, b).coerceAtLeast(1)
        return (HEIGHT.toLong() * maxOf(a, b) / short).toInt().coerceIn(DashGlass.FRAME_W, MAX_WIDTH) / 2 * 2
    }

    /** A 16:9 as wide as the dash's frame is this high; [TOP] centres it in the 300 lines of the glass. */
    const val HEIGHT = 296
    private const val TOP = 2
    private const val WIDE = 16
    private const val HIGH = 9
    private const val BUFFERS = 2
    private const val MAX_WIDTH = 900
}
