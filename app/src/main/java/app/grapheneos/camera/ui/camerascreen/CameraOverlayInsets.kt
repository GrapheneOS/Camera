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
    val modeStripTop: Dp = 0.dp,
    val modeStripBottom: Dp = 0.dp,
    val bottomRow: Dp = 0.dp,
) {

    val previewCenterY: Dp
        get() {
            return (previewBounds.top + previewBounds.bottom) / 2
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
        private val SHUTTER_ROW_BOTTOM_PADDING = 18.dp
    }
}
