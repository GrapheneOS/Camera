package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE

@Immutable
internal data class CaptureControlsLayout(
    val settingsRowBottomInset: Dp,
    val modeStripBottomInset: Dp,
    val modeStripHeight: Dp,
    val shutterRowBottomInset: Dp,
    val shutterDiameter: Dp,
    val zoomControlsBottomInset: Dp,
) {
    val settingsRowTopInset = settingsRowBottomInset + OVERLAY_ICON_BUTTON_SIZE
    val modeStripTopInset = modeStripBottomInset + modeStripHeight
    val shutterRowTopInset = shutterRowBottomInset + shutterDiameter
}
