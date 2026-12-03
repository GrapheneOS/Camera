package app.grapheneos.camera.ui.components.levelindicator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.levelindicator.model.LevelIndicatorMode
import app.grapheneos.camera.ui.components.motion.LocalContentRotation
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.CameraPreviewViewfinder

private val SHADOW_RADIUS = 1.dp

/**
 * Draws around its center, so the caller centers it on the image.
 *
 * @param roll how far the horizon is turned clockwise, in degrees; pointed up or down, the
 * direction the phone leans in.
 * @param pitch how far the camera points above the horizon, in degrees, 90 pointing straight up.
 * @param alpha The opacity from 0 to 1; haptics only run at full opacity.
 */
@Composable
internal fun LevelIndicator(
    mode: LevelIndicatorMode,
    roll: () -> Float,
    pitch: () -> Float,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
    colors: LevelIndicatorColors = LevelIndicatorColors.fromTheme(),
) {
    val rotation = LocalContentRotation.current
    val motion = rememberLevelIndicatorMotion(
        mode = mode,
        roll = roll,
        pitch = pitch,
    )
    val currentAlpha by rememberUpdatedState(alpha)
    val isOpaque by remember { derivedStateOf { currentAlpha() == 1f } }
    val labels = rememberLevelIndicatorLabels(
        shadowColor = colors.shadowColor,
        shadowRadius = SHADOW_RADIUS,
    )

    if (isOpaque) {
        LevelIndicatorHapticEffect(motion = motion)
    }

    Spacer(
        modifier = modifier
            .size(size = LEVEL_LINE_LENGTH)
            .graphicsLayer {
                this.alpha = currentAlpha()
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawWithCache {
                val paint = LevelPaint(
                    shadowColor = colors.shadowColor,
                    shadowRadius = SHADOW_RADIUS.toPx(),
                )

                onDrawBehind {
                    rotate(degrees = rotation()) {
                        drawLevelIndicator(
                            motion = motion,
                            labels = labels,
                            paint = paint,
                            colors = colors,
                        )
                    }
                }
            },
    )
}

@PreviewLightDark
@Composable
private fun LevelIndicatorPreview() {
    CameraPreviewColumn {
        CameraPreviewViewfinder {
            FlowRow(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
                verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            ) {
                PreviewLevelIndicator(
                    mode = LevelIndicatorMode.Horizon,
                    roll = -22f,
                    pitch = -30f,
                )
                PreviewLevelIndicator(
                    mode = LevelIndicatorMode.Horizon,
                    roll = -23f,
                    pitch = 0f,
                )
                PreviewLevelIndicator(
                    mode = LevelIndicatorMode.Horizon,
                    roll = 0f,
                    pitch = 20f,
                )
                PreviewLevelIndicator(
                    mode = LevelIndicatorMode.Horizon,
                    roll = 0f,
                    pitch = 0f,
                )
                PreviewLevelIndicator(
                    mode = LevelIndicatorMode.Crosshairs,
                    roll = 150f,
                    pitch = -70f,
                )
                PreviewLevelIndicator(
                    mode = LevelIndicatorMode.Crosshairs,
                    roll = 0f,
                    pitch = -90f,
                )
            }
        }
    }
}

@Composable
private fun PreviewLevelIndicator(
    mode: LevelIndicatorMode,
    roll: Float,
    pitch: Float,
) {
    LevelIndicator(
        mode = mode,
        roll = { roll },
        pitch = { pitch },
    )
}
