package com.reau.app.ui

import android.app.Activity
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.service.VideoShare
import com.reau.app.service.VideoShareService
import com.reau.app.settings.MusicScreen
import com.reau.app.settings.REauSettings
import com.reau.app.ui.components.Info
import com.reau.app.ui.components.SegmentedRow

/** The switch of REau's own full screens. */
@Composable
internal fun FullScenesRow(s: REauSettings, change: (REauSettings) -> Unit) {
    SettingSwitch(R.string.full_scenes_title, R.string.full_scenes_sub, R.string.full_scenes, s.fullScenes, "dash_full_scenes", now = true) {
        change(s.copy(fullScenes = it))
    }
}

/** How the song's screen looks on the dash, or none. */
@Composable
internal fun MusicScreenChoice(s: REauSettings, change: (REauSettings) -> Unit) {
    val looks = MusicScreen.entries
    val title = stringResource(R.string.music_screen_title)
    SegmentedRow(
        title,
        listOf(
            stringResource(R.string.music_screen_off) to "music_screen_off",
            stringResource(R.string.music_screen_cover) to "music_screen_cover",
            stringResource(R.string.music_screen_words) to "music_screen_words",
            stringResource(R.string.music_screen_whole) to "music_screen_whole",
        ),
        looks.indexOf(s.musicScreen), { change(s.copy(musicScreen = looks[it])) },
        now = true, info = Info(title, stringResource(R.string.music_screen)), tag = "music_screen",
    )
}

/**
 * The phone's own screen on the dash, with the bike standing still. Not a setting that is kept: Android asks the rider each time it is turned on, and the switch says whether it is
 * being shared now.
 */
@Composable
internal fun VideoShareRow() {
    val context = LocalContext.current
    val sharing by VideoShare.sharing.collectAsStateWithLifecycle()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val answer = result.data
        if (result.resultCode == Activity.RESULT_OK && answer != null) VideoShareService.start(context, answer)
    }
    SettingSwitch(R.string.dash_video_title, R.string.dash_video_sub, R.string.dash_video, sharing, "dash_video", now = true) { on ->
        if (on) ask.launch(context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()) else VideoShareService.stop(context)
    }
}
