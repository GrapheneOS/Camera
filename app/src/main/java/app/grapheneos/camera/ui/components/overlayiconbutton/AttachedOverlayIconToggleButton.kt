package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.animateEnabledAlpha
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_OFF_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_RESTART_ICON

private const val ICON_FADE_START = 0.75f
private val ICON_SIZE = 24.dp

@Composable
internal fun AttachedOverlayIconToggleButton(
    toggle: AttachedToggle,
    shape: Shape,
    revealProgress: Float,
    isExiting: Boolean,
    onCheckedChange: (checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: OverlayIconToggleButtonColors = OverlayIconToggleButtonColors.tonalFromTheme(),
) {
    val buttonAlpha by animateEnabledAlpha(enabled = enabled)
    val containerColor = when {
        toggle.checked -> colors.checkedContainerColor
        else -> colors.buttonColors.containerColor
    }
    val iconColor = colors.buttonColors.contentColor
    val checkedIconColor = colors.checkedContentColor
    val iconAlpha = ((revealProgress - ICON_FADE_START) / (1f - ICON_FADE_START)).coerceAtLeast(0f)
    val surfaceSize = OVERLAY_ICON_BUTTON_SIZE * revealProgress

    Box(
        modifier = modifier
            .size(size = OVERLAY_ICON_BUTTON_SIZE)
            .graphicsLayer { alpha = buttonAlpha }
            .clip(shape = shape)
            .toggleable(
                value = toggle.checked,
                interactionSource = null,
                indication = ripple(color = colors.checkedContentColor),
                enabled = enabled && !isExiting && iconAlpha > 0f,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .semantics { contentDescription = toggle.contentDescription },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(size = surfaceSize)
                .background(
                    color = containerColor,
                    shape = shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CrossfadeToggleIcon(
                checked = toggle.checked,
                icon = toggle.icon,
                checkedIcon = toggle.checkedIcon,
                modifier = Modifier.size(size = ICON_SIZE),
                contentColor = iconColor.copy(alpha = iconColor.alpha * iconAlpha),
                checkedContentColor = checkedIconColor.copy(
                    alpha = checkedIconColor.alpha * iconAlpha,
                ),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AttachedOverlayIconToggleButtonPreview() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            var checked by remember { mutableStateOf(true) }

            PreviewOverlayButtonRow(
                toggleChecked = null,
            )
            PreviewOverlayButtonRow(
                toggleChecked = checked,
                onToggleCheckedChange = { checked = it },
            )
            PreviewOverlayButtonRow(
                toggleChecked = false,
            )
            PreviewOverlayButtonRow(
                toggleChecked = true,
                enabled = false,
            )
        }
    }
}

@Composable
private fun PreviewOverlayButtonRow(
    toggleChecked: Boolean?,
    onToggleCheckedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
) {
    val toggle = toggleChecked?.let { checked ->
        AttachedToggle(
            checked = checked,
            icon = PREVIEW_MIC_OFF_ICON,
            checkedIcon = PREVIEW_MIC_ICON,
            contentDescription = "Audio",
        )
    }
    OverlayButtonRow(
        trailingItems = listOfNotNull(toggle),
        leadingButton = { shape ->
            OverlayIconButton(
                onClick = {},
                icon = PREVIEW_RESTART_ICON,
                modifier = Modifier.semantics { contentDescription = "Settings" },
                enabled = enabled,
                shape = shape,
            )
        },
    ) { item, shape, revealProgress, isExiting ->
        AttachedOverlayIconToggleButton(
            toggle = item,
            shape = shape,
            revealProgress = revealProgress,
            isExiting = isExiting,
            onCheckedChange = onToggleCheckedChange,
            enabled = enabled,
            colors = OverlayIconToggleButtonColors.tonalFromTheme(
                contentColor = MaterialTheme.colorScheme.error,
            ),
        )
    }
}
