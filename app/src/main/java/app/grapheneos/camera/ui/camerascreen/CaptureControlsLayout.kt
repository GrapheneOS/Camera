package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.components.ruler.RULER_SIZE
import app.grapheneos.camera.ui.viewfinder.components.ShutterRowGeometry
import kotlin.math.floor

@Immutable
internal data class CaptureControlsLayout(
    private val windowSize: DpSize,
    private val topBarHeight: Dp,
    private val bottomWindowInset: Dp,
    val modeStripHeight: Dp,
) {

    private val standardFrameInset = frameBottomInset(AspectRatio.RATIO_4_3)
    private val wideFrameInset = frameBottomInset(AspectRatio.RATIO_16_9)
    private val lowestSettingsInset = lowestSettingsRowInset(bottomWindowInset)
    private val rowGap = evenRowGap()

    val settingsRowBottomInset = fitSettingsRow(preferredInset = preferredSettingsRowInset())
    val settingsRowTopInset = settingsRowBottomInset + SETTINGS_ROW_HEIGHT

    private val lowestStrip = maxOf(settingsRowTopInset, wideFrameInset) + FRAME_GAP
    private val lowestStripOverFrame = maxOf(settingsRowTopInset, standardFrameInset) + FRAME_GAP
    private val lowestShutterBelowFrame = lowestStrip + modeStripHeight + FRAME_GAP
    private val belowZoomRuler = windowSize.height - topBarHeight - RULER_SIZE.height - ZOOM_GAP
    private val placement = stackPlacement()

    private val shutterBottomLimit = when (placement) {
        StackPlacement.BelowFrame -> lowestShutterBelowFrame
        StackPlacement.ShutterOverFrame -> standardFrameInset + FRAME_GAP
        StackPlacement.OverFrame -> lowestStripOverFrame + modeStripHeight + FRAME_GAP
    }
    private val shutterTopLimit = when (placement) {
        StackPlacement.BelowFrame -> standardFrameInset - FRAME_GAP
        StackPlacement.ShutterOverFrame, StackPlacement.OverFrame -> belowZoomRuler
    }

    val shutterRow = ShutterRowGeometry(
        availableWidth = windowSize.width,
        shutterDiameter = (shutterTopLimit - shutterBottomLimit).coerceIn(
            minimumValue = MIN_SHUTTER_DIAMETER,
            maximumValue = CaptureButtonSize.Regular.diameter,
        ),
    )
    val modeStripBottomInset = fitModeStrip()
    val modeStripTopInset = modeStripBottomInset + modeStripHeight
    val shutterRowBottomInset = fitShutterRow()
    val shutterRowTopInset = shutterRowBottomInset + shutterRow.shutterDiameter
    val zoomControlsBottomInset = maxOf(shutterRowTopInset, standardFrameInset)

    // Overlay buttons have a translucent background that disappears on the black backdrop, so a
    // row that sticks out of the preview at all uses the panel colors.
    fun isSettingsRowOnPanel(previewBottomInset: Dp): Boolean {
        return previewBottomInset > settingsRowBottomInset
    }

    fun isShutterRowOnPanel(previewBottomInset: Dp): Boolean {
        return previewBottomInset > shutterRowBottomInset
    }

    fun isModeStripOnPanel(previewBottomInset: Dp): Boolean {
        return previewBottomInset > modeStripBottomInset
    }

    // Estimate both frame edges from the window so a camera rebind only moves the backdrop.
    private fun frameBottomInset(aspectRatio: AspectRatio): Dp {
        val frameHeight = frameHeight(
            windowSize = windowSize,
            aspectRatio = aspectRatio,
        )

        return maxOf(bottomWindowInset, windowSize.height - topBarHeight - frameHeight)
    }

    private fun evenRowGap(): Dp {
        val rowsHeight = SETTINGS_ROW_HEIGHT + modeStripHeight + CaptureButtonSize.Regular.diameter
        val freeSpace = standardFrameInset - bottomWindowInset - rowsHeight

        return (freeSpace / ROW_GAP_COUNT).coerceIn(FRAME_GAP, MAX_CONTROL_GAP)
    }

    private fun preferredSettingsRowInset(): Dp {
        val regularInset = bottomWindowInset + rowGap
        val stackHeight = SETTINGS_ROW_HEIGHT + FRAME_GAP + modeStripHeight + FRAME_GAP +
            CaptureButtonSize.Regular.diameter + FRAME_GAP
        val insetForRegularShutter = standardFrameInset - stackHeight
        val insetForSmallestShutter = insetForRegularShutter +
            CaptureButtonSize.Regular.diameter - MIN_SHUTTER_DIAMETER
        val loweredInset = insetForRegularShutter.coerceAtLeast(lowestSettingsInset)

        return when {
            insetForSmallestShutter < lowestSettingsInset -> regularInset
            else -> minOf(regularInset, loweredInset)
        }
    }

    private fun fitSettingsRow(preferredInset: Dp): Dp {
        if (wideFrameInset >= settingsRowClearance(bottomWindowInset)) {
            return minOf(preferredInset, wideFrameInset - SETTINGS_ROW_HEIGHT - WIDE_FRAME_GAP)
        }

        val freeSpace = standardFrameInset - bottomWindowInset - SETTINGS_ROW_HEIGHT
        val gap = (freeSpace / 2).coerceIn(0.dp, FRAME_GAP)
        val belowStandardFrame = standardFrameInset - SETTINGS_ROW_HEIGHT - gap

        return when {
            belowStandardFrame >= lowestSettingsInset -> preferredInset.coerceIn(
                minimumValue = lowestSettingsInset,
                maximumValue = belowStandardFrame,
            )

            else -> maxOf(preferredInset, standardFrameInset + FRAME_GAP)
        }
    }

    private fun stackPlacement(): StackPlacement {
        val shutterSpaceBelowFrame = standardFrameInset - FRAME_GAP - lowestShutterBelowFrame
        val modeStripFitsBelowFrame = lowestShutterBelowFrame <= standardFrameInset

        return when {
            shutterSpaceBelowFrame >= MIN_SHUTTER_DIAMETER -> StackPlacement.BelowFrame
            modeStripFitsBelowFrame -> StackPlacement.ShutterOverFrame
            else -> StackPlacement.OverFrame
        }
    }

    private fun fitModeStrip(): Dp {
        val preferredInset = settingsRowTopInset + rowGap
        val highestShutterBottom = shutterTopLimit - shutterRow.shutterDiameter
        val belowShutter = highestShutterBottom - FRAME_GAP - modeStripHeight

        return when (placement) {
            StackPlacement.BelowFrame -> preferredInset.coerceIn(
                minimumValue = lowestStrip,
                maximumValue = maxOf(lowestStrip, belowShutter),
            )

            StackPlacement.ShutterOverFrame -> preferredInset.coerceIn(
                minimumValue = lowestStrip,
                maximumValue = standardFrameInset - FRAME_GAP - modeStripHeight,
            )

            StackPlacement.OverFrame -> {
                val highestStrip = maxOf(settingsRowTopInset, belowShutter)

                maxOf(preferredInset, lowestStripOverFrame).coerceAtMost(highestStrip)
            }
        }
    }

    private fun fitShutterRow(): Dp {
        val beneathShutter = when (placement) {
            StackPlacement.ShutterOverFrame -> standardFrameInset
            StackPlacement.BelowFrame, StackPlacement.OverFrame -> modeStripTopInset
        }
        val room = shutterTopLimit - beneathShutter - shutterRow.shutterDiameter

        return beneathShutter + room.coerceIn(0.dp, rowGap)
    }

    private enum class StackPlacement {
        BelowFrame,
        ShutterOverFrame,
        OverFrame,
    }

    companion object {

        // Shorter top bar, never shorter than the status bar or its buttons, when that lifts the
        // 16:9 frame enough for the settings row to fit under it. Whole dp leave room for rounding.
        fun fittingTopBarHeight(
            windowSize: DpSize,
            statusBarHeight: Dp,
            bottomWindowInset: Dp,
        ): Dp {
            val regular = maxOf(statusBarHeight + TOP_BAR_GAP, MIN_TOP_BAR_HEIGHT)
            val shortest = maxOf(statusBarHeight, MIN_TOP_BAR_HEIGHT)
            val wideFrameHeight = frameHeight(
                windowSize = windowSize,
                aspectRatio = AspectRatio.RATIO_16_9,
            )
            val clearTopBar = windowSize.height - wideFrameHeight -
                settingsRowClearance(bottomWindowInset)

            return when (clearTopBar) {
                in shortest..<regular -> floor(clearTopBar.value).dp
                else -> regular
            }
        }

        private fun frameHeight(
            windowSize: DpSize,
            aspectRatio: AspectRatio,
        ): Dp {
            val (width, height) = windowSize
            val landscapeRatio = aspectRatio.width.toFloat() / aspectRatio.height

            return when {
                width <= height -> width * landscapeRatio
                else -> width / landscapeRatio
            }
        }

        private fun settingsRowClearance(bottomWindowInset: Dp): Dp {
            return lowestSettingsRowInset(bottomWindowInset) + SETTINGS_ROW_HEIGHT + WIDE_FRAME_GAP
        }

        // The top of the navigation bar has no system buttons, so the settings row may overlap it,
        // as on Pixel. Touches on the overlap go to the navigation bar.
        private fun lowestSettingsRowInset(bottomWindowInset: Dp): Dp {
            return bottomWindowInset * (1f - NAVIGATION_AREA_OVERLAP)
        }

        private val SETTINGS_ROW_HEIGHT = OVERLAY_ICON_BUTTON_SIZE
        private val MIN_TOP_BAR_HEIGHT = OVERLAY_ICON_BUTTON_SIZE
        private val TOP_BAR_GAP = 22.dp
        private val FRAME_GAP = 4.dp
        private val WIDE_FRAME_GAP = 10.dp
        private val MAX_CONTROL_GAP = 32.dp
        private val MIN_SHUTTER_DIAMETER = 64.dp
        private val ZOOM_GAP = 8.dp
        private const val NAVIGATION_AREA_OVERLAP = 0.3f
        private const val ROW_GAP_COUNT = 4
    }
}
