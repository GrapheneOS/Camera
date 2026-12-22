package app.grapheneos.camera.ui.previewoverlays.screen.delegate

import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.camera.model.CameraZoomEvent
import app.grapheneos.camera.data.camera.session.ZoomControl
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapperImpl
import app.grapheneos.camera.testutil.MainDispatcherRule
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewContentState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import io.mockk.every
import io.mockk.mockk
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ZoomDelegateKeyTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ratios = mutableListOf<Float>()
    private val control = mockk<ZoomControl>(relaxed = true) {
        every { zoom } returns CameraZoom(
            zoomRatio = 1f,
            linearZoom = 0f,
            minZoomRatio = 0.5f,
            maxZoomRatio = 8f,
        )
        every { events } returns MutableSharedFlow<CameraZoomEvent>()
        every { lensFacing } returns LensFacing.BACK
        every {
            setZoomRatio(
                zoomRatio = capture(ratios),
                lensFacing = any(),
            )
        } returns Unit
    }
    private val stateHolder = StateHolder(
        initial = PreviewOverlaysState(
            previewContent = PreviewContentState(isPreviewStreaming = true),
            settings = CameraSettings(volumeKeyAction = VolumeKeyAction.ZOOM),
        ),
    )
    private val delegate = ZoomDelegateImpl(
        zoomControl = control,
        zoomPresetsMapper = ZoomPresetsMapperImpl(),
        recommendedTimeouts = { timeout -> timeout },
    )

    @Test
    fun shortPresses_stepToTheNextStopOnRelease() {
        runTest {
            trackZoom()

            delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(ZoomKey.VOLUME_UP))
            runCurrent()
            assertEquals(emptyList<Float>(), ratios)
            assertTrue(stateHolder.state.value.zoom.isExpanded)

            release(ZoomKey.VOLUME_UP)
            press(ZoomKey.VOLUME_UP)
            press(ZoomKey.VOLUME_DOWN)
            press(ZoomKey.VOLUME_DOWN)
            press(ZoomKey.VOLUME_DOWN)
            press(ZoomKey.VOLUME_DOWN)

            assertEquals(listOf(2f, 8f, 2f, 1f, 0.5f), ratios)
            assertTrue(stateHolder.state.value.zoom.isExpanded)
        }
    }

    @Test
    fun aHeldKey_zoomsGraduallyFromTheCurrentRatioWithoutAPreset() {
        runTest {
            trackZoom()

            hold(ZoomKey.VOLUME_UP)
            advanceTimeBy(500.milliseconds)
            release(ZoomKey.VOLUME_UP)
            advanceTimeBy(1.seconds)
            runCurrent()

            assertTrue(ratios.size > 1)
            assertTrue(ratios.first() > 1f && ratios.first() < 1.1f)
            assertTrue(ratios.zipWithNext().all { (previous, next) -> next > previous })
            assertEquals(sqrt(2f), ratios.last(), HELD_RATIO_TOLERANCE)
        }
    }

    @Test
    fun aHeldKey_stopsAtTheEndOfTheRange() {
        runTest {
            trackZoom()

            hold(ZoomKey.VOLUME_DOWN)
            advanceTimeBy(2.seconds)
            val steps = ratios.size
            advanceTimeBy(1.seconds)

            assertEquals(0.5f, ratios.last())
            assertEquals(steps, ratios.size)
        }
    }

    @Test
    fun aHeldKey_keepsThePanelOpenUntilReleased() {
        runTest {
            trackZoom()

            hold(ZoomKey.VOLUME_UP)
            advanceTimeBy(5.seconds)
            assertTrue(stateHolder.state.value.zoom.isExpanded)

            release(ZoomKey.VOLUME_UP)
            advanceTimeBy(2.seconds)
            runCurrent()

            assertFalse(stateHolder.state.value.zoom.isExpanded)
        }
    }

    @Test
    fun theOtherKey_takesOverAndTheFirstReleaseIsIgnored() {
        runTest {
            trackZoom()

            delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(ZoomKey.VOLUME_UP))
            delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(ZoomKey.VOLUME_DOWN))
            delegate.onAction(ZoomAction.ZoomKeyEvent.LongPressed(ZoomKey.VOLUME_UP))
            release(ZoomKey.VOLUME_UP)
            advanceTimeBy(1.seconds)
            assertEquals(emptyList<Float>(), ratios)

            release(ZoomKey.VOLUME_DOWN)
            runCurrent()

            assertEquals(listOf(0.5f), ratios)
        }
    }

    @Test
    fun anotherVolumeKeySetting_leavesTheZoomAlone() {
        runTest {
            trackZoom()
            setVolumeKeyAction(VolumeKeyAction.SHUTTER)

            hold(ZoomKey.VOLUME_UP)
            advanceTimeBy(1.seconds)
            release(ZoomKey.VOLUME_UP)
            runCurrent()

            assertEquals(emptyList<Float>(), ratios)
        }
    }

    @Test
    fun zoomKeys_zoomWhateverTheVolumeKeySetting() {
        runTest {
            trackZoom()
            setVolumeKeyAction(VolumeKeyAction.SHUTTER)

            press(ZoomKey.ZOOM_IN)
            press(ZoomKey.ZOOM_OUT)

            assertEquals(listOf(2f, 1f), ratios)
        }
    }

    @Test
    fun aPressOutOfTheWideAngleCamera_stopsAtThePrimaryOne() {
        runTest {
            trackZoom()
            delegate.onAction(ZoomAction.RatioChanged(ratio = 0.6f))

            press(ZoomKey.ZOOM_IN)

            assertEquals(listOf(0.6f, 1f), ratios)
        }
    }

    private fun TestScope.press(key: ZoomKey) {
        delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(key))
        release(key)
        runCurrent()
    }

    private fun hold(key: ZoomKey) {
        delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(key))
        delegate.onAction(ZoomAction.ZoomKeyEvent.LongPressed(key))
    }

    private fun release(key: ZoomKey) {
        delegate.onAction(ZoomAction.ZoomKeyEvent.Released(key))
    }

    private fun setVolumeKeyAction(action: VolumeKeyAction) {
        stateHolder.update { state ->
            state.copy(settings = CameraSettings(volumeKeyAction = action))
        }
    }

    private fun TestScope.trackZoom() {
        delegate.bind(stateHolder)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { delegate.trackZoom() }
        runCurrent()
    }

    private companion object {
        private const val HELD_RATIO_TOLERANCE = 0.05f
    }
}
