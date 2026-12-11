package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

@Immutable
internal data class CameraOverlayInsets(
    val windowSize: DpSize = DpSize.Zero,
    val topBarHeight: Dp = 0.dp,
    val bottomWindowInset: Dp = 0.dp,
    val previewBounds: DpRect = DpRect(
        left = 0.dp,
        top = 0.dp,
        right = 0.dp,
        bottom = 0.dp,
    ),
) {

    val isMeasured = windowSize.width > 0.dp && windowSize.height > 0.dp
    val visiblePreviewBounds = clipPreviewAboveNavigationArea()
    val previewBottomInset = (windowSize.height - visiblePreviewBounds.bottom).coerceAtLeast(0.dp)
    val previewCenterY = (previewBounds.top + visiblePreviewBounds.bottom) / 2

    fun modeStripScrimBounds(modeStripTopInset: Dp): DpRect? {
        val preview = visiblePreviewBounds
        val modeStripTop = windowSize.height - modeStripTopInset

        if (modeStripTop >= preview.bottom || preview.top >= preview.bottom) return null

        val fadeStart = maxOf(preview.top, modeStripTop - MODE_STRIP_SCRIM_FADE)
        return preview.copy(top = fadeStart)
    }

    private fun clipPreviewAboveNavigationArea(): DpRect {
        val navigationAreaTop = windowSize.height - bottomWindowInset
        val clippedBottom = minOf(previewBounds.bottom, navigationAreaTop)

        return previewBounds.copy(bottom = clippedBottom.coerceAtLeast(previewBounds.top))
    }

    private companion object {
        private val MODE_STRIP_SCRIM_FADE = 64.dp
    }
}
