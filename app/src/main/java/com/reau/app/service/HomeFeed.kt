package com.reau.app.service

import android.content.Context
import com.reau.app.R
import com.reau.app.aa.AaNowPlaying
import com.reau.app.dash.DashReadings
import com.reau.app.scene.Cover
import com.reau.app.scene.HomeItem
import com.reau.app.scene.HomeScreens
import com.reau.app.scene.MusicStyle
import com.reau.app.scene.Scene
import com.reau.app.weather.WeatherKeeper
import com.reau.app.weather.WeatherUnits

/**
 * The words of REau's own interface on the dash ([com.reau.app.scene.DashHome]) at one look. [song]: the last one Android Auto named, playing or paused. [shared]: the phone's screen is
 * being shared. [route]: a route goes on.
 */
internal class HomeFeed(
    private val context: Context, private val song: AaNowPlaying?, private val shared: Boolean, private val route: Boolean, private val useLocation: Boolean,
) {
    fun screens(style: MusicStyle?): HomeScreens = HomeScreens(
        menu = { item -> Scene.Menu(item, context.getString(label(item)), line(item)) },
        song = { song(style ?: MusicStyle.COVER) },
        weather = ::weather,
    )

    private fun song(style: MusicStyle): Scene {
        val now = song?.takeIf { it.song.isNotBlank() }
            ?: return Scene.Note(HomeItem.MUSIC, context.getString(R.string.home_silence), context.getString(R.string.home_play))
        return Scene.Music(now.song, now.artist, style, progress = null, cover = now.art?.let(::Cover))
    }

    /** The rain on its way with its bars, else the temperature and what the sky does. */
    private fun weather(): Scene = SceneFeed.rain(context, useLocation) ?: Scene.Note(
        HomeItem.WEATHER, temperature() ?: context.getString(R.string.home_weather),
        SceneFeed.outlook(context, useLocation)?.let { SceneFeed.sky(context, it) } ?: context.getString(R.string.home_no_weather),
    )

    private fun label(item: HomeItem): Int = when (item) {
        HomeItem.MAP -> R.string.home_map
        HomeItem.MUSIC -> R.string.home_music
        HomeItem.WEATHER -> R.string.home_weather
        HomeItem.VIDEO -> R.string.home_video
        HomeItem.APPS -> R.string.home_apps
    }

    private fun line(item: HomeItem): String = when (item) {
        HomeItem.MAP -> context.getString(if (route) R.string.home_route else R.string.home_map_line)
        HomeItem.MUSIC -> song?.song?.ifBlank { null } ?: context.getString(R.string.home_silence)
        HomeItem.WEATHER -> sky()
        HomeItem.VIDEO -> context.getString(if (shared) R.string.home_video_stopped else R.string.home_video_off)
        HomeItem.APPS -> context.getString(R.string.home_apps_line)
    }

    private fun sky(): String {
        val now = SceneFeed.outlook(context, useLocation) ?: return context.getString(R.string.home_no_weather)
        return if (now.falling || now.startsIn != null) SceneFeed.sky(context, now) else context.getString(R.string.home_dry)
    }

    private fun temperature(): String? = WeatherKeeper.snapshot.value?.currentNow(System.currentTimeMillis())
        ?.let { WeatherUnits.of(DashReadings.settings.value).temp(it.temperatureC) }
}
