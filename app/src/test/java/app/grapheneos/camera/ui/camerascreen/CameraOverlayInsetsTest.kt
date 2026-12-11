package app.grapheneos.camera.ui.camerascreen

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraOverlayInsetsTest {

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
}
