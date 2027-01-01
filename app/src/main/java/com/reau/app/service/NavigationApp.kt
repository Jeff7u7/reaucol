package com.reau.app.service

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import java.net.URLEncoder

/** The navigation apps a destination typed in REau is handed to. The destination goes to the app the rider picked and nowhere else: it is not kept and not written in any log. */
internal enum class NavigationApp(val label: String, private val packageName: String, private val before: String, private val after: String) {
    GOOGLE_MAPS("Google Maps", "com.google.android.apps.maps", "google.navigation:q=", ""),
    WAZE("Waze", "com.waze", "waze://?q=", "&navigate=yes"),
    ;

    /** The address that asks this app for the way to [place]. */
    fun address(place: String): String = before + URLEncoder.encode(place.trim(), "UTF-8").replace("+", "%20") + after

    /** Opens this app with the way to [place]; false when the phone does not have it. */
    fun open(context: Context, place: String): Boolean =
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, address(place).toUri()).setPackage(packageName)) }.isSuccess

    companion object {
        /** How long the app gets to open and hand its route to Android Auto before the dash is asked for the map. */
        const val OPENING_MS = 4_000L
    }
}
