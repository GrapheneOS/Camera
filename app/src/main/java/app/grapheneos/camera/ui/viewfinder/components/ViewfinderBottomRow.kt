package app.grapheneos.camera.ui.viewfinder.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.ui.components.overlayiconbutton.AttachedOverlayIconToggleButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayButtonRow
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButtonColors
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.settingvalues.modeGroupSettingsTitle
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SubSettingUiModel

private val HORIZONTAL_PADDING = 16.dp

@Composable
internal fun ViewfinderBottomRow(
    modeGroup: ModeGroup,
    subSetting: SubSettingUiModel?,
    exposureButtonVisible: Boolean,
    manualExpanded: Boolean?,
    onQuickSettingsClick: () -> Unit,
    onQuickSettingsLongClick: () -> Unit,
    onSubSettingClick: (SubSettingUiModel) -> Unit,
    onExposureClick: () -> Unit,
    onManualClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    buttonColors: OverlayIconButtonColors = OverlayIconButtonColors.fromTheme(),
) {
    val exposureDescription = stringResource(R.string.exposure_compensation)
    val toggle = subSetting?.let { subSettingToggle(it) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HORIZONTAL_PADDING),
    ) {
        OverlayButtonRow(
            trailingItems = listOfNotNull(toggle),
            modifier = Modifier.align(Alignment.CenterStart),
            leadingButton = { shape ->
                val description = modeGroupSettingsTitle(group = modeGroup)
                OverlayIconButton(
                    onClick = onQuickSettingsClick,
                    icon = modeGroupSettingsIcon(modeGroup),
                    modifier = Modifier.semantics { contentDescription = description },
                    enabled = enabled,
                    onLongClick = onQuickSettingsLongClick,
                    onLongClickLabel = stringResource(R.string.camera_settings),
                    colors = buttonColors,
                    shape = shape,
                )
            },
        ) { item, shape, revealProgress, isExiting ->
            AttachedOverlayIconToggleButton(
                toggle = item,
                shape = shape,
                revealProgress = revealProgress,
                isExiting = isExiting,
                onCheckedChange = { subSetting?.let(onSubSettingClick) },
                enabled = enabled,
                colors = OverlayIconToggleButtonColors.tonalFromTheme(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            )
        }
        if (exposureButtonVisible) {
            EndButton(
                onClick = onExposureClick,
                icon = Icons.Outlined.BrightnessMedium,
                description = exposureDescription,
                enabled = enabled,
                colors = buttonColors,
            )
        }
        manualExpanded?.let { expanded ->
            EndButton(
                onClick = onManualClick,
                icon = when {
                    expanded -> Icons.Outlined.Close
                    else -> Icons.Outlined.Tune
                },
                description = stringResource(manualToggleLabel(expanded)),
                enabled = enabled,
                colors = buttonColors,
            )
        }
    }
}

@Composable
private fun BoxScope.EndButton(
    onClick: () -> Unit,
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    colors: OverlayIconButtonColors,
) {
    OverlayIconButton(
        onClick = onClick,
        icon = icon,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .semantics { contentDescription = description },
        enabled = enabled,
        colors = colors,
    )
}

@StringRes
private fun manualToggleLabel(expanded: Boolean): Int {
    return when {
        expanded -> R.string.manual_controls_hide
        else -> R.string.manual_controls_show
    }
}

@Composable
private fun subSettingToggle(subSetting: SubSettingUiModel): AttachedToggle {
    return when (subSetting) {
        is SubSettingUiModel.Audio -> AttachedToggle(
            checked = !subSetting.isMuted,
            icon = Icons.Outlined.MicOff,
            checkedIcon = Icons.Outlined.Mic,
            contentDescription = stringResource(R.string.recording_audio),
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
            exposureButtonVisible = true,
            manualExpanded = null,
            onQuickSettingsClick = {},
            onQuickSettingsLongClick = {},
            onSubSettingClick = {},
            onExposureClick = {},
            onManualClick = {},
        )
    }
}
