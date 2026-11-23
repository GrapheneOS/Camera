package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.LocalContentRotation
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.PREVIEW_RESTART_ICON

internal val OVERLAY_ICON_BUTTON_SIZE = 48.dp

@Composable
internal fun OverlayIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    colors: OverlayIconButtonColors = OverlayIconButtonColors.fromTheme(),
    interactionSource: MutableInteractionSource? = null,
) {
    val rotation = LocalContentRotation.current
    val buttonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = colors.containerColor,
        contentColor = colors.contentColor,
    )
    val containerColor = when {
        enabled -> buttonColors.containerColor
        else -> buttonColors.disabledContainerColor
    }
    val contentColor = when {
        enabled -> buttonColors.contentColor
        else -> buttonColors.disabledContentColor
    }

    Box(
        modifier = modifier
            .size(size = OVERLAY_ICON_BUTTON_SIZE)
            .clip(shape = IconButtonDefaults.filledShape)
            .background(color = containerColor)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                enabled = enabled,
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.graphicsLayer { rotationZ = rotation() },
            tint = contentColor,
        )
    }
}

@PreviewLightDark
@Composable
private fun OverlayIconButtonPreview() {
    CameraPreviewColumn {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            OverlayIconButton(
                onClick = {},
                icon = PREVIEW_RESTART_ICON,
            )
            OverlayIconButton(
                onClick = {},
                icon = PREVIEW_RESTART_ICON,
                enabled = false,
            )
        }
    }
}
