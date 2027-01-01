package com.reau.app.scene

import com.reau.app.dash.CallNotice
import com.reau.app.dash.CallPhase
import com.reau.app.dash.CallRole

/**
 * Decides which full screen ([Scene]) is on the dash now, or none. No Android class and no clock of its own, so the unit tests run it by hand.
 *
 * The rule above all the others: **the map comes first**. With a route going on a call never covers it (REau's small call card says it, as always), and the rain only
 * does with the next maneuver at least [CLEAR_ROAD_M] away. A scene has an end by itself, and any press of the joystick takes the welcome or the rain away at once.
 * REau's own interface ([DashHome], when the look brings its [HomeScreens]) is what rests on the dash under the notices: its menu, the song or the weather, until the rider opens
 * the map or an app. A route that starts puts the map in front by itself, and near a maneuver nothing of it shows nor takes a press.
 *
 * In order: the call, the welcome (once for each projection), the rain (once in [RAIN_AGAIN_MS]), the phone's video and the song (when it changes, and when the video goes).
 *
 * The phone's video shows only with the bike standing still and no route, and goes the moment either stops being so: the song's screen takes its place.
 */
@Suppress("TooManyFunctions") // one small function per screen and per rule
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
        val home: HomeScreens? = null,
    )

    private val home = DashHome()
    private var homeOn = false
    private var routeWas = false
    private var mapFirst = false

    /** A notice (the welcome, the rain on its way, a song that changed) or the video is over whatever rests under it. */
    private var passing = false

    private var welcomeUntilMs: Long? = null
    private var welcome: Scene.Welcome? = null
    private var rainUntilMs = 0L
    private var rain: Scene.Rain? = null
    private var rainShownAtMs: Long? = null
    private var videoOn = false
    private var videoDismissed = false
    private var song: Pair<String, String>? = null
    private var musicUntilMs = 0L

    @Synchronized
    fun scene(look: Look): Scene? {
        homeOn = look.on && look.home != null
        if (!look.on || !look.streaming) return null
        settle(look)
        val call = look.call?.let { callOf(it, look.ringing) }
        // The welcome's few seconds run from the first picture the dash takes, whatever covers them.
        val greeting = welcomeNow(look)
        passing = false
        return when {
            call != null -> call.takeUnless { look.routeActive }
            mapFirst -> null
            greeting != null -> greeting.takeUnless { look.routeActive }?.also { passing = true }
            else -> (rainNow(look) ?: Scene.Video.takeIf { videoOn })?.also { passing = true } ?: placeNow(look) ?: musicNow(look)
        }
    }

    /** What the look changes before any screen is chosen: where REau's interface is, whether the map comes first, and the video coming or going. */
    private fun settle(look: Look) {
        if (home.place == null) home.go(rest())
        if (homeOn && look.routeActive && !routeWas) home.go(DashHome.Place.ANDROID_AUTO)
        routeWas = look.routeActive
        mapFirst = look.routeActive && !clearRoad(look)
        if (!look.video) videoDismissed = false
        if (look.video && !look.routeActive && !videoDismissed) videoOn = true else endVideo(look)
    }

    /** The rider touched the joystick: what was only a notice goes away (a call is the joystick's own business). With no interface of REau's a song asked for goes too. */
    @Synchronized
    fun dismiss() {
        if (welcomeUntilMs != null) welcomeUntilMs = 0L
        rainUntilMs = 0L
        musicUntilMs = 0L
        // The video stays away until the next stop, or until the menu asks for it.
        if (videoOn) videoDismissed = true
        if (!homeOn) home.go(DashHome.Place.ANDROID_AUTO)
    }

    /**
     * A press of the joystick, for REau's interface first: what it asks of Android Auto (an empty list: the press was REau's own and is over), or null when the press is Android Auto's.
     * A press on a notice only takes it away.
     */
    @Synchronized
    fun press(press: Press, mapMode: Boolean, nowMs: Long): List<HomeAct>? {
        home.heard(press, mapMode)
        return when {
            !homeOn || mapFirst -> null
            passing && (videoOn || home.place != DashHome.Place.ANDROID_AUTO) -> emptyList<HomeAct>().also { dismiss() }
            else -> home.press(press, mapMode, nowMs)?.also {
                if (press == Press.CENTER && home.place == DashHome.Place.MENU && home.item == HomeItem.VIDEO) videoDismissed = false
            }
        }
    }

    /** The rider asked for a place, from the phone or with the button that went to Android Auto's menu: it stays until something else is asked. Without REau's interface only the song can be. */
    @Synchronized
    fun open(place: DashHome.Place) {
        dismiss()
        home.go(if (homeOn || place == DashHome.Place.SONG) place else rest())
    }

    /** Whether REau's interface is on and Android Auto's picture is what shows under the notices. */
    @Synchronized
    fun inAndroidAuto(): Boolean = homeOn && home.place == DashHome.Place.ANDROID_AUTO

    /** Whether the joystick's sides and centre are the song's now. */
    @Synchronized
    fun songOpen(): Boolean = homeOn && !mapFirst && home.place == DashHome.Place.SONG

    /**
     * Whether the dash's maneuver bubble has to be on the glass for REau's interface, or null when it is not in front and the usual rules stand ([DashHome.bubble]). A route's bubble is a
     * maneuver and a call's keeps the joystick, so neither is touched.
     */
    @Synchronized
    fun bubble(): Boolean? = home.bubble.takeIf { homeOn && !routeWas && (passing || home.place != DashHome.Place.ANDROID_AUTO) }

    private fun rest() = if (homeOn) DashHome.Place.MENU else DashHome.Place.ANDROID_AUTO

    private fun placeNow(look: Look): Scene? {
        val screens = look.home
        val shown = when (home.place) {
            DashHome.Place.MENU -> screens?.menu?.invoke(home.item)
            DashHome.Place.SONG -> if (screens == null) look.music else screens.song()
            DashHome.Place.WEATHER -> screens?.weather?.invoke()
            DashHome.Place.ANDROID_AUTO, null -> null
        }
        // The song that plays behind it is no news when the map comes back.
        if (shown != null) look.music?.let { song = it.song to it.artist }
        return shown
    }

    /** The video has just gone: with the bike on its way the song says what is still playing; after a press of the rider's nothing does. */
    private fun endVideo(look: Look) {
        if (videoOn && !videoDismissed) {
            val fromHome = homeOn && home.place != DashHome.Place.ANDROID_AUTO
            if (fromHome && look.music != null) home.go(DashHome.Place.SONG) else musicUntilMs = look.nowMs + MUSIC_MS
        }
        videoOn = false
    }

    private fun musicNow(look: Look): Scene.Music? {
        val playing = look.music ?: return null
        val now = playing.song to playing.artist
        if (now != song) {
            song = now
            musicUntilMs = look.nowMs + MUSIC_MS
        }
        return playing.takeIf { look.nowMs < musicUntilMs }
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
