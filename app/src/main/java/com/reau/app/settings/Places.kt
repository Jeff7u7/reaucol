package com.reau.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Where the rider goes, one tap away: home, work, the last places ([recent], the newest first) and the navigation app picked last ([app], its name). Kept on this phone only, in a file of
 * its own that no backup, export or log reads.
 */
data class Places(val app: String = "", val home: String = "", val work: String = "", val recent: List<String> = emptyList()) {
    /** The rider went to [place]: it is the newest of the last ones, unless it is home or work, which have their own button. */
    fun went(place: String): Places {
        val name = place.trim().replace('\n', ' ')
        if (name.isEmpty() || name.equals(home, ignoreCase = true) || name.equals(work, ignoreCase = true)) return this
        return copy(recent = (listOf(name) + recent.filterNot { it.equals(name, ignoreCase = true) }).take(KEPT))
    }

    companion object {
        const val KEPT = 4
    }
}

/** [Places] in the phone's preferences. */
class PlacesStore(private val prefs: SharedPreferences) {
    fun load(): Places = Places(
        prefs.getString(APP, null).orEmpty(), prefs.getString(HOME, null).orEmpty(), prefs.getString(WORK, null).orEmpty(),
        prefs.getString(RECENT, null).orEmpty().split('\n').filter { it.isNotBlank() },
    )

    fun save(places: Places) = prefs.edit {
        putString(APP, places.app)
        putString(HOME, places.home)
        putString(WORK, places.work)
        putString(RECENT, places.recent.joinToString("\n"))
    }

    companion object {
        private const val FILE = "places"
        private const val APP = "app"
        private const val HOME = "home"
        private const val WORK = "work"
        private const val RECENT = "recent"

        fun open(context: Context): PlacesStore = PlacesStore(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}
