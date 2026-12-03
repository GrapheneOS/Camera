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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ZoomDelegateRecordingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val control = mockk<ZoomControl>(relaxed = true) {
        every { zoom } returns CameraZoom(
            zoomRatio = 1f,
            linearZoom = 0f,
            minZoomRatio = 0.5f,
            maxZoomRatio = 8f,
        )
        every { events } returns MutableSharedFlow<CameraZoomEvent>()
        every { lensFacing } returns LensFacing.BACK
        coEvery { animateZoomRatio(any()) } coAnswers { awaitCancellation() }
    }
    private val stateHolder = StateHolder(
        initial = PreviewOverlaysState(
            previewContent = PreviewContentState(
                isPreviewStreaming = true,
                isRecording = true,
            ),
            settings = CameraSettings(volumeKeyAction = VolumeKeyAction.ZOOM),
        ),
    )
    private val delegate = ZoomDelegateImpl(
        zoomControl = control,
        zoomPresetsMapper = ZoomPresetsMapperImpl(),
        recommendedTimeouts = { timeout -> timeout },
    )

    @Test
    fun volumeKey_whileRecording_movesToTheNextStopSmoothly() {
        runTest {
            trackZoom()

            delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(ZoomKey.VOLUME_UP))
            delegate.onAction(ZoomAction.ZoomKeyEvent.Released(ZoomKey.VOLUME_UP))
            runCurrent()

            coVerify { control.animateZoomRatio(2f) }
            verify(exactly = 0) { control.setZoomRatio(zoomRatio = any(), lensFacing = any()) }
        }
    }

    @Test
    fun heldVolumeKey_whileRecording_takesItsSmallStepsWithoutAnimating() {
        runTest {
            trackZoom()

            delegate.onAction(ZoomAction.ZoomKeyEvent.Pressed(ZoomKey.VOLUME_UP))
            delegate.onAction(ZoomAction.ZoomKeyEvent.LongPressed(ZoomKey.VOLUME_UP))
            advanceTimeBy(100.milliseconds)

            verify(atLeast = 2) { control.setZoomRatio(zoomRatio = any(), lensFacing = any()) }
            coVerify(exactly = 0) { control.animateZoomRatio(any()) }
        }
    }

    private fun TestScope.trackZoom() {
        delegate.bind(stateHolder)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { delegate.trackZoom() }
        runCurrent()
    }
}
