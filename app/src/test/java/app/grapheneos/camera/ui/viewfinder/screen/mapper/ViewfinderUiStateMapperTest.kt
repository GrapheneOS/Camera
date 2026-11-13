package app.grapheneos.camera.ui.viewfinder.screen.mapper

import android.net.Uri
import androidx.core.graphics.createBitmap
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.GridType
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.RecordingPhase
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderSessionState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureResultUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderUiStateMapperTest {

    private val mapper: ViewfinderUiStateMapper = ViewfinderUiStateMapperImpl()

    @Test
    fun videoCaptureButton_stopsTheRecordingFromTheMomentItStarts() {
        val idle = map(mode = CameraMode.VIDEO)
        val starting = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.STARTING),
        )
        val recording = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertEquals(
            CaptureButtonKind.Video(isRecording = false),
            idle.shutterRow.captureButton.kind,
        )
        assertEquals(
            CaptureButtonKind.Video(isRecording = true),
            starting.shutterRow.captureButton.kind,
        )
        assertEquals(
            CaptureButtonKind.Video(isRecording = true),
            recording.shutterRow.captureButton.kind,
        )
    }

    @Test
    fun aCaptureResult_offersToConfirmOrRetakeIt() {
        val image = createBitmap(1, 1)
        val shown = map(
            capture = ViewfinderCaptureState(result = ViewfinderCaptureResult.Photo(image)),
        )

        assertEquals(CaptureButtonKind.Confirm, shown.shutterRow.captureButton.kind)
        assertEquals(StartButtonUiModel.Retake, shown.shutterRow.startButton)
        assertEquals(CaptureResultUiModel(visible = true, image = image), shown.captureResult)

        assertEquals(CaptureResultUiModel(), map().captureResult)
        assertEquals(CaptureButtonKind.Photo, map().shutterRow.captureButton.kind)
    }

    @Test
    fun aHeldShutter_staysOffTheScreen() {
        val held = map(capture = ViewfinderCaptureState(isShutterHeld = true))

        assertFalse(held.shutterRow.captureButton.visible)
        assertFalse(held.shutterRow.captureButton.enabled)
    }

    @Test
    fun captureSessions_doNotBlurTheLastFrame() {
        assertTrue(map().preview.blursLastFrame)
        assertFalse(map(isCaptureSession = true).preview.blursLastFrame)
    }

    @Test
    fun recordingTimer_showsTheRecordedDuration() {
        assertEquals(Duration.ZERO, map().recording.duration)
        assertEquals(
            65.seconds,
            map(recording = ViewfinderRecordingState(duration = 65.seconds)).recording.duration,
        )
    }

    @Test
    fun modeTabs_stayHiddenWhileRecordingOrCountingDownAndWhereTheyAreNotBuilt() {
        assertTrue(map().modeTabs.visible)
        assertFalse(map(showsCameraModeTabs = false).modeTabs.visible)
        assertFalse(
            map(recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING))
                .modeTabs.visible,
        )
        assertFalse(
            map(capture = ViewfinderCaptureState(selfTimerRemaining = 3.seconds)).modeTabs.visible,
        )
    }

    @Test
    fun qrMode_showsTheOverlayAndTurnsTheShutterIntoATorch() {
        val state = map(mode = CameraMode.QR_SCAN)

        assertTrue(state.qr.overlayVisible)
        assertNull(state.shutterRow.endButton)
        assertEquals(CaptureButtonKind.Torch(isOn = false), state.shutterRow.captureButton.kind)
    }

    @Test
    fun volumeKeys_leftToChangeTheVolume_areNotHandled() {
        val handled = VolumeKeyAction.entries.associateWith { action ->
            map(settings = CameraSettings(volumeKeyAction = action)).handlesVolumeKeys
        }

        assertEquals(
            mapOf(
                VolumeKeyAction.SHUTTER to true,
                VolumeKeyAction.ZOOM to true,
                VolumeKeyAction.VOLUME to false,
                VolumeKeyAction.OFF to true,
            ),
            handled,
        )
    }

    @Test
    fun qrMode_scanningAllCodes_offersToStopInsteadOfTheFormatToggles() {
        val scanningAll = map(
            mode = CameraMode.QR_SCAN,
            settings = CameraSettings(scanAllCodes = true),
        )
        val scanningSome = map(
            mode = CameraMode.QR_SCAN,
            settings = CameraSettings(scanAllCodes = false),
        )

        assertFalse(scanningAll.qr.scanTogglesVisible)
        assertEquals(
            StartButtonUiModel.ScanAllCodes(isOn = true),
            scanningAll.shutterRow.startButton,
        )

        assertTrue(scanningSome.qr.scanTogglesVisible)
        assertEquals(
            StartButtonUiModel.ScanAllCodes(isOn = false),
            scanningSome.shutterRow.startButton,
        )
    }

    @Test
    fun videoMode_offersToStartRecordingAndKeepsTheLensSwitch() {
        val state = map(mode = CameraMode.VIDEO)

        assertEquals(
            CaptureButtonKind.Video(isRecording = false),
            state.shutterRow.captureButton.kind,
        )
        assertEquals(StartButtonUiModel.LensSwitch, state.shutterRow.startButton)
    }

    @Test
    fun icons_turnAgainstTheDeviceRelativeToTheDisplay() {
        val state = mapper.map(
            ViewfinderState(
                mode = CameraMode.CAMERA,
                requiresVideoModeOnly = false,
                deviceOrientation = DeviceOrientation.DEGREES_90,
                displayRotation = DeviceOrientation.DEGREES_270,
                autoRotateEnabled = true,
            ),
        )

        assertEquals(180f, state.iconRotationDegrees)
    }

    @Test
    fun icons_withoutAutoRotate_stayUpright() {
        val state = mapper.map(
            ViewfinderState(
                mode = CameraMode.CAMERA,
                requiresVideoModeOnly = false,
                deviceOrientation = DeviceOrientation.DEGREES_90,
                autoRotateEnabled = false,
            ),
        )

        assertEquals(0f, state.iconRotationDegrees)
    }

    @Test
    fun icons_duringARecording_keepTheOrientationItStartedIn() {
        val state = mapper.map(
            ViewfinderState(
                mode = CameraMode.VIDEO,
                requiresVideoModeOnly = false,
                deviceOrientation = DeviceOrientation.DEGREES_90,
                autoRotateEnabled = true,
                recording = ViewfinderRecordingState(
                    phase = RecordingPhase.RECORDING,
                    orientationAtStart = DeviceOrientation.DEGREES_0,
                ),
            ),
        )

        assertEquals(0f, state.iconRotationDegrees)
    }

    @Test
    fun icons_beforeTheSensorHasSpoken_stayUpright() {
        assertEquals(0f, map().iconRotationDegrees)
    }

    @Test
    fun videoOnlyEntryPoint_showsVideoControls() {
        val state = map(mode = CameraMode.VIDEO, requiresVideoModeOnly = true)

        assertEquals(CameraMode.VIDEO, state.mode)
        assertEquals(
            CaptureButtonKind.Video(isRecording = false),
            state.shutterRow.captureButton.kind,
        )
        assertEquals(AspectRatio.RATIO_16_9, state.preview.aspectRatio)
    }

    @Test
    fun micMutedIcon_isOnlyForAVideoModeRecordingWithoutAudio() {
        val silentVideo = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = false),
        )
        val audibleVideo = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = true),
        )
        val photo = map(
            mode = CameraMode.CAMERA,
            settings = CameraSettings(includeAudio = false),
        )
        val qr = map(
            mode = CameraMode.QR_SCAN,
            settings = CameraSettings(includeAudio = false),
        )

        assertTrue(silentVideo.recording.micOffIconVisible)
        assertFalse(audibleVideo.recording.micOffIconVisible)
        assertFalse(photo.recording.micOffIconVisible)
        assertFalse(qr.recording.micOffIconVisible)
    }

    @Test
    fun selfTimerBadge_isHiddenWhereNoCountdownRuns() {
        val photo = map(settings = CameraSettings(selfTimerDuration = SOME_SECONDS.seconds))
        val video = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(selfTimerDuration = SOME_SECONDS.seconds),
        )
        val qr = map(
            mode = CameraMode.QR_SCAN,
            settings = CameraSettings(selfTimerDuration = SOME_SECONDS.seconds),
        )

        assertTrue(photo.selfTimer.badgeVisible)
        assertEquals("${SOME_SECONDS}s", photo.selfTimer.badge)

        assertFalse(video.selfTimer.badgeVisible)
        assertFalse(qr.selfTimer.badgeVisible)
    }

    @Test
    fun selfTimerBadge_unset_isEmptyAndHidden() {
        val state = map(settings = CameraSettings(selfTimerDuration = Duration.ZERO))

        assertEquals("", state.selfTimer.badge)
        assertFalse(state.selfTimer.badgeVisible)
    }

    @Test
    fun qrMode_withTheTorchOn_offersToTurnItOffWhateverTheFormatsScanned() {
        val state = map(
            mode = CameraMode.QR_SCAN,
            settings = CameraSettings(scanAllCodes = true),
            session = ViewfinderSessionState(isTorchOn = true),
        )

        assertEquals(CaptureButtonKind.Torch(isOn = true), state.shutterRow.captureButton.kind)
    }

    @Test
    fun captureButton_isDisabledWhileAPictureIsTaken() {
        val taking = map(capture = ViewfinderCaptureState(isTakingPicture = true))

        assertFalse(taking.shutterRow.captureButton.enabled)
        assertTrue(taking.isTakingPicture)
        assertTrue(map().shutterRow.captureButton.enabled)
        assertFalse(map().isTakingPicture)
    }

    @Test
    fun selfTimerCountdown_hidesTheControlsItWouldRaceAndOffersToCancel() {
        val state = map(
            settings = CameraSettings(selfTimerDuration = 5.seconds),
            capture = ViewfinderCaptureState(selfTimerRemaining = 3.seconds),
        )

        assertNull(state.shutterRow.startButton)
        assertNull(state.shutterRow.endButton)
        assertFalse(state.selfTimer.badgeVisible)
        assertEquals(3.seconds, state.selfTimer.remaining)
        assertEquals(
            CaptureButtonKind.SelfTimer(remaining = 3.seconds, total = 5.seconds),
            state.shutterRow.captureButton.kind,
        )
    }

    @Test
    fun noSelfTimerCountdown_leavesTheShutterAndBadge() {
        val state = map(settings = CameraSettings(selfTimerDuration = 5.seconds))

        assertEquals(StartButtonUiModel.LensSwitch, state.shutterRow.startButton)
        assertEquals(EndButtonUiModel.Gallery(), state.shutterRow.endButton)
        assertTrue(state.selfTimer.badgeVisible)
        assertNull(state.selfTimer.remaining)
        assertEquals(CaptureButtonKind.Photo, state.shutterRow.captureButton.kind)
    }

    @Test
    fun galleryButton_showsSavingOnlyWhileAPictureIsSaved() {
        val saving = map(capture = ViewfinderCaptureState(isSavingPicture = true))

        assertEquals(EndButtonUiModel.Gallery(isSaving = true), saving.shutterRow.endButton)
        assertEquals(EndButtonUiModel.Gallery(), map().shutterRow.endButton)
    }

    @Test
    fun recording_keepsItsControlsWhenASettingChanges() {
        val state = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(gridType = GridType.GOLDEN_RATIO),
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertEquals(EndButtonUiModel.Snapshot, state.shutterRow.endButton)
        assertEquals(
            CaptureButtonKind.Video(isRecording = true),
            state.shutterRow.captureButton.kind,
        )
        assertEquals(StartButtonUiModel.PauseResume(isPaused = false), state.shutterRow.startButton)
    }

    @Test
    fun startingRecording_isActiveButKeepsTheIdleSideButtons() {
        val state = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.STARTING),
        )

        assertTrue(state.recording.isActive)
        assertEquals(StartButtonUiModel.LensSwitch, state.shutterRow.startButton)
        assertEquals(EndButtonUiModel.Gallery(), state.shutterRow.endButton)
    }

    @Test
    fun isRecordingActive_holdsOnlyWhileARecordingIsUnderway() {
        val recording = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertTrue(recording.recording.isActive)
        assertFalse(map(mode = CameraMode.VIDEO).recording.isActive)
    }

    @Test
    fun recordingWithAudio_offersTheMuteToggle() {
        val state = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = true),
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING, isMuted = true),
        )

        assertTrue(state.recording.muteToggleVisible)
        assertTrue(state.recording.isMuted)
    }

    @Test
    fun recordingWithoutAudio_hidesTheMuteToggle() {
        val state = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = false),
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertFalse(state.recording.muteToggleVisible)
    }

    @Test
    fun startingRecording_hidesTheMuteToggleUntilItStarts() {
        val state = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = true),
            recording = ViewfinderRecordingState(phase = RecordingPhase.STARTING),
        )

        assertFalse(state.recording.muteToggleVisible)
    }

    @Test
    fun recording_turnsTheGalleryButtonIntoAShutterAndShowsTheTimer() {
        val state = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertEquals(EndButtonUiModel.Snapshot, state.shutterRow.endButton)
        assertTrue(state.recording.timerVisible)
        assertTrue(state.keepScreenOn)
    }

    @Test
    fun startingRecording_keepsTheScreenOnBeforeTheChromeChanges() {
        val state = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.STARTING),
        )

        assertTrue(state.keepScreenOn)
        assertEquals(EndButtonUiModel.Gallery(), state.shutterRow.endButton)
        assertFalse(state.recording.timerVisible)
    }

    @Test
    fun noRecording_opensTheGalleryAndLetsTheScreenSleep() {
        val state = map(mode = CameraMode.VIDEO)

        assertEquals(EndButtonUiModel.Gallery(), state.shutterRow.endButton)
        assertFalse(state.recording.timerVisible)
        assertFalse(state.keepScreenOn)
    }

    @Test
    fun pausedRecording_offersToResume() {
        val state = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING, isPaused = true),
        )

        assertEquals(StartButtonUiModel.PauseResume(isPaused = true), state.shutterRow.startButton)
    }

    @Test
    fun aPauseWithoutARecording_leavesTheLensSwitch() {
        val state = map(
            mode = CameraMode.VIDEO,
            recording = ViewfinderRecordingState(isPaused = true),
        )

        assertEquals(StartButtonUiModel.LensSwitch, state.shutterRow.startButton)
        assertEquals(
            CaptureButtonKind.Video(isRecording = false),
            state.shutterRow.captureButton.kind,
        )
    }

    @Test
    fun imageCaptureSession_neverOffersTheGallery() {
        val waiting = map(isCaptureSession = true)
        val reviewing = map(
            isCaptureSession = true,
            capture = ViewfinderCaptureState(
                result = ViewfinderCaptureResult.Photo(image = createBitmap(1, 1)),
            ),
        )

        assertNull(waiting.shutterRow.endButton)
        assertNull(reviewing.shutterRow.endButton)
    }

    @Test
    fun videoCaptureSession_offersThePlayerOnlyForARecordingUnderReview() {
        val waiting = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            requiresVideoModeOnly = true,
        )
        val recording = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            requiresVideoModeOnly = true,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )
        val reviewing = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            requiresVideoModeOnly = true,
            capture = ViewfinderCaptureState(
                result = ViewfinderCaptureResult.Video(uri = Uri.EMPTY, image = null),
            ),
        )

        assertNull(waiting.shutterRow.endButton)
        assertNull(recording.shutterRow.endButton)
        assertEquals(EndButtonUiModel.PlayResult, reviewing.shutterRow.endButton)
        assertTrue(reviewing.captureResult.visible)
    }

    @Test
    fun videoOnlySession_hidesTheEndButtonWhileRecording() {
        val idle = map(mode = CameraMode.VIDEO, requiresVideoModeOnly = true)
        val recording = map(
            mode = CameraMode.VIDEO,
            requiresVideoModeOnly = true,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertEquals(EndButtonUiModel.Gallery(), idle.shutterRow.endButton)
        assertNull(recording.shutterRow.endButton)
    }

    @Test
    fun cameraState_isPublishedForTheViews() {
        val modes = setOf(CameraMode.CAMERA, CameraMode.VIDEO)

        val state = map(
            session = ViewfinderSessionState(
                sensorOrientationDegrees = 270,
                availableModes = modes,
            ),
        )

        assertEquals(270, state.preview.sensorOrientationDegrees)
        assertEquals(modes, state.modeTabs.availableModes)
    }

    @Test
    fun cameraState_beforeTheCameraIsBound_hasNoSensorOrientation() {
        val state = map()

        assertNull(state.preview.sensorOrientationDegrees)
    }

    @Test
    fun lensFacing_isTheBoundLensInEveryMode() {
        val front = ViewfinderState(
            mode = CameraMode.CAMERA,
            requiresVideoModeOnly = false,
            session = ViewfinderSessionState(lensFacing = LensFacing.FRONT),
        )

        assertEquals(LensFacing.FRONT, mapper.map(front).lensFacing)
        assertEquals(LensFacing.FRONT, mapper.map(front.copy(mode = CameraMode.QR_SCAN)).lensFacing)
        assertEquals(LensFacing.BACK, map().lensFacing)
    }

    @Test
    fun cancelButton_isOnlyForACaptureSessionThatIsNotBusy() {
        val counting = map(
            isCaptureSession = true,
            capture = ViewfinderCaptureState(selfTimerRemaining = 3.seconds),
        )
        val starting = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            recording = ViewfinderRecordingState(phase = RecordingPhase.STARTING),
        )
        val recording = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            recording = ViewfinderRecordingState(phase = RecordingPhase.RECORDING),
        )

        assertFalse(map().cancelButtonVisible)
        assertTrue(map(isCaptureSession = true).cancelButtonVisible)
        assertFalse(counting.cancelButtonVisible)
        assertTrue(starting.cancelButtonVisible)
        assertFalse(recording.cancelButtonVisible)
    }

    @Test
    fun screenWake_keepsTheScreenOnWithoutARecording() {
        assertTrue(map(keepsScreenAwake = true).keepScreenOn)
    }

    private fun map(
        mode: CameraMode = CameraMode.CAMERA,
        requiresVideoModeOnly: Boolean = false,
        isCaptureSession: Boolean = false,
        showsCameraModeTabs: Boolean = true,
        settings: CameraSettings = CameraSettings(),
        session: ViewfinderSessionState = ViewfinderSessionState(),
        capture: ViewfinderCaptureState = ViewfinderCaptureState(),
        recording: ViewfinderRecordingState = ViewfinderRecordingState(),
        keepsScreenAwake: Boolean = false,
    ): ViewfinderUiState {
        return mapper.map(
            ViewfinderState(
                mode = mode,
                requiresVideoModeOnly = requiresVideoModeOnly,
                isCaptureSession = isCaptureSession,
                showsCameraModeTabs = showsCameraModeTabs,
                settings = settings,
                session = session,
                capture = capture,
                recording = recording,
                keepsScreenAwake = keepsScreenAwake,
            ),
        )
    }

    private companion object {
        const val SOME_SECONDS = 3
    }
}
