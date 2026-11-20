package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize

/** Overlay height, preview bounds and bottom-edge distances, relative to the Compose overlay. */
@Immutable
internal data class CameraOverlayInsets(
    val height: Dp = 0.dp,
    val previewBounds: DpRect = DpRect(
        left = 0.dp,
        top = 0.dp,
        right = 0.dp,
        bottom = 0.dp,
    ),
    val previewBottom: Dp = 0.dp,
    val bottomRow: Dp = 0.dp,
    val bottomRowTop: Dp = 0.dp,
) {

    val isMeasured: Boolean
        get() {
            return height > 0.dp
        }

    val previewCenterY: Dp
        get() {
            return (previewBounds.top + previewBounds.bottom) / 2
        }

    val modeStripBottom: Dp
        get() {
            return bottomRowTop + MODE_STRIP_BOTTOM_PADDING
        }

    val modeStripTop: Dp
        get() {
            return modeStripBottom + MODE_STRIP_HEIGHT
        }

    val shutterRowBottom: Dp
        get() {
            return modeStripTop + SHUTTER_ROW_BOTTOM_PADDING
        }

    val shutterRowTop: Dp
        get() {
            return shutterRowBottom + CaptureButtonSize.Regular.diameter
        }

    private companion object {
        private val MODE_STRIP_BOTTOM_PADDING = 24.dp
        private val MODE_STRIP_HEIGHT = 30.dp
        private val SHUTTER_ROW_BOTTOM_PADDING = 30.dp
    }
}
