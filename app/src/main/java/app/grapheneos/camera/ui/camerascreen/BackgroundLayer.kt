package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.DpRect
import app.grapheneos.camera.ui.core.theme.cameraColors

@Composable
internal fun BackgroundLayer(
    previewBounds: DpRect,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.cameraColors.background

    Canvas(modifier = modifier.fillMaxSize()) {
        clipRect(
            left = previewBounds.left.toPx(),
            top = previewBounds.top.toPx(),
            right = previewBounds.right.toPx(),
            bottom = previewBounds.bottom.toPx(),
            clipOp = ClipOp.Difference,
        ) {
            drawRect(color = color)
        }
    }
}
