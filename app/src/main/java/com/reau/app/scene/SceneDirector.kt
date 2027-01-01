package com.reau.app.scene

import com.reau.app.dash.CallNotice
import com.reau.app.dash.CallPhase
import com.reau.app.dash.CallRole

/**
 * Decides which full screen ([Scene]) is on the dash now, or none. No Android class and no clock of its own, so the unit tests run it by hand.
 *
 * The rule above all the others: **the map comes first**. With a route going on a call never covers it (REau's small call card says it, as always), and the rain only
 * does with the next maneuver at least [CLEAR_ROAD_M] away. A scene has an end by itself, and any press of the joystick takes the welcome or the rain away at once.
 * In order: the call, the welcome (once for each projection), the rain (once in [RAIN_AGAIN_MS]), the phone's video and the song (when it changes, and when the video goes).
 *
 * The phone's video shows only with the bike standing still and no route, and goes the moment either stops being so: the song's screen takes its place.
 */
class SceneDirector {
    /**
     * What the director looks at. [streaming]: the dash takes the video now. [maneuverM]: metres to the next maneuver, negative when it is not known.
     * [ringing]: the words of a call that comes in. The [welcome] and the [rain] are asked only when they could show ([rain] null: no rain on its way).
     * [video]: the rider shares the phone's screen **and** the bike stands still ([Standstill]). [music]: the song that plays, null for none or with its screen off.
     */
    @Suppress("LongParameterList") // everything the decision is made from, each given by the caller
    class Look(
        val nowMs: Long,
        val on: Boolean,
        val streaming: Boolean,
        val routeActive: Boolean,
        val maneuverM: Int,
        val call: CallNotice?,
        val ringing: String,
        val welcome: () -> Scene.Welcome,
        val rain: () -> Scene.Rain?,
        val video: Boolean = false,
        val music: Scene.Music? = null,
    )

    private var welcomeUntilMs: Long? = null
    private var welcome: Scene.Welcome? = null
    private var rainUntilMs = 0L
    private var rain: Scene.Rain? = null
    private var rainShownAtMs: Long? = null
    private var videoOn = false
    private var videoDismissed = false
    private var song: Pair<String, String>? = null
    private var musicUntilMs = 0L
    private var songPinned = false

    @Synchronized
    fun scene(look: Look): Scene? {
        if (!look.on || !look.streaming) return null
        val call = look.call?.let { callOf(it, look.ringing) }
        // The welcome's few seconds run from the first picture the dash takes, whatever covers them.
        val greeting = welcomeNow(look)
        return when {
            call != null -> call.takeUnless { look.routeActive }
            look.routeActive && !clearRoad(look) -> null
            greeting != null -> greeting.takeUnless { look.routeActive }
            else -> rainNow(look) ?: videoNow(look) ?: musicNow(look)
        }.also { if (it != Scene.Video) endVideo(look) }
    }

    /** The rider touched the joystick: what was only a notice goes away (a call is the joystick's own business). */
    @Synchronized
    fun dismiss() {
        if (welcomeUntilMs != null) welcomeUntilMs = 0L
        rainUntilMs = 0L
        musicUntilMs = 0L
        songPinned = false
        // The video stays away until the next stop.
        if (videoOn) videoDismissed = true
    }

    /** The rider asked for the song's screen: it stays until the next press, giving way to everything that comes before it (a near maneuver, a call, the rain, the video). */
    @Synchronized
    fun pinSong() {
        songPinned = true
    }

    private fun videoNow(look: Look): Scene? {
        if (!look.video) videoDismissed = false
        if (!look.video || look.routeActive || videoDismissed) return null
        videoOn = true
        return Scene.Video
    }

    /** The video has just gone: with the bike on its way the song says what is still playing; after a press of the rider's nothing does. */
    private fun endVideo(look: Look) {
        if (videoOn && !videoDismissed) musicUntilMs = look.nowMs + MUSIC_MS
        videoOn = false
    }

    private fun musicNow(look: Look): Scene.Music? {
        val playing = look.music ?: return null
        val now = playing.song to playing.artist
        if (now != song) {
            song = now
            musicUntilMs = look.nowMs + MUSIC_MS
        }
        val justLeftVideo = videoOn && !videoDismissed
        return playing.takeIf { songPinned || justLeftVideo || look.nowMs < musicUntilMs }
    }

    private fun clearRoad(look: Look): Boolean = look.maneuverM >= CLEAR_ROAD_M

    private fun welcomeNow(look: Look): Scene.Welcome? {
        val until = welcomeUntilMs ?: (look.nowMs + WELCOME_MS).also {
            welcomeUntilMs = it
            welcome = look.welcome()
        }
        return welcome.takeIf { look.nowMs < until }
    }

    private fun rainNow(look: Look): Scene.Rain? {
        if (look.nowMs < rainUntilMs) return rain
        val rested = rainShownAtMs?.let { look.nowMs - it >= RAIN_AGAIN_MS } ?: true
        val coming = if (rested) look.rain() else null
        if (coming != null) {
            rain = coming
            rainShownAtMs = look.nowMs
            rainUntilMs = look.nowMs + RAIN_MS
        }
        return coming
    }

    companion object {
        /** How long the welcome stays. */
        const val WELCOME_MS = 6_000L

        /** How long the rain's screen stays, and how long until the next one. */
        const val RAIN_MS = 8_000L
        const val RAIN_AGAIN_MS = 30 * 60_000L

        /** How long the song's screen stays when the song changes. */
        const val MUSIC_MS = 8_000L

        /** With a route, the rain's screen needs this many metres to the next maneuver: at 100 km/h its 8 s are some 220 m. */
        const val CLEAR_ROAD_M = 1_000

        /** The full screen of [notice], only while it rings or is being dialled: once answered the small card says the time and the map is back. */
        internal fun callOf(notice: CallNotice, ringing: String): Scene.Call? {
            val phase = notice.card.phase
            val waiting = phase == CallPhase.RINGING || phase == CallPhase.DIALING
            if (notice.battery || notice.lock || !waiting) return null
            fun word(role: CallRole): String? = notice.spans.firstOrNull { it.role == role }?.text
            return Scene.Call(
                name = notice.card.name,
                status = if (phase == CallPhase.RINGING) ringing else word(CallRole.HINT).orEmpty(),
                dialing = phase == CallPhase.DIALING,
                answer = word(CallRole.ANSWER),
                decline = word(CallRole.DECLINE),
            )
        }
    }
}
