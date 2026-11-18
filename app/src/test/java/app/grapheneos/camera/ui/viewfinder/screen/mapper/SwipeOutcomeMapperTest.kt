package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeDirection
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeOutcome
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderModeStripState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SwipeOutcomeMapperTest {

    private val mapper = SwipeOutcomeMapperImpl()
    private val interactionsMapper = ViewfinderInteractionsMapperImpl()

    private val photoState = ViewfinderState(
        mode = CameraMode.CAMERA,
        requiresVideoModeOnly = false,
        showsCameraModeTabs = true,
    )

    @Test
    fun sidewaysSwipes_moveAcrossTheModeTabs() {
        assertEquals(
            SwipeOutcome.SelectAdjacentMode(offset = 1),
            outcome(direction = SwipeDirection.LEFT, state = photoState),
        )
        assertEquals(
            SwipeOutcome.SelectAdjacentMode(offset = -1),
            outcome(direction = SwipeDirection.RIGHT, state = photoState),
        )
    }

    @Test
    fun swipeUp_outsideQrMode_doesNothing() {
        assertNull(outcome(direction = SwipeDirection.UP, state = photoState))
    }

    @Test
    fun swipeDown_switchesTheLens() {
        assertEquals(
            SwipeOutcome.SwitchLens,
            outcome(direction = SwipeDirection.DOWN, state = photoState),
        )
    }

    @Test
    fun swipeDown_duringAModeSwitchOrInQrMode_doesNothing() {
        val states = listOf(
            photoState.copy(modeStrip = ViewfinderModeStripState(isSwitchPending = true)),
            photoState.copy(mode = CameraMode.QR_SCAN),
        )

        states.forEach { state ->
            assertNull(outcome(direction = SwipeDirection.DOWN, state = state))
        }
    }

    @Test
    fun sidewaysSwipes_whileTheSettingsAreOpen_doNotChangeTheMode() {
        val open = photoState.copy(isSettingsPanelOpen = true)

        assertNull(outcome(direction = SwipeDirection.LEFT, state = open))
    }

    @Test
    fun swipeUp_inQrMode_offersTheFormatsUnlessAllAreScanned() {
        val qrState = photoState.copy(mode = CameraMode.QR_SCAN)
        val scanningAll = qrState.copy(settings = CameraSettings(scanAllCodes = true))

        assertEquals(
            SwipeOutcome.ShowQrFormats,
            outcome(direction = SwipeDirection.UP, state = qrState),
        )
        assertNull(outcome(direction = SwipeDirection.UP, state = scanningAll))
    }

    @Test
    fun swipes_fromTheStartOfARecording_doNothing() {
        val operations = listOf(VideoRecordingState.Starting(), VideoRecordingState.Recording())

        operations.forEach { operation ->
            val recording = photoState.copy(
                recording = ViewfinderRecordingState(operation = operation),
            )

            SwipeDirection.entries.forEach { direction ->
                assertNull(outcome(direction = direction, state = recording))
            }
        }
    }

    @Test
    fun swipes_duringTheSelfTimer_doNothing() {
        val counting = photoState.copy(
            capture = ViewfinderCaptureState(selfTimer = COUNTDOWN),
        )

        SwipeDirection.entries.forEach { direction ->
            assertNull(outcome(direction = direction, state = counting))
        }
    }

    @Test
    fun sidewaysSwipes_withoutModeTabs_doNothing() {
        val withoutTabs = photoState.copy(showsCameraModeTabs = false)

        assertNull(outcome(direction = SwipeDirection.LEFT, state = withoutTabs))
    }

    private fun outcome(
        direction: SwipeDirection,
        state: ViewfinderState,
    ): SwipeOutcome? {
        return mapper.map(
            direction = direction,
            state = state,
            interactions = interactionsMapper.map(state),
        )
    }

    private companion object {
        val COUNTDOWN = SelfTimerState.Running(remaining = 3.seconds, total = 3.seconds)
    }
}
