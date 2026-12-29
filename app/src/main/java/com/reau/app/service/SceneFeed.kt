package com.reau.app.service

import android.content.Context
import com.reau.app.R
import com.reau.app.aa.AaNowPlaying
import com.reau.app.scene.Cover
import com.reau.app.scene.DayPart
import com.reau.app.scene.MusicStyle
import com.reau.app.scene.Scene
import com.reau.app.util.MonotonicClock
import com.reau.app.weather.InfoRing
import com.reau.app.weather.WeatherKeeper
import java.time.LocalTime

/** The words and the readings of REau's full screens ([Scene]), in the language the app shows: the weather the phone keeps, its battery, the time of the day. */
internal object SceneFeed {
    /** How often the director is asked: a call must take the screen, and give it back, with no wait to be seen. */
    const val POLL_MS = 250L

    /** How often the phone's video is looked at: the 6 pictures a second that are the most the dash takes. */
    const val VIDEO_POLL_MS = 160L

    /** Under this many mm/h the rain is light, over [InfoRing.HEAVY_MM_PER_HOUR] heavy (the AMS lines). */
    private const val LIGHT_MM_PER_HOUR = 2.5
    private const val QUARTERS_PER_HOUR = 4

    fun ringing(context: Context): String = context.getString(R.string.call_card_ringing)

    fun welcome(context: Context, useLocation: Boolean): Scene.Welcome = Scene.Welcome(
        greeting = context.getString(greeting(DayPart.at(LocalTime.now().hour))),
        sky = sky(context, outlook(context, useLocation)),
        battery = PhoneReader.battery(context)?.let { context.getString(R.string.scene_battery, it.percent) },
    )

    /** The rain on its way, or null: none, one that already falls (the rider knows) or no forecast. */
    fun rain(context: Context, useLocation: Boolean): Scene.Rain? {
        val outlook = outlook(context, useLocation) ?: return null
        val startsIn = outlook.startsIn ?: return null
        return Scene.Rain(
            title = context.getString(R.string.scene_rain_in, startsIn),
            strength = context.getString(strength(outlook.quarters)),
            quarters = outlook.quarters,
            now = context.getString(R.string.scene_now),
            later = context.getString(R.string.scene_hour),
        )
    }

    /** The song's screen, or null: nothing plays, or its screen is off ([style] null). */
    fun music(song: AaNowPlaying?, style: MusicStyle?): Scene.Music? {
        if (song == null || style == null || !song.playing) return null
        return Scene.Music(song.song, song.artist, style, progress = null, cover = song.art?.let(::Cover))
    }

    private fun outlook(context: Context, useLocation: Boolean): InfoRing.RainOutlook? =
        InfoRing.rainOutlook(WeatherKeeper.snapshot.value, System.currentTimeMillis(), MonotonicClock.nowMs(), SunPlace.saved(context, useLocation))

    private fun greeting(part: DayPart): Int = when (part) {
        DayPart.MORNING -> R.string.scene_morning
        DayPart.AFTERNOON -> R.string.scene_afternoon
        DayPart.EVENING -> R.string.scene_evening
    }

    private fun sky(context: Context, outlook: InfoRing.RainOutlook?): String = when {
        outlook == null -> context.getString(R.string.scene_good_ride)
        outlook.falling -> context.getString(R.string.scene_raining)
        outlook.startsIn != null -> context.getString(R.string.scene_rain_in, outlook.startsIn)
        else -> context.getString(R.string.scene_no_rain)
    }

    private fun strength(quarters: List<Double>): Int {
        val perHour = (quarters.maxOrNull() ?: 0.0) * QUARTERS_PER_HOUR
        return when {
            perHour > InfoRing.HEAVY_MM_PER_HOUR -> R.string.scene_rain_heavy
            perHour > LIGHT_MM_PER_HOUR -> R.string.scene_rain_moderate
            else -> R.string.scene_rain_light
        }
    }
}
