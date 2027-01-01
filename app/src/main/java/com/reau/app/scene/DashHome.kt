package com.reau.app.scene

/** What REau's own menu on the dash opens, in its order; the menu goes round. */
enum class HomeItem {
    MAP, MUSIC, WEATHER, VIDEO, APPS;

    fun next(): HomeItem = entries[(ordinal + 1) % entries.size]

    fun previous(): HomeItem = entries[(ordinal + entries.size - 1) % entries.size]
}

/** A press of the joystick, in either mode of the dash. */
enum class Press { LEFT, RIGHT, UP, DOWN, CENTER }

/** What a choice in the menu asks of Android Auto. */
enum class HomeAct { OPEN_MAP, OPEN_APPS }

/** The pictures of the places of [DashHome], asked only for the one shown. */
class HomeScreens(val menu: (HomeItem) -> Scene, val song: () -> Scene, val weather: () -> Scene)

/**
 * REau's own interface on the dash: the menu, and the places it opens. Where the rider is, and what each press does there; no clock and no Android of its own.
 *
 * The sides move the menu, the centre opens, up goes back to it. In the song's place the sides and the centre are the song's, which the joystick's page already knows how to send
 * ([press] leaves them to it). The dash starts in its map mode, where it passes its joystick on only with its maneuver bubble shown and keeps up for its own "exit navigation?"; a
 * centre puts it in its media mode, where every press comes. So REau's interface keeps the bubble until the media mode ([bubble]).
 */
class DashHome {
    enum class Place { MENU, SONG, WEATHER, ANDROID_AUTO }

    /** Null until the first look says whether REau's interface is on. */
    var place: Place? = null
        private set
    var item: HomeItem = HomeItem.MAP
        private set

    /** Whether the dash's bubble has to be on the glass for its joystick to be heard: the dash is in its map mode, as far as its presses said. */
    var bubble: Boolean = true
        private set

    private var lastPress: Press? = null
    private var lastPressMs = Long.MIN_VALUE / 2
    private var beforeSide: HomeItem? = null

    fun go(to: Place) {
        place = to
        beforeSide = null
    }

    /** Any press, whoever it is for: it says which mode the dash is in. The map mode's centre takes it to the other. */
    fun heard(press: Press, mapMode: Boolean) {
        bubble = if (press == Press.CENTER && mapMode) !bubble else mapMode
    }

    /** What the press asks of Android Auto (nothing: it was REau's own), or null when the press is not for the menu. [mapMode]: the dash sent it from its map mode. */
    fun press(press: Press, mapMode: Boolean, nowMs: Long): List<HomeAct>? {
        val at = place
        if (at == null || at == Place.ANDROID_AUTO) return null
        val gapMs = nowMs - lastPressMs
        val bounce = press == lastPress && gapMs < BOUNCE_MS
        lastPress = press
        lastPressMs = nowMs
        return when {
            bounce -> emptyList()
            at == Place.MENU -> inMenu(press, gapMs)
            press == Press.UP || (at == Place.WEATHER && press == Press.CENTER) -> emptyList<HomeAct>().also { go(Place.MENU) }
            at == Place.SONG && !mapMode && press != Press.DOWN -> null
            else -> emptyList()
        }
    }

    private fun inMenu(press: Press, gapMs: Long): List<HomeAct> {
        when (press) {
            Press.LEFT -> move(item.previous())
            Press.RIGHT -> move(item.next())
            Press.CENTER -> {
                // The dash sends a side of its own just before some centres: that step is taken back.
                if (gapMs < GHOST_MS) beforeSide?.let { item = it }
                return open()
            }
            Press.UP, Press.DOWN -> Unit
        }
        return emptyList()
    }

    private fun move(to: HomeItem) {
        beforeSide = item
        item = to
    }

    private fun open(): List<HomeAct> = when (item) {
        HomeItem.MAP -> leave(HomeAct.OPEN_MAP)
        HomeItem.APPS -> leave(HomeAct.OPEN_APPS)
        HomeItem.MUSIC -> emptyList<HomeAct>().also { go(Place.SONG) }
        HomeItem.WEATHER -> emptyList<HomeAct>().also { go(Place.WEATHER) }
        // The video shows by itself when it may ([SceneDirector]); its line in the menu says what is missing.
        HomeItem.VIDEO -> emptyList()
    }

    private fun leave(act: HomeAct): List<HomeAct> = listOf(act).also { go(Place.ANDROID_AUTO) }

    private companion object {
        const val BOUNCE_MS = 60L
        const val GHOST_MS = 250L
    }
}
