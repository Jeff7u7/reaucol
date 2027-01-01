package com.reau.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.service.NavigationApp
import com.reau.app.service.PhoneRemote
import com.reau.app.ui.components.CardAction
import com.reau.app.ui.components.GoldButton
import com.reau.app.ui.components.GroupLabel
import com.reau.app.ui.components.SupportButton

/**
 * What the dash shows, chosen from the phone ([PhoneRemote]): the map, the music and the app menu, the keys that move through them, the song's screen and the phone's video, and a
 * destination handed to a navigation app. With no Android Auto on the dash there is nothing to move, and a line says what to turn on.
 */
@Composable
internal fun RemotePanel() {
    val listening by PhoneRemote.listening.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp).testTag("remote"), verticalArrangement = Arrangement.spacedBy(GAP)) {
        GroupLabel(null, stringResource(R.string.remote_title))
        if (!listening) {
            Line(stringResource(R.string.remote_off), "remote_off")
            return@Column
        }
        Keys(PhoneRemote.Key.MAP to R.string.joystick_action_open_map, PhoneRemote.Key.MUSIC to R.string.joystick_action_open_music)
        Keys(PhoneRemote.Key.APPS to R.string.joystick_action_home, PhoneRemote.Key.BACK to R.string.joystick_action_back)
        Keys(PhoneRemote.Key.PREVIOUS to R.string.joystick_action_wheel_previous, PhoneRemote.Key.NEXT to R.string.joystick_action_wheel_next)
        Keys(PhoneRemote.Key.CONFIRM to R.string.joystick_action_confirm, PhoneRemote.Key.SONG to R.string.remote_song)
        VideoShareRow()
        Destination()
    }
}

/** Two keys side by side. */
@Composable
private fun Keys(vararg keys: Pair<PhoneRemote.Key, Int>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
        for ((key, label) in keys) {
            SupportButton(CardAction(stringResource(label), "remote_${key.name.lowercase()}") { PhoneRemote.press(key) }, Modifier.weight(1f))
        }
    }
}

/** Where the rider goes, and the app that takes them there; the dash is asked for the map once the app had time to open. */
@Composable
private fun Destination() {
    val context = LocalContext.current
    var place by remember { mutableStateOf("") }
    var missing by remember { mutableStateOf(false) }
    OutlinedTextField(
        place, { place = it }, Modifier.fillMaxWidth().testTag("remote_place"), singleLine = true,
        label = { Text(stringResource(R.string.remote_place)) }, textStyle = MaterialTheme.typography.titleMedium,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
        for (app in NavigationApp.entries) {
            val go = CardAction(app.label, "remote_go_${app.name.lowercase()}") {
                missing = !app.open(context, place)
                if (!missing) PhoneRemote.press(PhoneRemote.Key.MAP, NavigationApp.OPENING_MS)
            }
            GoldButton(go, Modifier.weight(1f), enabled = place.isNotBlank())
        }
    }
    Line(stringResource(if (missing) R.string.remote_no_app else R.string.remote_place_hint), "remote_place_hint")
}

@Composable
private fun Line(text: String, tag: String) {
    Text(text, Modifier.testTag(tag), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val GAP = 10.dp
