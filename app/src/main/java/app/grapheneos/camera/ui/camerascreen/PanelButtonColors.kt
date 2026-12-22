package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import app.grapheneos.camera.ui.components.motion.SETTLE_COLOR_SPEC
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.core.theme.cameraColors

@Composable
internal fun animatePanelButtonColors(onPanel: Boolean): SquareButtonColors {
    val colors = MaterialTheme.cameraColors
    val containerColor by animateColorAsState(
        targetValue = when {
            onPanel -> colors.controlContainer
            else -> colors.overlayScrim
        },
        animationSpec = SETTLE_COLOR_SPEC,
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            onPanel -> colors.onControlContainer
            else -> colors.overlay
        },
        animationSpec = SETTLE_COLOR_SPEC,
    )

    return SquareButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
    )
}

@Composable
internal fun animatePanelIconButtonColors(onPanel: Boolean): OverlayIconButtonColors {
    val colors = animatePanelButtonColors(onPanel = onPanel)

    return OverlayIconButtonColors(
        containerColor = colors.containerColor,
        contentColor = colors.contentColor,
    )
}

@Composable
internal fun animatePanelAccentColor(onPanel: Boolean): Color {
    val colors = MaterialTheme.cameraColors
    val accentColor by animateColorAsState(
        targetValue = when {
            onPanel -> colors.controlAccent
            else -> colors.overlayAccent
        },
        animationSpec = SETTLE_COLOR_SPEC,
    )

    return accentColor
}
