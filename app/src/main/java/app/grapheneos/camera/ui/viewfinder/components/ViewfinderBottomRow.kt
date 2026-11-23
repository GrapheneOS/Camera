package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonGroup
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.settingvalues.modeGroupSettingsTitle
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SubSettingUiModel

private val HORIZONTAL_PADDING = 16.dp

@Composable
internal fun ViewfinderBottomRow(
    modeGroup: ModeGroup,
    subSetting: SubSettingUiModel?,
    onQuickSettingsClick: () -> Unit,
    onQuickSettingsLongClick: () -> Unit,
    onSubSettingClick: (SubSettingUiModel) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onPreview: Boolean = false,
) {
    OverlayIconButtonGroup(
        onClick = onQuickSettingsClick,
        icon = modeGroupSettingsIcon(modeGroup),
        contentDescription = modeGroupSettingsTitle(group = modeGroup),
        toggle = subSetting?.let { subSettingToggle(it) },
        onToggleCheckedChange = { subSetting?.let(onSubSettingClick) },
        modifier = modifier.padding(start = HORIZONTAL_PADDING),
        enabled = enabled,
        onLongClick = onQuickSettingsLongClick,
        onLongClickLabel = stringResource(R.string.camera_settings),
        colors = bottomRowButtonColors(onPreview = onPreview),
    )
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
private fun subSettingToggle(subSetting: SubSettingUiModel): AttachedToggle {
    return when (subSetting) {
        is SubSettingUiModel.Audio -> AttachedToggle(
            checked = !subSetting.isMuted,
            icon = Icons.Outlined.MicOff,
            checkedIcon = Icons.Outlined.Mic,
            contentDescription = stringResource(R.string.include_audio),
        )
    }
}

@PreviewLightDark
@Composable
private fun ViewfinderBottomRowPreview() {
    CameraPreviewTheme {
        ViewfinderBottomRow(
            modeGroup = ModeGroup.VIDEO,
            subSetting = SubSettingUiModel.Audio(isMuted = false),
            onQuickSettingsClick = {},
            onQuickSettingsLongClick = {},
            onSubSettingClick = {},
        )
    }
}
