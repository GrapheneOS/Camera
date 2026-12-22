package app.grapheneos.camera.ui.statusbar.components

import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.motion.LocalContentRotation
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.settingvalues.flashIcon
import app.grapheneos.camera.ui.settingvalues.flashLabel
import app.grapheneos.camera.ui.settingvalues.selfTimerIcon
import app.grapheneos.camera.ui.settingvalues.selfTimerLabel
import app.grapheneos.camera.ui.settingvalues.videoQualityIcon
import app.grapheneos.camera.ui.settingvalues.videoQualityTitleId
import app.grapheneos.camera.ui.statusbar.screen.model.StatusItemUiModel

@Composable
internal fun StatusItem(
    item: StatusItemUiModel,
    enabled: Boolean,
    onClick: (QuickSetting) -> Unit,
) {
    when (item) {
        is StatusItemUiModel.SelfTimer -> {
            val value = selfTimerLabel(item.duration)

            StatusBarButton(
                description = statusDescription(R.string.timer, value),
                enabled = enabled,
                onClick = { onClick(QuickSetting.SELF_TIMER) },
            ) {
                StatusIcon(icon = selfTimerIcon(item.duration))
            }
        }

        is StatusItemUiModel.Flash -> StatusBarButton(
            description = statusDescription(R.string.flash_mode, flashLabel(item.mode)),
            enabled = enabled,
            onClick = { onClick(QuickSetting.FLASH) },
        ) {
            StatusIcon(icon = flashIcon(item.mode))
        }

        is StatusItemUiModel.Resolution -> {
            val value = stringResource(videoQualityTitleId(item.quality))

            StatusBarButton(
                description = statusDescription(R.string.quick_settings_resolution, value),
                enabled = enabled,
                onClick = { onClick(QuickSetting.VIDEO_QUALITY) },
            ) {
                StatusIcon(icon = videoQualityIcon(item.quality))
            }
        }
    }
}

@Composable
private fun statusDescription(
    @StringRes labelId: Int,
    value: String,
): String {
    return stringResource(
        R.string.quick_settings_option_description,
        stringResource(labelId),
        value,
    )
}

@Composable
internal fun StatusBarButton(
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val contentColor = LocalContentColor.current

    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(disabledContentColor = contentColor),
        content = content,
    )
}

@Composable
internal fun StatusIcon(icon: ImageVector) {
    val rotation = LocalContentRotation.current

    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.graphicsLayer { rotationZ = rotation() },
    )
}
