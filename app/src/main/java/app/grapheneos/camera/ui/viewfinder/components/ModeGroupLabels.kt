package app.grapheneos.camera.ui.viewfinder.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.ModeGroup

internal fun modeGroupIcon(group: ModeGroup): ImageVector {
    return when (group) {
        ModeGroup.PHOTO -> Icons.Rounded.PhotoCamera
        ModeGroup.VIDEO -> Icons.Rounded.Videocam
    }
}

@StringRes
internal fun modeGroupLabel(group: ModeGroup): Int {
    return when (group) {
        ModeGroup.PHOTO -> R.string.photo
        ModeGroup.VIDEO -> R.string.video
    }
}

@Composable
internal fun modeGroupSettingsIcon(group: ModeGroup): ImageVector {
    return when (group) {
        ModeGroup.PHOTO -> ImageVector.vectorResource(R.drawable.settings_photo_camera)
        ModeGroup.VIDEO -> ImageVector.vectorResource(R.drawable.settings_video_camera)
    }
}
