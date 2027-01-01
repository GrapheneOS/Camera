package app.grapheneos.camera.ui.viewfinder.screen.mapper

import androidx.core.graphics.createBitmap
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.domain.capture.model.PictureTakerState
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.input.CaptureControl
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderSessionState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderInteractionsMapperTest {

    private val mapper: ViewfinderInteractionsMapper = ViewfinderInteractionsMapperImpl()

    @Test
    fun anIdleCamera_allowsEveryControl() {
        assertEquals(
            ViewfinderInteractions(
                canSwitchMode = true,
                canSwitchLens = true,
                canOpenGallery = true,
                canOpenQuickSettings = true,
                canOpenCameraSettings = true,
                canCancelCaptureSession = false,
                canStartQuickVideo = true,
                captureControl = CaptureControl.TAKE_PICTURE,
            ),
            mapper.map(state()),
        )
    }

    @Test
    fun aStartingRecording_canOnlyBeStoppedOrHaveItsSessionCancelled() {
        val starting = state(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            operation = VideoRecordingState.Starting(),
        )

        assertEquals(
            ViewfinderInteractions(
                canSwitchMode = false,
                canSwitchLens = false,
                canOpenGallery = false,
                canOpenQuickSettings = true,
                canOpenCameraSettings = false,
                canCancelCaptureSession = true,
                canStartQuickVideo = false,
                captureControl = CaptureControl.STOP_RECORDING,
            ),
            mapper.map(starting),
        )
    }

    @Test
    fun aCountdown_shutsTheQuickSettingsButNotTheCameraSettings() {
        val counting = state(
            settings = CameraSettings(selfTimerDuration = 5.seconds),
            capture = ViewfinderCaptureState(
                selfTimer = SelfTimerState.Running(remaining = 3.seconds, total = 5.seconds),
            ),
        )

        assertEquals(
            ViewfinderInteractions(
                canSwitchMode = false,
                canSwitchLens = false,
                canOpenGallery = false,
                canOpenQuickSettings = false,
                canOpenCameraSettings = true,
                canCancelCaptureSession = false,
                canStartQuickVideo = false,
                captureControl = CaptureControl.CANCEL_SELF_TIMER,
            ),
            mapper.map(counting),
        )
    }

    @Test
    fun aCountdown_whoseTimerWasTurnedOff_isStillCancelled() {
        val counting = state(capture = ViewfinderCaptureState(selfTimer = COUNTDOWN))

        assertEquals(CaptureControl.CANCEL_SELF_TIMER, mapper.map(counting).captureControl)
    }

    @Test
    fun aResultUnderReview_isConfirmedAndKeepsTheCameraWhereItIs() {
        val reviewing = state(
            isCaptureSession = true,
            capture = ViewfinderCaptureState(
                result = ViewfinderCaptureResult.Photo(image = createBitmap(1, 1)),
            ),
        )

        assertEquals(
            ViewfinderInteractions(
                canSwitchMode = false,
                canSwitchLens = false,
                canOpenGallery = false,
                canOpenQuickSettings = false,
                canOpenCameraSettings = true,
                canCancelCaptureSession = true,
                canStartQuickVideo = false,
                captureControl = CaptureControl.CONFIRM_RESULT,
            ),
            mapper.map(reviewing),
        )
    }

    @Test
    fun qrMode_keepsTheLensAndTheQuickSettingsShut() {
        assertEquals(
            ViewfinderInteractions(
                canSwitchMode = true,
                canSwitchLens = false,
                canOpenGallery = true,
                canOpenQuickSettings = false,
                canOpenCameraSettings = true,
                canCancelCaptureSession = false,
                canStartQuickVideo = false,
                captureControl = CaptureControl.TOGGLE_TORCH,
            ),
            mapper.map(state(mode = CameraMode.QR_SCAN)),
        )
    }

    @Test
    fun captureControl_followsTheCategoryOfEveryMode() {
        val controls = CameraMode.entries.associateWith { mode ->
            mapper.map(state(mode = mode)).captureControl
        }

        assertEquals(
            mapOf(
                CameraMode.QR_SCAN to CaptureControl.TOGGLE_TORCH,
                CameraMode.AUTO to CaptureControl.TAKE_PICTURE,
                CameraMode.FACE_RETOUCH to CaptureControl.TAKE_PICTURE,
                CameraMode.PORTRAIT to CaptureControl.TAKE_PICTURE,
                CameraMode.NIGHT to CaptureControl.TAKE_PICTURE,
                CameraMode.HDR to CaptureControl.TAKE_PICTURE,
                CameraMode.PHOTO to CaptureControl.TAKE_PICTURE,
                CameraMode.VIDEO to CaptureControl.START_RECORDING,
                CameraMode.MANUAL to CaptureControl.TAKE_PICTURE,
            ),
            controls,
        )
    }

    @Test
    fun aSelfTimer_isStartedInsteadOfThePicture() {
        val timed = state(settings = CameraSettings(selfTimerDuration = 3.seconds))

        assertEquals(CaptureControl.START_SELF_TIMER, mapper.map(timed).captureControl)
    }

    @Test
    fun aPictureBeingTaken_holdsBackTheNextOneButNotTheStop() {
        val taking = ViewfinderCaptureState(picture = PictureTakerState(isTaking = true))
        val snapshot = state(
            mode = CameraMode.VIDEO,
            capture = taking,
            operation = VideoRecordingState.Recording(),
        )

        assertEquals(CaptureControl.NONE, mapper.map(state(capture = taking)).captureControl)
        assertEquals(CaptureControl.STOP_RECORDING, mapper.map(snapshot).captureControl)
    }

    @Test
    fun quickVideo_needsAVideoBoundBesideThePhoto() {
        val unsupported = state(canRecord = false)

        assertFalse(mapper.map(unsupported).canStartQuickVideo)
    }

    @Test
    fun quickVideo_isNotOfferedInACaptureSession() {
        val session = state(isCaptureSession = true)

        assertFalse(mapper.map(session).canStartQuickVideo)
    }

    @Test
    fun quickVideo_isOfferedWithASelfTimerSet() {
        val timed = state(settings = CameraSettings(selfTimerDuration = 3.seconds))

        assertTrue(mapper.map(timed).canStartQuickVideo)
    }

    @Test
    fun quickVideo_waitsForAPictureBeingTaken() {
        val picture = PictureTakerState(isTaking = true)
        val taking = state(capture = ViewfinderCaptureState(picture = picture))

        assertFalse(mapper.map(taking).canStartQuickVideo)
    }

    @Test
    fun aHeldShutter_offersNoCaptureControl() {
        val held = state(capture = ViewfinderCaptureState(isShutterHeld = true))

        assertEquals(CaptureControl.NONE, mapper.map(held).captureControl)
    }

    private fun state(
        mode: CameraMode = CameraMode.PHOTO,
        isCaptureSession: Boolean = false,
        settings: CameraSettings = CameraSettings(),
        capture: ViewfinderCaptureState = ViewfinderCaptureState(),
        operation: VideoRecordingState = VideoRecordingState.Idle,
        canRecord: Boolean = true,
    ): ViewfinderState {
        return ViewfinderState(
            mode = mode,
            requiresVideoModeOnly = false,
            isCaptureSession = isCaptureSession,
            settings = settings,
            session = ViewfinderSessionState(canRecord = canRecord),
            capture = capture,
            recording = ViewfinderRecordingState(operation = operation),
        )
    }

    private companion object {
        val COUNTDOWN = SelfTimerState.Running(remaining = 3.seconds, total = 3.seconds)
    }
}
