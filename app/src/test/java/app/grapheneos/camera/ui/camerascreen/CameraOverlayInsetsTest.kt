package app.grapheneos.camera.ui.camerascreen

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.components.ruler.RULER_SIZE
import app.grapheneos.camera.ui.components.squarebutton.SQUARE_BUTTON_SIZE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraOverlayInsetsTest {

    @Test
    fun tallWindow_anchorsTheModeStripAboveTheWideFrameEdge() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 360.dp, height = 800.dp),
            topBarHeight = 48.dp,
            previewBounds = DpRect(left = 0.dp, top = 48.dp, right = 360.dp, bottom = 528.dp),
            bottomWindowInset = 24.dp,
        )

        val wide = insets.copy(
            previewBounds = DpRect(left = 0.dp, top = 48.dp, right = 360.dp, bottom = 688.dp),
        )
        val layout = layoutFor(insets)

        assertEquals(CaptureButtonSize.Regular.diameter, layout.shutterRow.shutterDiameter)
        assertTrue(insets.previewBottomInset > layout.shutterRowTopInset)
        assertTrue(layout.modeStripBottomInset > wide.previewBottomInset)
        assertTrue(wide.previewBottomInset > layout.settingsRowTopInset)
        assertSameControlPositions(expected = layout, actual = layoutFor(wide))
    }

    @Test
    fun largeDisplayAndFont_keepEveryRowFixedAcrossFrameChanges() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 320.dp, height = 711.dp),
            topBarHeight = 58.dp,
            previewBounds = DpRect(left = 0.dp, top = 58.dp, right = 320.dp, bottom = 485.dp),
            bottomWindowInset = 24.dp,
        )
        val wide = insets.copy(
            previewBounds = DpRect(left = 0.dp, top = 58.dp, right = 320.dp, bottom = 627.dp),
        )
        val rebinding = insets.copy(
            previewBounds = DpRect(left = 0.dp, top = 0.dp, right = 0.dp, bottom = 0.dp),
        )
        val layout = layoutFor(insets = insets, modeStripHeight = 52.dp)

        assertTrue(layout.shutterRow.shutterDiameter >= SQUARE_BUTTON_SIZE + 20.dp)
        assertTrue(layout.shutterRow.shutterDiameter < CaptureButtonSize.Regular.diameter)
        assertEquals(insets.previewBounds, insets.visiblePreviewBounds)
        assertTrue(insets.previewBottomInset > layout.shutterRowTopInset)
        assertTrue(layout.modeStripBottomInset > wide.previewBottomInset)
        assertTrue(wide.previewBottomInset > layout.settingsRowTopInset)
        assertSameControlPositions(
            expected = layout,
            actual = layoutFor(insets = wide, modeStripHeight = 52.dp),
        )
        assertSameControlPositions(
            expected = layout,
            actual = layoutFor(insets = rebinding, modeStripHeight = 52.dp),
        )
    }

    @Test
    fun changingAspectRatio_usesTheFullPreviewAndKeepsTheRowsAligned() {
        val standard = CameraOverlayInsets(
            windowSize = DpSize(width = 411.dp, height = 914.dp),
            topBarHeight = 74.dp,
            previewBounds = DpRect(left = 0.dp, top = 74.dp, right = 411.dp, bottom = 622.dp),
            bottomWindowInset = 24.dp,
        )
        val wide = standard.copy(
            previewBounds = DpRect(left = 0.dp, top = 74.dp, right = 411.dp, bottom = 805.dp),
        )
        val layout = layoutFor(standard)

        assertEquals(standard.previewBounds, standard.visiblePreviewBounds)
        assertEquals(wide.previewBounds, wide.visiblePreviewBounds)
        assertTrue(standard.previewBottomInset > layout.shutterRowTopInset)
        assertTrue(layout.modeStripBottomInset > wide.previewBottomInset)
        assertTrue(wide.previewBottomInset > layout.settingsRowTopInset)
        assertSameControlPositions(expected = layout, actual = layoutFor(wide))
    }

    @Test
    fun shortWidePreview_placesAllTheControlsAboveTheNavigationArea() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 320.dp, height = 560.dp),
            topBarHeight = 54.dp,
            previewBounds = DpRect(left = 0.dp, top = 54.dp, right = 320.dp, bottom = 623.dp),
            bottomWindowInset = 24.dp,
        )
        val layout = layoutFor(insets)

        assertEquals(0.dp, insets.visiblePreviewBounds.left)
        assertEquals(320.dp, insets.visiblePreviewBounds.right)
        assertEquals(536.dp, insets.visiblePreviewBounds.bottom)
        assertTrue(insets.previewBottomInset < layout.settingsRowBottomInset)
        assertTrue(layout.modeStripBottomInset > layout.settingsRowTopInset)
        assertSameControlPositions(
            expected = layout,
            actual = layoutFor(
                insets.copy(
                    previewBounds = DpRect(
                        left = 0.dp,
                        top = 54.dp,
                        right = 320.dp,
                        bottom = 481.dp,
                    ),
                ),
            ),
        )
    }

    @Test
    fun modeStripScrim_startsAboveTheStripAndStaysWithinTheVisiblePreview() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 320.dp, height = 560.dp),
            bottomWindowInset = 24.dp,
            previewBounds = DpRect(left = 8.dp, top = 48.dp, right = 312.dp, bottom = 623.dp),
        )

        assertEquals(
            DpRect(left = 8.dp, top = 396.dp, right = 312.dp, bottom = 536.dp),
            insets.modeStripScrimBounds(modeStripTopInset = 100.dp),
        )
        assertEquals(
            insets.visiblePreviewBounds,
            insets.modeStripScrimBounds(modeStripTopInset = 520.dp),
        )
        assertNull(insets.modeStripScrimBounds(modeStripTopInset = 24.dp))
    }

    @Test
    fun previewBehindNavigationArea_hasNoVisibleHeightOrScrim() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 320.dp, height = 560.dp),
            bottomWindowInset = 24.dp,
            previewBounds = DpRect(left = 0.dp, top = 550.dp, right = 320.dp, bottom = 623.dp),
        )

        assertEquals(550.dp, insets.visiblePreviewBounds.bottom)
        assertEquals(10.dp, insets.previewBottomInset)
        assertNull(insets.modeStripScrimBounds(modeStripTopInset = 100.dp))
    }

    @Test
    fun shortFourThreePreview_keepsTheFrameAndMovesBothRowsOverIt() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 320.dp, height = 560.dp),
            topBarHeight = 54.dp,
            previewBounds = DpRect(left = 0.dp, top = 54.dp, right = 320.dp, bottom = 481.dp),
            bottomWindowInset = 24.dp,
        )
        val layout = layoutFor(insets)

        assertEquals(insets.previewBounds, insets.visiblePreviewBounds)
        assertTrue(insets.previewBottomInset < layout.modeStripBottomInset)
        assertTrue(insets.previewBottomInset > layout.settingsRowTopInset)
        assertTrue(layout.settingsRowBottomInset > insets.bottomWindowInset)
        assertEquals(
            OVERLAY_ICON_BUTTON_SIZE,
            layout.settingsRowTopInset - layout.settingsRowBottomInset,
        )
        assertTrue(layout.modeStripBottomInset > layout.settingsRowTopInset)
        assertTrue(layout.shutterRowBottomInset > layout.modeStripTopInset)
    }

    @Test
    fun shortWindowWithLargeLabels_leavesRoomForThePreviewControls() {
        val insets = CameraOverlayInsets(
            windowSize = DpSize(width = 360.dp, height = 320.dp),
            topBarHeight = 48.dp,
            previewBounds = DpRect(left = 88.dp, top = 48.dp, right = 272.dp, bottom = 295.dp),
            bottomWindowInset = 24.dp,
        )
        val layout = layoutFor(insets = insets, modeStripHeight = 64.dp)

        assertTrue(layout.shutterRow.shutterDiameter > SQUARE_BUTTON_SIZE)
        assertTrue(layout.shutterRow.shutterDiameter < CaptureButtonSize.Regular.diameter)
        assertEquals(64.dp, layout.modeStripTopInset - layout.modeStripBottomInset)
        val spaceAboveShutter = insets.windowSize.height - layout.shutterRowTopInset
        assertTrue(spaceAboveShutter - insets.previewBounds.top > RULER_SIZE.height)
    }

    private fun layoutFor(
        insets: CameraOverlayInsets,
        modeStripHeight: Dp = OVERLAY_ICON_BUTTON_SIZE,
    ): CaptureControlsLayout {
        return insets.captureControlsLayout(modeStripHeight)
    }

    private fun assertSameControlPositions(
        expected: CaptureControlsLayout,
        actual: CaptureControlsLayout,
    ) {
        assertEquals(expected.shutterRow, actual.shutterRow)
        assertEquals(expected.shutterRowBottomInset, actual.shutterRowBottomInset)
        assertEquals(expected.modeStripBottomInset, actual.modeStripBottomInset)
        assertEquals(expected.settingsRowBottomInset, actual.settingsRowBottomInset)
        assertEquals(expected.zoomControlsBottomInset, actual.zoomControlsBottomInset)
    }
}
