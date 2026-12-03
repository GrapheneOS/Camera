package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.grapheneos.camera.ui.components.motion.SETTLE_SPEC
import app.grapheneos.camera.ui.components.motion.animateEnabledAlpha
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_OFF_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_RESTART_ICON

private const val TOGGLE_CONTAINER_ALPHA = 0.5f

/**
 * [OverlayIconButton] with [toggle] attached to its end on a lighter container, so the button stays
 * the main control. The toggle slides out from under the button and back when it becomes null.
 */
@Composable
internal fun OverlayIconButtonGroup(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    toggle: AttachedToggle?,
    onToggleCheckedChange: (checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    colors: OverlayIconButtonColors = OverlayIconButtonColors.fromTheme(),
) {
    val transition = updateTransition(targetState = toggle)
    val shownToggle = transition.targetState ?: transition.currentState
    val openFraction = transition.animateFloat(transitionSpec = { SETTLE_SPEC }) { state ->
        when (state) {
            null -> 0f
            else -> 1f
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        if (shownToggle != null) {
            ToggleSlot(
                toggle = shownToggle,
                openFraction = { openFraction.value },
                onCheckedChange = onToggleCheckedChange,
                enabled = enabled,
                colors = colors,
            )
        }
        OverlayIconButton(
            onClick = onClick,
            icon = icon,
            modifier = Modifier.semantics { this.contentDescription = contentDescription },
            enabled = enabled,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            colors = colors,
        )
    }
}

@Composable
private fun ToggleSlot(
    toggle: AttachedToggle,
    openFraction: () -> Float,
    onCheckedChange: (checked: Boolean) -> Unit,
    enabled: Boolean,
    colors: OverlayIconButtonColors,
) {
    val alpha by animateEnabledAlpha(enabled = enabled)
    val containerColor = colors.containerColor
    val contentColor = colors.contentColor

    Box(
        modifier = Modifier
            .cutByTheButton(
                containerColor = containerColor.copy(
                    alpha = containerColor.alpha * TOGGLE_CONTAINER_ALPHA,
                ),
            )
            .graphicsLayer { this.alpha = alpha }
            .clipToBounds()
            .openedFromUnderTheButton(fraction = openFraction)
            .padding(start = OVERLAY_ICON_BUTTON_SIZE),
    ) {
        Box(
            modifier = Modifier
                .size(size = OVERLAY_ICON_BUTTON_SIZE)
                .clip(shape = CircleShape)
                .toggleable(
                    value = toggle.checked,
                    interactionSource = null,
                    indication = ripple(color = contentColor),
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                )
                .semantics { contentDescription = toggle.contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            CrossfadeIcon(
                icon = when {
                    toggle.checked -> toggle.checkedIcon
                    else -> toggle.icon
                },
                tint = contentColor,
            )
        }
    }
}

// The capsule and the toggle are cut by the button's circle rather than covered by the button, which
// would show them through a translucent button.
private fun Modifier.cutByTheButton(containerColor: Color): Modifier {
    return drawWithCache {
        val radius = size.height / 2
        val button = Path().apply {
            addOval(
                Rect(
                    center = Offset(
                        x = when (layoutDirection) {
                            LayoutDirection.Ltr -> radius
                            LayoutDirection.Rtl -> size.width - radius
                        },
                        y = radius,
                    ),
                    radius = radius,
                ),
            )
        }

        onDrawWithContent {
            clipPath(
                path = button,
                clipOp = ClipOp.Difference,
            ) {
                drawRoundRect(
                    color = containerColor,
                    cornerRadius = CornerRadius(radius),
                )
                this@onDrawWithContent.drawContent()
            }
        }
    }
}

private fun Modifier.openedFromUnderTheButton(fraction: () -> Float): Modifier {
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val width = lerp(
            start = OVERLAY_ICON_BUTTON_SIZE.roundToPx(),
            stop = placeable.width,
            fraction = fraction(),
        )

        layout(
            width = width,
            height = placeable.height,
        ) {
            placeable.placeRelative(
                x = width - placeable.width,
                y = 0,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun OverlayIconButtonGroupPreview() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            var checked by remember { mutableStateOf(true) }

            PreviewOverlayIconButtonGroup(
                toggleChecked = null,
            )
            PreviewOverlayIconButtonGroup(
                toggleChecked = checked,
                onToggleCheckedChange = { checked = it },
            )
            PreviewOverlayIconButtonGroup(
                toggleChecked = false,
            )
            PreviewOverlayIconButtonGroup(
                toggleChecked = true,
                enabled = false,
            )
        }
    }
}

@Composable
private fun PreviewOverlayIconButtonGroup(
    toggleChecked: Boolean?,
    onToggleCheckedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
) {
    OverlayIconButtonGroup(
        onClick = {},
        icon = PREVIEW_RESTART_ICON,
        contentDescription = "Settings",
        toggle = toggleChecked?.let { checked ->
            AttachedToggle(
                checked = checked,
                icon = PREVIEW_MIC_OFF_ICON,
                checkedIcon = PREVIEW_MIC_ICON,
                contentDescription = "Audio",
            )
        },
        onToggleCheckedChange = onToggleCheckedChange,
        enabled = enabled,
    )
}
