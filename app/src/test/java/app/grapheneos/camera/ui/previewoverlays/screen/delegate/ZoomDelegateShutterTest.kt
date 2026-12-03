package app.grapheneos.camera.ui.previewoverlays.screen.delegate

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.camera.model.CameraZoomEvent
import app.grapheneos.camera.data.camera.session.ZoomControl
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapperImpl
import app.grapheneos.camera.testutil.MainDispatcherRule
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewContentState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ZoomDelegateShutterTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private var cameraZoom = CameraZoom(
        zoomRatio = 1f,
        linearZoom = 0f,
        minZoomRatio = 0.5f,
        maxZoomRatio = 64f,
    )
    private val events = MutableSharedFlow<CameraZoomEvent>()
    private val control = mockk<ZoomControl>(relaxed = true) {
        every { zoom } answers { cameraZoom }
        every { events } returns this@ZoomDelegateShutterTest.events
        every { lensFacing } returns LensFacing.BACK
    }
    private val stateHolder = StateHolder(
        initial = PreviewOverlaysState(
            previewContent = PreviewContentState(isPreviewStreaming = true),
        ),
    )
    private val delegate = ZoomDelegateImpl(
        zoomControl = control,
        zoomPresetsMapper = ZoomPresetsMapperImpl(),
        recommendedTimeouts = { timeout -> timeout },
    )

    @Test
    fun dragging_zoomsFromThePreviewCenterToTheBottomWithoutExpandingTheControl() {
        runTest {
            cameraZoom = cameraZoom.copy(zoomRatio = 2f)
            trackZoom()
            setHeld(isHeld = true)

            drag(offset = -240.dp)
            drag(offset = 0.dp)
            drag(offset = 80.dp)

            assertZoomedTo(64f, 1f, 0.5f)
            assertFalse(stateHolder.state.value.zoom.isExpanded)
        }
    }

    @Test
    fun delayedCameraFeedback_keepsTheInitialZoomAndCalibration() {
        runTest {
            cameraZoom = cameraZoom.copy(zoomRatio = 4f)
            trackZoom()
            setHeld(isHeld = true)
            drag(offset = -120.dp)
            events.emit(CameraZoomEvent.Changed)
            runCurrent()

            drag(offset = 0.dp)

            assertZoomedTo(16f, 2f)
        }
    }

    @Test
    fun theInitialZoom_isTakenWhenTheHoldIsAccepted() {
        runTest {
            trackZoom()
            setHeld(isHeld = true)
            cameraZoom = cameraZoom.copy(zoomRatio = 3f)
            events.emit(CameraZoomEvent.Changed)
            runCurrent()

            drag(offset = -120.dp)

            assertZoomedTo(8f)
        }
    }

    @Test
    fun zoomLoadedDuringAHold_isTakenAsTheInitialZoom() {
        runTest {
            setHeld(isHeld = true)
            trackZoom()
            cameraZoom = cameraZoom.copy(zoomRatio = 3f)
            events.emit(CameraZoomEvent.Changed)
            runCurrent()

            drag(offset = 0.dp)

            assertZoomedTo(1f)
            assertZoomCount(1)
        }
    }

    @Test
    fun anotherZoomInputDuringAHold_letsTheDragContinueFromItsZoom() {
        runTest {
            trackZoom()
            setHeld(isHeld = true)
            drag(offset = -120.dp)
            delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(ZoomKey.ZOOM_OUT))
            delegate.onAction(ZoomAction.ZoomKeyEvent.Released(ZoomKey.ZOOM_OUT))

            drag(offset = -120.dp)
            drag(offset = -240.dp)

            assertZoomedTo(8f, 2f, 2f, 16f)
        }
    }

    @Test
    fun pausing_endsTheGestureAndIgnoresQueuedMovement() {
        runTest {
            trackZoom()
            setHeld(isHeld = true)
            drag(offset = -120.dp)

            delegate.onScreenPaused()
            drag(offset = -240.dp)

            assertNull(stateHolder.state.value.zoom.shutterZoom)
            assertZoomCount(1)
        }
    }

    @Test
    fun aStillFinger_keepsItsZoom() {
        runTest {
            trackZoom()
            setHeld(isHeld = true)
            drag(offset = -120.dp)
            val zoom = stateHolder.state.value.zoom

            advanceTimeBy(10.seconds)
            runCurrent()

            assertEquals(zoom, stateHolder.state.value.zoom)
            assertZoomedTo(8f)
            assertZoomCount(1)
        }
    }

    @Test
    fun anUnacceptedHoldOrAFixedZoom_leavesTheCameraAlone() {
        runTest {
            trackZoom()
            drag(offset = -160.dp)
            setHeld(isHeld = true)
            cameraZoom = cameraZoom.copy(
                minZoomRatio = 1f,
                maxZoomRatio = 1f,
            )
            events.emit(CameraZoomEvent.Loaded)
            runCurrent()
            drag(offset = -160.dp)

            assertZoomCount(0)
        }
    }

    @Test
    fun endingAHold_ignoresFurtherMovementAndTheNextHoldTakesItsOwnZoom() {
        runTest {
            trackZoom()
            setHeld(isHeld = true)
            drag(offset = -120.dp)
            setHeld(isHeld = false)
            drag(offset = -240.dp)
            cameraZoom = cameraZoom.copy(zoomRatio = 3f)
            events.emit(CameraZoomEvent.Changed)
            runCurrent()
            setHeld(isHeld = true)
            drag(offset = 0.dp)

            assertZoomedTo(8f, 3f)
            assertZoomCount(2)
        }
    }

    @Test
    fun acceptingAHold_cancelsAPresetTransitionAndCollapsesTheControl() {
        runTest {
            var isCancelled = false
            coEvery { control.animateZoomRatio(any()) } coAnswers {
                try {
                    awaitCancellation()
                } finally {
                    isCancelled = true
                }
            }
            trackZoom()
            delegate.onAction(ZoomAction.Expanded)
            delegate.onAction(ZoomAction.PresetSelected(ratio = 2f))
            coVerify(exactly = 1) { control.animateZoomRatio(2f) }

            setHeld(isHeld = true)
            runCurrent()

            assertFalse(stateHolder.state.value.zoom.isExpanded)
            assertNull(stateHolder.state.value.zoom.pendingPreset)
            assertTrue(isCancelled)
        }
    }

    private fun drag(offset: Dp) {
        delegate.onAction(
            ZoomAction.ShutterDragged(
                offset = offset,
                upwardTravel = UPWARD_TRAVEL,
                downwardTravel = DOWNWARD_TRAVEL,
            ),
        )
    }

    private fun setHeld(isHeld: Boolean) {
        stateHolder.update { previous ->
            val current = previous.copy(
                previewContent = previous.previewContent?.copy(
                    isRecordingHeldOnShutter = isHeld,
                    controlsHidden = isHeld,
                ),
            )
            current.copy(
                zoom = delegate.zoomAfterChange(
                    previous = previous,
                    current = current,
                ),
            )
        }
    }

    private fun assertZoomedTo(vararg ratios: Float) {
        verifyOrder {
            ratios.forEach { ratio ->
                control.setZoomRatio(
                    zoomRatio = ratio,
                    lensFacing = LensFacing.BACK,
                )
            }
        }
    }

    private fun assertZoomCount(count: Int) {
        verify(exactly = count) {
            control.setZoomRatio(
                zoomRatio = any(),
                lensFacing = any(),
            )
        }
    }

    private fun TestScope.trackZoom() {
        delegate.bind(stateHolder)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { delegate.trackZoom() }
        runCurrent()
    }

    private companion object {
        private val UPWARD_TRAVEL = 240.dp
        private val DOWNWARD_TRAVEL = 80.dp
    }
}
