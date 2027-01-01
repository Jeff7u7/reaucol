package com.reau.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.service.NavigationApp
import com.reau.app.service.PhoneRemote
import com.reau.app.settings.Places
import com.reau.app.settings.PlacesStore
import com.reau.app.ui.components.CardAction
import com.reau.app.ui.components.GhostButton
import com.reau.app.ui.components.GoldButton
import com.reau.app.ui.components.GroupLabel
import com.reau.app.ui.components.Segment
import com.reau.app.ui.components.SegmentRow
import com.reau.app.ui.components.SupportButton
import com.reau.app.ui.components.hairline
import com.reau.app.ui.theme.REauSpace

/**
 * Where the rider goes. The navigation app is picked once and stays picked; home, work and the last places are one tap; a place typed goes with the keyboard's own key or the button; and with
 * nothing typed the button opens the app, to search there with its own suggestions. The dash is then asked for the map.
 */
@Composable
internal fun DestinationCard() {
    val context = LocalContext.current
    val store = remember { PlacesStore.open(context) }
    var places by remember { mutableStateOf(store.load()) }
    var typed by rememberSaveable { mutableStateOf("") }
    var missing by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val keep = { now: Places ->
        places = now
        store.save(now)
    }
    val app = NavigationApp.entries.firstOrNull { it.name == places.app } ?: NavigationApp.GOOGLE_MAPS
    val go = { place: String ->
        missing = !app.open(context, place)
        if (!missing) {
            keep(places.went(place))
            typed = ""
            PhoneRemote.press(PhoneRemote.Key.MAP, NavigationApp.OPENING_MS)
        }
    }
    val shape = MaterialTheme.shapes.large
    Column(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainer).border(1.dp, hairline(0.18f), shape)
            .padding(16.dp).testTag("destination"),
        verticalArrangement = Arrangement.spacedBy(GAP),
    ) {
        GroupLabel(null, stringResource(R.string.remote_place))
        SegmentRow {
            for (one in NavigationApp.entries) {
                Segment(one.label, one == app, "destination_${one.name.lowercase()}", Modifier) {
                    missing = false
                    keep(places.copy(app = one.name))
                }
            }
        }
        Shortcuts(places, go) { editing = true }
        OutlinedTextField(
            typed, { typed = it }, Modifier.fillMaxWidth().testTag("destination_field"), singleLine = true,
            label = { Text(stringResource(R.string.place_field)) }, textStyle = MaterialTheme.typography.titleMedium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { go(typed) }),
        )
        val label = stringResource(if (typed.isBlank()) R.string.place_search_in else R.string.place_go_with, app.label)
        GoldButton(CardAction(label, "destination_go") { go(typed) }, Modifier.fillMaxWidth())
        if (missing) Text(stringResource(R.string.remote_no_app), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    if (editing) {
        HomeAndWork(places, onCancel = { editing = false }) {
            keep(it)
            editing = false
        }
    }
}

/** The places one tap away. Home and work with no address yet open the page where it is written. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Shortcuts(places: Places, go: (String) -> Unit, edit: () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val kept = { place: String -> if (place.isBlank()) edit() else go(place) }
        SupportButton(CardAction(stringResource(R.string.place_home), "destination_home") { kept(places.home) })
        SupportButton(CardAction(stringResource(R.string.place_work), "destination_work") { kept(places.work) })
        places.recent.forEachIndexed { i, place -> SupportButton(CardAction(place, "destination_recent_$i") { go(place) }) }
    }
    GhostButton(R.drawable.ic_ms_tune, stringResource(R.string.place_edit), "destination_edit", edit)
}

/** The addresses of home and work, and a way to forget the last places. */
@Composable
private fun HomeAndWork(places: Places, onCancel: () -> Unit, onSave: (Places) -> Unit) {
    var home by rememberSaveable { mutableStateOf(places.home) }
    var work by rememberSaveable { mutableStateOf(places.work) }
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.countsAsTouch(),
        title = { Text(stringResource(R.string.place_edit), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
                Address(R.string.place_home, home, "destination_home_field") { home = it }
                Address(R.string.place_work, work, "destination_work_field") { work = it }
                if (places.recent.isNotEmpty()) {
                    val forget = { onSave(places.copy(recent = emptyList())) }
                    GhostButton(R.drawable.ic_ms_delete, stringResource(R.string.place_forget), "destination_forget", forget)
                }
            }
        },
        confirmButton = {
            TextButton({ onSave(places.copy(home = home.trim(), work = work.trim())) }, Modifier.heightIn(min = REauSpace.touch).testTag("destination_save")) {
                Text(stringResource(R.string.place_save))
            }
        },
        dismissButton = {
            TextButton(onCancel, Modifier.heightIn(min = REauSpace.touch)) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
    )
}

@Composable
private fun Address(label: Int, value: String, tag: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, Modifier.testTag(tag), singleLine = true, label = { Text(stringResource(label)) })
}

private val GAP = 12.dp
