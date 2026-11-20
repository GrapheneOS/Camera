package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpRect
import app.grapheneos.camera.ui.components.motion.SETTLE_RECT_SPEC
import app.grapheneos.camera.ui.core.theme.cameraColors

@Composable
internal fun BackgroundLayer(
    previewBounds: DpRect,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.cameraColors.background
    val bounds = with(LocalDensity.current) {
        Rect(
            left = previewBounds.left.toPx(),
            top = previewBounds.top.toPx(),
            right = previewBounds.right.toPx(),
            bottom = previewBounds.bottom.toPx(),
        )
    }
    val shownBounds = animateRectAsState(
        targetValue = bounds,
        animationSpec = SETTLE_RECT_SPEC,
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        clipRect(
            left = shownBounds.value.left,
            top = shownBounds.value.top,
            right = shownBounds.value.right,
            bottom = shownBounds.value.bottom,
            clipOp = ClipOp.Difference,
        ) {
            drawRect(color = color)
        }
    }
}
