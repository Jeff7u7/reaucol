package com.reau.app.scene

/**
 * A full screen of REau's own on the dash's video, in the place of Android Auto's picture for a few seconds. Only data: [SceneArt] says what is drawn,
 * [com.reau.app.video.SceneInk] draws it and [SceneDirector] decides when each one shows. Two equal scenes are the same picture and are not drawn again.
 */
sealed interface Scene {
    /** The projection just reached the dash: a greeting, what the sky will do and the phone's battery (null when Android does not say it). */
    data class Welcome(val greeting: String, val sky: String, val battery: String?) : Scene

    /**
     * Someone calls ([dialing] false) or the rider calls someone. [answer] and [decline] are the words beside the joystick's two sides, null when the joystick
     * cannot act on the call (its switch is off or a phone permission is missing): nothing is offered that does not work.
     */
    data class Call(val name: String, val status: String, val dialing: Boolean, val answer: String?, val decline: String?) : Scene

    /** Rain on its way: the headline with the minutes, how hard, and each quarter of the next hour in mm ([quarters], the first is the one now). */
    data class Rain(val title: String, val strength: String, val quarters: List<Double>, val now: String, val later: String) : Scene

    /** The song that plays, in the rider's [style]; [progress] from 0 to 1, null when Android Auto does not say it, and [cover] null for a song with no picture. */
    data class Music(
        val song: String, val artist: String, val style: MusicStyle, val progress: Float?, val cover: Cover?, val accent: Int = SceneArt.WINE,
    ) : Scene

    /** The phone's own picture, its frames laid over an empty screen as they come. Only with the bike standing still ([Standstill]); there is no switch that lets it on while moving. */
    data object Video : Scene

    /** REau's own menu ([DashHome]): the [item] in the middle with its name and a [line] about it, between its two neighbours. */
    data class Menu(val item: HomeItem, val label: String, val line: String) : Scene

    /** A plain word on the song or the weather when there is nothing to draw: the [item] it is about, and one [line] under the [title]. */
    data class Note(val item: HomeItem, val title: String, val line: String) : Scene

    /** REau listens to the rider: what can be said ([prompt], [example]) and, as it is understood, what was [heard]. */
    data class Listening(val prompt: String, val example: String, val heard: String?) : Scene
}

/** How the song's screen looks: the picture in the middle, the words alone, or the picture over the whole glass. */
enum class MusicStyle { COVER, WORDS, WHOLE }

/** A song's picture as Android Auto gives it. Two with the same bytes are the same picture. */
class Cover(val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean = other is Cover && other.bytes.contentEquals(bytes)

    override fun hashCode(): Int = bytes.contentHashCode()
}

/** The first letter (or digit) of [name] for the call's circle, in capitals; null when it has none (a private number, an emoji alone). */
internal fun initialOf(name: String): String? {
    val at = name.indexOfFirst { it.isLetterOrDigit() }
    return if (at < 0) null else name[at].uppercase()
}

/** Which greeting an [hour] of the day (0 to 23) takes. */
internal enum class DayPart {
    MORNING, AFTERNOON, EVENING;

    companion object {
        private const val DAWN = 5
        private const val NOON = 12
        private const val DUSK = 18

        fun at(hour: Int): DayPart = when (hour) {
            in DAWN until NOON -> MORNING
            in NOON until DUSK -> AFTERNOON
            else -> EVENING
        }
    }
}
