package com.reau.app.service

import com.reau.app.aa.AaCommand
import com.reau.app.aa.ServiceDiscoveryResponse
import com.reau.app.scene.DashHome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The dash's picture chosen from the phone (the "Dash control" of the Android Auto screen): the same keys the joystick sends, whatever the dash's own buttons do. The screen asks
 * ([press]) and the running projection listens ([attach], [detach]); with no projection, or with the wallpaper on the dash, nobody listens and an ask is dropped.
 */
internal object PhoneRemote {
    /** [command] is what Android Auto gets; null for a place of REau's own interface ([place]). */
    enum class Key(val command: AaCommand?, val place: DashHome.Place = DashHome.Place.ANDROID_AUTO) {
        MAP(AaCommand.Key(ServiceDiscoveryResponse.KEY_NAVIGATION)),
        MUSIC(AaCommand.Key(ServiceDiscoveryResponse.KEY_MEDIA)),
        APPS(AaCommand.Key(ServiceDiscoveryResponse.KEY_HOME)),
        BACK(AaCommand.Key(ServiceDiscoveryResponse.KEY_BACK)),
        PREVIOUS(AaCommand.Scroll(-1)),
        NEXT(AaCommand.Scroll(1)),
        CONFIRM(AaCommand.Key(ServiceDiscoveryResponse.KEY_ENTER)),
        HOME(null, DashHome.Place.MENU),
        SONG(null, DashHome.Place.SONG),
        WEATHER(null, DashHome.Place.WEATHER),
    }

    data class Ask(val key: Key, val afterMs: Long)

    private var target: ((Ask) -> Unit)? = null
    private val heard = MutableStateFlow(false)

    /** Whether a projection with Android Auto listens now. */
    val listening: StateFlow<Boolean> = heard.asStateFlow()

    @Synchronized
    fun attach(target: (Ask) -> Unit) {
        this.target = target
        heard.value = true
    }

    /** Only the one that listens may leave: a projection that ends late does not silence the next. */
    @Synchronized
    fun detach(target: ((Ask) -> Unit)?) {
        if (target == null || this.target !== target) return
        this.target = null
        heard.value = false
    }

    /** [afterMs]: how long to wait before it goes, for an app that is still opening. */
    @Synchronized
    fun press(key: Key, afterMs: Long = 0L) {
        target?.invoke(Ask(key, afterMs))
    }
}
