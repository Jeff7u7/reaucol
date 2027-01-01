package com.reau.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.service.PhoneRemote
import com.reau.app.ui.components.CardAction
import com.reau.app.ui.components.GroupLabel
import com.reau.app.ui.components.SupportButton

/** The main screen's own part of a ride: where to, and, while Android Auto is on the dash, what the dash shows. */
@Composable
internal fun RideCards() {
    val listening by PhoneRemote.listening.collectAsStateWithLifecycle()
    if (listening) Column(Modifier.testTag("dash_views"), verticalArrangement = Arrangement.spacedBy(GAP)) { Views() }
    DestinationCard()
}

/** The four places of the dash, one tap each. */
@Composable
private fun Views() {
    GroupLabel(null, stringResource(R.string.remote_title))
    Keys(PhoneRemote.Key.HOME to R.string.remote_home, PhoneRemote.Key.MAP to R.string.home_map)
    Keys(PhoneRemote.Key.SONG to R.string.home_music, PhoneRemote.Key.WEATHER to R.string.home_weather)
}

/**
 * The whole dash control ([PhoneRemote]), under Android Auto's picture: the places of the dash, the keys that move through Android Auto itself and the phone's video. With no Android Auto
 * on the dash there is nothing to move, and a line says what to turn on.
 */
@Composable
internal fun RemotePanel() {
    val listening by PhoneRemote.listening.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp).testTag("remote"), verticalArrangement = Arrangement.spacedBy(GAP)) {
        if (!listening) {
            GroupLabel(null, stringResource(R.string.remote_title))
            Text(
                stringResource(R.string.remote_off), Modifier.testTag("remote_off"), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        Views()
        VideoShareRow()
        GroupLabel(null, stringResource(R.string.home_apps_line))
        Keys(PhoneRemote.Key.APPS to R.string.joystick_action_home, PhoneRemote.Key.BACK to R.string.joystick_action_back)
        Keys(PhoneRemote.Key.PREVIOUS to R.string.joystick_action_wheel_previous, PhoneRemote.Key.NEXT to R.string.joystick_action_wheel_next)
        Keys(PhoneRemote.Key.CONFIRM to R.string.joystick_action_confirm, PhoneRemote.Key.MUSIC to R.string.joystick_action_open_music)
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

private val GAP = 10.dp
