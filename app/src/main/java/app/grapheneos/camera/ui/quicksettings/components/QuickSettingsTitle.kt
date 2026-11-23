package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.ModeGroup

@Composable
internal fun quickSettingsTitle(modeGroup: ModeGroup): String {
    return when (modeGroup) {
        ModeGroup.PHOTO -> stringResource(R.string.quick_settings_photo_title)
        ModeGroup.VIDEO -> stringResource(R.string.quick_settings_video_title)
    }
}
