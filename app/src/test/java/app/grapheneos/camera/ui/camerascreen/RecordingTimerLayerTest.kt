package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.core.theme.CameraTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w400dp-h800dp")
class RecordingTimerLayerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val insets = CameraOverlayInsets(
        windowSize = DpSize(width = 360.dp, height = 720.dp),
        topBarHeight = 60.dp,
        bottomWindowInset = 24.dp,
        previewBounds = DpRect(left = 18.dp, top = 60.dp, right = 330.dp, bottom = 740.dp),
    )
    private val layout = CaptureControlsLayout(
        windowSize = insets.windowSize,
        topBarHeight = insets.topBarHeight,
        bottomWindowInset = insets.bottomWindowInset,
        modeStripHeight = 48.dp,
    )
    private var timerVisible by mutableStateOf(true)

    @Test
    fun portrait_centersTheTimerInTheModeStrip() {
        setContent(degrees = 0f)

        val timer = timerBounds()
        with(composeRule.density) {
            val centerY = insets.windowSize.height - layout.modeStripBottomInset -
                layout.modeStripHeight / 2
            assertEquals(180.dp.toPx(), timer.center.x, 1f)
            assertEquals(centerY.toPx(), timer.center.y, 1f)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun portrait_drawsTheTimerAboveQuickSettings() {
        setContent(degrees = 0f, showQuickSettings = true)

        assertNotEquals(SHEET_COLOR, overlayColorAt(timerBounds().center))
    }

    @Test
    fun clockwiseRotation_putsTheTimerAtTheLeftPreviewEdge() {
        setContent(degrees = 90f)

        val timer = timerBounds()
        with(composeRule.density) {
            assertEquals(30.dp.toPx(), timer.left, 1f)
            assertEquals(378.dp.toPx(), timer.center.y, 1f)
        }
    }

    @Test
    fun counterclockwiseRotation_putsTheTimerAtTheRightPreviewEdgeInRtl() {
        setContent(
            degrees = 270f,
            layoutDirection = LayoutDirection.Rtl,
        )

        val timer = timerBounds()
        with(composeRule.density) {
            assertEquals(318.dp.toPx(), timer.right, 1f)
            assertEquals(378.dp.toPx(), timer.center.y, 1f)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun stoppingRecording_keepsTheElapsedTimeAndPositionUntilTheExitFinishes() {
        setContent(degrees = 90f, showQuickSettings = true)

        val initialPosition = timerBounds().center
        assertEquals(SHEET_COLOR, overlayColorAt(initialPosition))
        val timer = composeRule.onNodeWithText("00:12")
        val clock = composeRule.mainClock
        clock.autoAdvance = false
        try {
            composeRule.runOnIdle { timerVisible = false }
            clock.advanceTimeBy(80)
            val exitingPosition = timerBounds().center
            assertEquals(initialPosition.x, exitingPosition.x, 1f)
            assertEquals(initialPosition.y, exitingPosition.y, 1f)
            assertEquals(SHEET_COLOR, overlayColorAt(exitingPosition))
        } finally {
            clock.autoAdvance = true
        }

        timer.assertDoesNotExist()
    }

    private fun setContent(
        degrees: Float,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        showQuickSettings: Boolean = false,
    ) {
        composeRule.setContent {
            CameraTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    Box(
                        modifier = Modifier
                            .size(size = insets.windowSize)
                            .testTag(OVERLAY_TAG),
                    ) {
                        RecordingTimerLayer(
                            recording = RecordingUiModel(
                                duration = when {
                                    timerVisible -> 12.seconds
                                    else -> 0.seconds
                                },
                                timerVisible = timerVisible,
                            ),
                            rotationDegrees = when {
                                timerVisible -> degrees
                                else -> 0f
                            },
                            insets = insets,
                            layout = layout,
                        )
                        if (showQuickSettings) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(color = SHEET_COLOR),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun timerBounds(): Rect {
        return composeRule.onNodeWithText("00:12").fetchSemanticsNode().boundsInRoot
    }

    private fun overlayColorAt(position: Offset): Color {
        val overlay = composeRule.onNodeWithTag(OVERLAY_TAG)
        val localPosition = position - overlay.fetchSemanticsNode().boundsInRoot.topLeft
        val pixels = overlay.captureToImage().toPixelMap()
        return pixels[localPosition.x.roundToInt(), localPosition.y.roundToInt()]
    }

    private companion object {
        const val OVERLAY_TAG = "Camera overlay"
        val SHEET_COLOR = Color.Blue
    }
}
