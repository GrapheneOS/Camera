package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButtonColors
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors

private val HORIZONTAL_PADDING = 16.dp

@Composable
internal fun ViewfinderBottomRow(
    isVideoMode: Boolean,
    muteToggleVisible: Boolean,
    isMuted: Boolean,
    onQuickSettingsClick: () -> Unit,
    onMutedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onPreview: Boolean = false,
) {
    val cameraColors = MaterialTheme.cameraColors
    val buttonColors = when {
        onPreview -> OverlayIconButtonColors.fromTheme()
        else -> OverlayIconButtonColors(
            containerColor = cameraColors.controlContainer,
            contentColor = cameraColors.onControlContainer,
        )
    }
    val description = when {
        isVideoMode -> stringResource(R.string.quick_settings_video_title)
        else -> stringResource(R.string.quick_settings_photo_title)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HORIZONTAL_PADDING),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        OverlayIconButton(
            onClick = onQuickSettingsClick,
            icon = Icons.Outlined.Tune,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = description },
            colors = buttonColors,
        )
        if (muteToggleVisible) {
            MuteToggle(
                isMuted = isMuted,
                onMutedChange = onMutedChange,
                buttonColors = buttonColors,
            )
        }
    }
}

@Composable
private fun MuteToggle(
    isMuted: Boolean,
    onMutedChange: (Boolean) -> Unit,
    buttonColors: OverlayIconButtonColors,
) {
    val description = stringResource(R.string.mute_audio)

    OverlayIconToggleButton(
        checked = isMuted,
        onCheckedChange = onMutedChange,
        icon = Icons.Rounded.Mic,
        modifier = Modifier.semantics { contentDescription = description },
        checkedIcon = Icons.Rounded.MicOff,
        colors = OverlayIconToggleButtonColors.fromTheme().copy(buttonColors = buttonColors),
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderBottomRowPreview() {
    CameraPreviewTheme {
        ViewfinderBottomRow(
            isVideoMode = true,
            muteToggleVisible = true,
            isMuted = false,
            onQuickSettingsClick = {},
            onMutedChange = {},
        )
    }
}
