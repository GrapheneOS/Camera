package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Tune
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
import app.grapheneos.camera.ui.components.pillselector.PillSelectorColors
import app.grapheneos.camera.ui.components.segmentedicontoggle.SegmentedIconToggle
import app.grapheneos.camera.ui.components.segmentedicontoggle.model.SegmentedIconToggleOption
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors

private val HORIZONTAL_PADDING = 16.dp

@Composable
internal fun ViewfinderBottomRow(
    modeGroup: ModeGroup,
    modeGroupToggleVisible: Boolean,
    muteToggleVisible: Boolean,
    isMuted: Boolean,
    onQuickSettingsClick: () -> Unit,
    onModeGroupSelected: (ModeGroup) -> Unit,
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
    val description = when (modeGroup) {
        ModeGroup.PHOTO -> stringResource(R.string.quick_settings_photo_title)
        ModeGroup.VIDEO -> stringResource(R.string.quick_settings_video_title)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HORIZONTAL_PADDING),
    ) {
        OverlayIconButton(
            onClick = onQuickSettingsClick,
            icon = Icons.Rounded.Tune,
            enabled = enabled,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .semantics { contentDescription = description },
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
        if (modeGroupToggleVisible) {
            ModeGroupToggle(
                selected = modeGroup,
                onSelected = onModeGroupSelected,
                enabled = enabled,
                buttonColors = buttonColors,
                modifier = Modifier.align(Alignment.Center),
            )
        }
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

@Composable
private fun ModeGroupToggle(
    selected: ModeGroup,
    onSelected: (ModeGroup) -> Unit,
    enabled: Boolean,
    buttonColors: OverlayIconButtonColors,
    modifier: Modifier = Modifier,
) {
    val options = ModeGroup.entries.map { group ->
        SegmentedIconToggleOption(
            icon = modeGroupIcon(group),
            contentDescription = stringResource(modeGroupLabel(group)),
        )
    }

    SegmentedIconToggle(
        options = options,
        selectedIndex = ModeGroup.entries.indexOf(selected),
        onOptionSelected = { index -> onSelected(ModeGroup.entries[index]) },
        modifier = modifier,
        enabled = enabled,
        colors = PillSelectorColors.fromTheme().copy(
            containerColor = buttonColors.containerColor,
            contentColor = buttonColors.contentColor,
        ),
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderBottomRowPreview() {
    CameraPreviewTheme {
        ViewfinderBottomRow(
            modeGroup = ModeGroup.PHOTO,
            modeGroupToggleVisible = true,
            muteToggleVisible = false,
            isMuted = false,
            onQuickSettingsClick = {},
            onModeGroupSelected = {},
            onMutedChange = {},
        )
    }
}
