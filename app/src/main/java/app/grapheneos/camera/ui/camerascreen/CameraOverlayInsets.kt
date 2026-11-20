package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.components.ruler.RULER_SIZE
import app.grapheneos.camera.ui.viewfinder.components.ShutterRowGeometry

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

    fun captureControlsLayout(modeStripHeight: Dp): CaptureControlsLayout {
        val standardFrameInset = frameBottomInset(AspectRatio.RATIO_4_3)
        val wideFrameInset = frameBottomInset(AspectRatio.RATIO_16_9)
        val regularShutter = CaptureButtonSize.Regular.diameter
        val rowsHeight = OVERLAY_ICON_BUTTON_SIZE + modeStripHeight + regularShutter
        val freeSpace = standardFrameInset - bottomWindowInset - rowsHeight
        val rowGap = (freeSpace / 4).coerceIn(FRAME_GAP, MAX_CONTROL_GAP)

        val settingsBottom = settingsRowBottomInset(
            preferredInset = bottomWindowInset + rowGap,
            standardFrameInset = standardFrameInset,
            wideFrameInset = wideFrameInset,
        )
        val settingsTop = settingsBottom + OVERLAY_ICON_BUTTON_SIZE
        val modeStripMinimum = maxOf(settingsTop, wideFrameInset) + FRAME_GAP
        val shutterSpace = standardFrameInset - modeStripMinimum - modeStripHeight - FRAME_GAP * 2
        val shutterBelowFrame = shutterSpace >= MIN_SHUTTER_DIAMETER

        val shutterTopLimit = when {
            shutterBelowFrame -> standardFrameInset - FRAME_GAP
            else -> windowSize.height - topBarHeight - RULER_SIZE.height - ZOOM_GAP
        }
        val overlayBottom = maxOf(settingsTop, standardFrameInset)
        val overlayShutterSpace = shutterTopLimit - overlayBottom - modeStripHeight - FRAME_GAP * 2
        val availableShutterSpace = when {
            shutterBelowFrame -> shutterSpace
            else -> overlayShutterSpace
        }
        val shutterDiameter = availableShutterSpace.coerceIn(MIN_SHUTTER_DIAMETER, regularShutter)

        val preferredModeStrip = settingsTop + rowGap
        val modeStripLimit = shutterTopLimit - shutterDiameter - modeStripHeight - FRAME_GAP
        val modeStripBottom = when {
            shutterBelowFrame -> preferredModeStrip.coerceIn(
                minimumValue = modeStripMinimum,
                maximumValue = maxOf(modeStripMinimum, modeStripLimit),
            )

            else -> maxOf(preferredModeStrip, standardFrameInset + FRAME_GAP)
                .coerceAtMost(maxOf(settingsTop, modeStripLimit))
        }
        val modeStripTop = modeStripBottom + modeStripHeight
        val shutterGap = (shutterTopLimit - modeStripTop - shutterDiameter).coerceIn(0.dp, rowGap)
        val shutterBottom = modeStripTop + shutterGap
        val shutterTop = shutterBottom + shutterDiameter

        return CaptureControlsLayout(
            settingsRowBottomInset = settingsBottom,
            modeStripBottomInset = modeStripBottom,
            modeStripHeight = modeStripHeight,
            shutterRowBottomInset = shutterBottom,
            shutterRow = ShutterRowGeometry(
                availableWidth = windowSize.width,
                shutterDiameter = shutterDiameter,
            ),
            zoomControlsBottomInset = maxOf(shutterTop, standardFrameInset),
        )
    }

    private fun clipPreviewAboveNavigationArea(): DpRect {
        val navigationAreaTop = windowSize.height - bottomWindowInset
        val clippedBottom = minOf(previewBounds.bottom, navigationAreaTop)

        return previewBounds.copy(bottom = clippedBottom.coerceAtLeast(previewBounds.top))
    }

    private fun settingsRowBottomInset(
        preferredInset: Dp,
        standardFrameInset: Dp,
        wideFrameInset: Dp,
    ): Dp {
        val settingsHeight = OVERLAY_ICON_BUTTON_SIZE
        val belowWideFrame = wideFrameInset - settingsHeight - FRAME_GAP

        if (belowWideFrame >= bottomWindowInset) return minOf(preferredInset, belowWideFrame)

        val freeSpace = standardFrameInset - wideFrameInset - settingsHeight
        val gap = (freeSpace / 2).coerceIn(0.dp, FRAME_GAP)
        val belowStandardFrame = standardFrameInset - settingsHeight - gap
        val aboveWideFrame = maxOf(bottomWindowInset, wideFrameInset + gap)

        return when {
            belowStandardFrame >= aboveWideFrame -> preferredInset.coerceIn(
                minimumValue = aboveWideFrame,
                maximumValue = belowStandardFrame,
            )

            else -> maxOf(preferredInset, standardFrameInset + FRAME_GAP)
        }
    }

    // Estimate both frame edges from the window so a camera rebind only moves the backdrop.
    private fun frameBottomInset(aspectRatio: AspectRatio): Dp {
        val (width, height) = windowSize
        val landscapeRatio = aspectRatio.width.toFloat() / aspectRatio.height
        val frameHeight = when {
            width <= height -> width * landscapeRatio
            else -> width / landscapeRatio
        }

        return maxOf(bottomWindowInset, height - topBarHeight - frameHeight)
    }

    private companion object {
        private val FRAME_GAP = 4.dp
        private val MAX_CONTROL_GAP = 32.dp
        private val MIN_SHUTTER_DIAMETER = 64.dp
        private val ZOOM_GAP = 8.dp
        private val MODE_STRIP_SCRIM_FADE = 64.dp
    }
}
