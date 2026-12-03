package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpRect
import app.grapheneos.camera.ui.components.motion.SETTLE_RECT_SPEC
import app.grapheneos.camera.ui.core.theme.cameraColors

@Composable
internal fun BackgroundLayer(
    previewBounds: DpRect,
    scrimBounds: DpRect?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.cameraColors
    val bounds = with(LocalDensity.current) { previewBounds.toRect() }
    val animatedBounds by animateRectAsState(
        targetValue = bounds,
        animationSpec = SETTLE_RECT_SPEC,
    )
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val scrim = scrimBounds?.toRect()
                val scrimBrush = scrim?.let { rect ->
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.overlayScrim.copy(alpha = 0f),
                            colors.overlayScrim,
                        ),
                        startY = rect.top,
                        endY = rect.bottom,
                    )
                }

                onDrawBehind {
                    // The native preview jumps to its new bounds: the backdrop may reveal it slowly
                    // but never uncovers what it has left.
                    drawPreviewSurround(
                        frame = animatedBounds.intersect(bounds),
                        color = colors.background,
                    )
                    if (scrim != null && scrimBrush != null) {
                        drawRect(
                            brush = scrimBrush,
                            topLeft = scrim.topLeft,
                            size = scrim.size,
                        )
                    }
                }
            },
    )
}

private fun DrawScope.drawPreviewSurround(
    frame: Rect,
    color: Color,
) {
    clipRect(
        left = frame.left,
        top = frame.top,
        right = frame.right,
        bottom = frame.bottom,
        clipOp = ClipOp.Difference,
    ) {
        drawRect(color = color)
    }
}
