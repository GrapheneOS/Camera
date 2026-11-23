package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButtonColors
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.settingvalues.modeGroupSettingsTitle

private val HORIZONTAL_PADDING = 16.dp

@Composable
internal fun ViewfinderBottomRow(
    modeGroup: ModeGroup,
    muteToggleVisible: Boolean,
    isMuted: Boolean,
    onQuickSettingsClick: () -> Unit,
    onQuickSettingsLongClick: () -> Unit,
    onMutedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onPreview: Boolean = false,
) {
    val buttonColors = bottomRowButtonColors(onPreview = onPreview)
    val description = modeGroupSettingsTitle(group = modeGroup)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HORIZONTAL_PADDING),
    ) {
        OverlayIconButton(
            onClick = onQuickSettingsClick,
            icon = modeGroupSettingsIcon(modeGroup),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .semantics { contentDescription = description },
            enabled = enabled,
            onLongClick = onQuickSettingsLongClick,
            onLongClickLabel = stringResource(R.string.camera_settings),
            colors = buttonColors,
        )
        if (muteToggleVisible) {
            MuteToggle(
                isMuted = isMuted,
                onMutedChange = onMutedChange,
                buttonColors = buttonColors,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
internal fun bottomRowButtonColors(onPreview: Boolean): OverlayIconButtonColors {
    val cameraColors = MaterialTheme.cameraColors

    return when {
        onPreview -> OverlayIconButtonColors.fromTheme()
        else -> OverlayIconButtonColors(
            containerColor = cameraColors.controlContainer,
            contentColor = cameraColors.onControlContainer,
        )
    }
}

@Composable
private fun MuteToggle(
    isMuted: Boolean,
    onMutedChange: (Boolean) -> Unit,
    buttonColors: OverlayIconButtonColors,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.mute_audio)

    OverlayIconToggleButton(
        checked = isMuted,
        onCheckedChange = onMutedChange,
        icon = Icons.Rounded.Mic,
        modifier = modifier.semantics { contentDescription = description },
        checkedIcon = Icons.Rounded.MicOff,
        colors = OverlayIconToggleButtonColors.fromTheme().copy(buttonColors = buttonColors),
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderBottomRowPreview() {
    CameraPreviewTheme {
        ViewfinderBottomRow(
            modeGroup = ModeGroup.PHOTO,
            muteToggleVisible = false,
            isMuted = false,
            onQuickSettingsClick = {},
            onQuickSettingsLongClick = {},
            onMutedChange = {},
        )
    }
}
