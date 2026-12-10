package app.grapheneos.camera.ui.viewfinder.screen.mapper

import android.net.Uri
import androidx.core.graphics.createBitmap
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.capture.model.PictureTakerState
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoInput
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoPhase
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderSessionState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureResultUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SubSettingUiModel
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
    private val interactionsMapper = ViewfinderInteractionsMapperImpl()

    @Test
    fun videoCaptureButton_stopsTheRecordingFromTheMomentItStarts() {
        val idle = map(mode = CameraMode.VIDEO)
        val starting = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Starting(),
        )
        val recording = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Recording(),
        )

        assertEquals(
            CaptureButtonKind.Video(isRecording = false, includesAudio = true),
            idle.shutterRow.captureButton.kind,
        )
        assertEquals(
            CaptureButtonKind.Video(isRecording = true, includesAudio = true),
            starting.shutterRow.captureButton.kind,
        )
        assertEquals(
            CaptureButtonKind.Video(isRecording = true, includesAudio = true),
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
        assertEquals(PHOTO, map().shutterRow.captureButton.kind)
    }

    @Test
    fun anExtensionMode_showsItsExtensionOnTheShutter() {
        assertEquals(
            CaptureButtonKind.Photo(extensionMode = ExtensionMode.NIGHT),
            map(mode = CameraMode.NIGHT).shutterRow.captureButton.kind,
        )
    }

    @Test
    fun photoCaptureButton_recordsOnHoldOnlyWhereAVideoIsBound() {
        val supported = map(session = ViewfinderSessionState(canRecord = true))

        assertTrue(supported.shutterRow.captureButton.recordsOnHold)
        assertFalse(supported.recording.isHeldOnShutter)
        assertFalse(map().shutterRow.captureButton.recordsOnHold)
    }

    @Test
    fun aHeldQuickVideo_leavesOnlyTheStopAndTheTimer() {
        val held = map(
            operation = VideoRecordingState.Recording(),
            quickVideo = QuickVideoPhase.Held(QuickVideoInput.SHUTTER),
        )

        assertEquals(
            ShutterRowUiModel(
                startButton = null,
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.QuickVideo(isLocked = false),
                    recordsOnHold = true,
                ),
                endButton = null,
            ),
            held.shutterRow,
        )
        assertTrue(held.controlsHidden)
        assertFalse(held.isSettingsPanelAvailable)
        assertTrue(held.recording.timerVisible)
        assertTrue(held.recording.isHeldOnShutter)
        assertFalse(held.modeTabs.visible)
    }

    @Test
    fun aHeldQuickVideo_hidesTheControlsOnlyOnceItRecords() {
        val starting = map(
            operation = VideoRecordingState.Starting(),
            quickVideo = QuickVideoPhase.Held(QuickVideoInput.SHUTTER),
        )

        assertFalse(starting.controlsHidden)
        assertTrue(starting.recording.isHeldOnShutter)
        assertFalse(starting.shutterRow.captureButton.isProcessing)
        assertNull(starting.shutterRow.startButton)
        assertNull(starting.shutterRow.endButton)
    }

    @Test
    fun aQuickVideoHeldOnAVolumeKey_cannotBeLockedFromTheShutter() {
        val held = map(
            operation = VideoRecordingState.Starting(),
            quickVideo = QuickVideoPhase.Held(QuickVideoInput.VOLUME_KEY),
        )

        assertNull(held.shutterRow.endButton)
        assertFalse(held.shutterRow.captureButton.recordsOnHold)
        assertFalse(held.recording.isHeldOnShutter)
    }

    @Test
    fun aReleasedQuickVideo_turnsTheShutterBackAtOnce() {
        val released = map(
            operation = VideoRecordingState.Recording(),
            quickVideo = QuickVideoPhase.Released,
        )

        assertEquals(
            ShutterRowUiModel(
                startButton = null,
                captureButton = CaptureButtonUiModel(kind = PHOTO),
                endButton = null,
            ),
            released.shutterRow,
        )
        assertFalse(released.controlsHidden)
        assertFalse(released.recording.timerVisible)
        assertFalse(released.recording.isHeldOnShutter)
    }

    @Test
    fun aLockedQuickVideo_takesTheRecordingLayout() {
        val locked = map(
            operation = VideoRecordingState.Recording(),
            quickVideo = QuickVideoPhase.Locked,
        )

        assertEquals(
            ShutterRowUiModel(
                startButton = StartButtonUiModel.PauseResume(isPaused = false),
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.QuickVideo(isLocked = true),
                ),
                endButton = EndButtonUiModel.Snapshot,
            ),
            locked.shutterRow,
        )
        assertFalse(locked.controlsHidden)
        assertFalse(locked.recording.isHeldOnShutter)
        assertFalse(locked.modeTabs.visible)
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
            map(operation = VideoRecordingState.Recording(duration = 65.seconds))
                .recording
                .duration,
        )
    }

    @Test
    fun modeTabs_stayHiddenWhileRecordingOrCountingDownAndWhereTheyAreNotBuilt() {
        assertTrue(map().modeTabs.visible)
        assertFalse(map(showsCameraModeTabs = false).modeTabs.visible)
        assertFalse(
            map(operation = VideoRecordingState.Recording())
                .modeTabs.visible,
        )
        assertFalse(
            map(capture = ViewfinderCaptureState(selfTimer = COUNTDOWN)).modeTabs.visible,
        )
    }

    @Test
    fun qrMode_showsTheOverlayAndTurnsTheShutterIntoATorch() {
        val state = map(mode = CameraMode.QR_SCAN)

        assertTrue(state.qr.overlayVisible)
        assertNull(state.shutterRow.endButton)
        assertEquals(
            CaptureButtonKind.Torch(isEnabled = false),
            state.shutterRow.captureButton.kind,
        )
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
            StartButtonUiModel.ScanAllCodes(isEnabled = true),
            scanningAll.shutterRow.startButton,
        )

        assertTrue(scanningSome.qr.scanTogglesVisible)
        assertEquals(
            StartButtonUiModel.ScanAllCodes(isEnabled = false),
            scanningSome.shutterRow.startButton,
        )
    }

    @Test
    fun videoMode_offersToStartRecordingAndKeepsTheLensSwitch() {
        val state = map(mode = CameraMode.VIDEO)

        assertEquals(
            CaptureButtonKind.Video(isRecording = false, includesAudio = true),
            state.shutterRow.captureButton.kind,
        )
        assertEquals(EndButtonUiModel.LensSwitch(), state.shutterRow.endButton)
    }

    @Test
    fun icons_turnAgainstTheDeviceRelativeToTheDisplay() {
        val state = mapState(
            ViewfinderState(
                mode = CameraMode.PHOTO,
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
        val state = mapState(
            ViewfinderState(
                mode = CameraMode.PHOTO,
                requiresVideoModeOnly = false,
                deviceOrientation = DeviceOrientation.DEGREES_90,
                autoRotateEnabled = false,
            ),
        )

        assertEquals(0f, state.iconRotationDegrees)
    }

    @Test
    fun icons_duringARecording_keepTheOrientationItStartedIn() {
        val state = mapState(
            ViewfinderState(
                mode = CameraMode.VIDEO,
                requiresVideoModeOnly = false,
                deviceOrientation = DeviceOrientation.DEGREES_90,
                autoRotateEnabled = true,
                recording = ViewfinderRecordingState(
                    operation = VideoRecordingState.Recording(),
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
            CaptureButtonKind.Video(isRecording = false, includesAudio = true),
            state.shutterRow.captureButton.kind,
        )
        assertEquals(AspectRatio.RATIO_16_9, state.preview.aspectRatio)
    }

    @Test
    fun videoCaptureButton_saysWhetherTheRecordingIncludesAudio() {
        val silentVideo = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = false),
        )
        val audibleVideo = map(
            mode = CameraMode.VIDEO,
            settings = CameraSettings(includeAudio = true),
        )

        assertEquals(
            CaptureButtonKind.Video(isRecording = false, includesAudio = false),
            silentVideo.shutterRow.captureButton.kind,
        )
        assertEquals(
            CaptureButtonKind.Video(isRecording = false, includesAudio = true),
            audibleVideo.shutterRow.captureButton.kind,
        )
    }

    @Test
    fun qrMode_withTheTorchOn_offersToTurnItOffWhateverTheFormatsScanned() {
        val state = map(
            mode = CameraMode.QR_SCAN,
            settings = CameraSettings(scanAllCodes = true),
            session = ViewfinderSessionState(isTorchEnabled = true),
        )

        assertEquals(CaptureButtonKind.Torch(isEnabled = true), state.shutterRow.captureButton.kind)
    }

    @Test
    fun captureButton_whileAPictureIsTaken_isDisabledAndProcessesOnlyAnExtension() {
        val capture = ViewfinderCaptureState(picture = PictureTakerState(isTaking = true))
        val taking = map(capture = capture)
        val takingNight = map(
            mode = CameraMode.NIGHT,
            capture = capture,
        )

        assertFalse(taking.shutterRow.captureButton.enabled)
        assertFalse(taking.shutterRow.captureButton.isProcessing)
        assertTrue(takingNight.shutterRow.captureButton.isProcessing)
        assertTrue(taking.isTakingPicture)
        assertTrue(map().shutterRow.captureButton.enabled)
        assertFalse(map().isTakingPicture)
    }

    @Test
    fun captureButton_whileASnapshotIsTaken_stillStopsTheRecording() {
        val state = map(
            mode = CameraMode.VIDEO,
            capture = ViewfinderCaptureState(picture = PictureTakerState(isTaking = true)),
            operation = VideoRecordingState.Recording(),
        )

        assertTrue(state.shutterRow.captureButton.enabled)
        assertFalse(state.shutterRow.captureButton.isProcessing)
    }

    @Test
    fun selfTimerCountdown_hidesTheControlsItWouldRaceAndOffersToCancel() {
        val state = map(
            settings = CameraSettings(selfTimerDuration = 5.seconds),
            capture = ViewfinderCaptureState(
                selfTimer = SelfTimerState.Running(remaining = 3.seconds, total = 5.seconds),
            ),
        )

        assertNull(state.shutterRow.startButton)
        assertNull(state.shutterRow.endButton)
        assertTrue(state.controlsHidden)
        assertEquals(3.seconds, requireNotNull(state.selfTimerRemaining))
        assertEquals(
            CaptureButtonKind.SelfTimer(remaining = 3.seconds, total = 5.seconds),
            state.shutterRow.captureButton.kind,
        )
    }

    @Test
    fun noSelfTimerCountdown_leavesTheSideButtonsAndTheShutter() {
        val state = map(settings = CameraSettings(selfTimerDuration = 5.seconds))

        assertEquals(EndButtonUiModel.LensSwitch(), state.shutterRow.endButton)
        assertEquals(StartButtonUiModel.Gallery(), state.shutterRow.startButton)
        assertNull(state.selfTimerRemaining)
        assertEquals(PHOTO, state.shutterRow.captureButton.kind)
    }

    @Test
    fun galleryButton_waitsOnlyWhileAThumbnailIsOnItsWay() {
        val awaiting = map(
            capture = ViewfinderCaptureState(
                picture = PictureTakerState(isAwaitingThumbnail = true),
            ),
        )

        assertEquals(
            StartButtonUiModel.Gallery(isAwaitingThumbnail = true),
            awaiting.shutterRow.startButton,
        )
        assertEquals(StartButtonUiModel.Gallery(), map().shutterRow.startButton)
    }

    @Test
    fun recording_offersPauseStopAndSnapshotAndShowsTheTimer() {
        val state = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Recording(),
        )

        assertEquals(
            ShutterRowUiModel(
                startButton = StartButtonUiModel.PauseResume(isPaused = false),
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Video(isRecording = true, includesAudio = true),
                ),
                endButton = EndButtonUiModel.Snapshot,
            ),
            state.shutterRow,
        )
        assertTrue(state.recording.timerVisible)
        assertTrue(state.keepScreenOn)
    }

    @Test
    fun startingRecording_offersOnlyTheStopAndKeepsTheScreenOn() {
        val state = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Starting(),
        )

        assertEquals(
            ShutterRowUiModel(
                startButton = StartButtonUiModel.Gallery(enabled = false),
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Video(isRecording = true, includesAudio = true),
                ),
                endButton = EndButtonUiModel.LensSwitch(enabled = false),
            ),
            state.shutterRow,
        )
        assertTrue(state.recording.isActive)
        assertTrue(state.keepScreenOn)
        assertFalse(state.recording.timerVisible)
    }

    @Test
    fun isRecordingActive_holdsOnlyWhileARecordingIsUnderway() {
        val recording = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Recording(),
        )

        assertTrue(recording.recording.isActive)
        assertFalse(map(mode = CameraMode.VIDEO).recording.isActive)
    }

    @Test
    fun recordingWithAudio_offersTheMuteToggle() {
        val state = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Recording(audio = RecordingAudio.MUTED),
        )

        assertEquals(RecordingAudio.MUTED, state.recording.audio)
        assertEquals(SubSettingUiModel.Audio(isMuted = true), state.subSetting)
    }

    @Test
    fun recordingWithoutAudio_hidesTheMuteToggle() {
        val state = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Recording(audio = RecordingAudio.NONE),
        )

        assertEquals(RecordingAudio.NONE, state.recording.audio)
        assertNull(state.subSetting)
    }

    @Test
    fun startingRecordingWithoutAudio_saysSoAndHidesTheMuteToggle() {
        val state = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Starting(),
            settings = CameraSettings(includeAudio = false),
        )

        assertEquals(RecordingAudio.NONE, state.recording.audio)
        assertNull(state.subSetting)
    }

    @Test
    fun noRecording_hidesTheTimerAndLetsTheScreenSleep() {
        val state = map(mode = CameraMode.VIDEO)

        assertFalse(state.recording.timerVisible)
        assertFalse(state.keepScreenOn)
    }

    @Test
    fun pausedRecording_offersToResumeAndSaysItIsPaused() {
        val state = map(
            mode = CameraMode.VIDEO,
            operation = VideoRecordingState.Recording(isPaused = true),
        )

        assertEquals(StartButtonUiModel.PauseResume(isPaused = true), state.shutterRow.startButton)
        assertTrue(state.recording.isPaused)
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

        assertNull(waiting.shutterRow.startButton)
        assertEquals(EndButtonUiModel.LensSwitch(), waiting.shutterRow.endButton)
        assertEquals(StartButtonUiModel.Retake, reviewing.shutterRow.startButton)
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
            operation = VideoRecordingState.Recording(),
        )
        val reviewing = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            requiresVideoModeOnly = true,
            capture = ViewfinderCaptureState(
                result = ViewfinderCaptureResult.Video(uri = Uri.EMPTY, image = null),
            ),
        )

        assertEquals(EndButtonUiModel.LensSwitch(), waiting.shutterRow.endButton)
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
            operation = VideoRecordingState.Recording(),
        )

        assertEquals(StartButtonUiModel.Gallery(), idle.shutterRow.startButton)
        assertNull(recording.shutterRow.endButton)
    }

    @Test
    fun cameraState_isPublishedForTheViews() {
        val state = map(
            session = ViewfinderSessionState(
                sensorOrientationDegrees = 270,
                availableModes = setOf(CameraMode.PHOTO, CameraMode.VIDEO),
            ),
        )

        assertEquals(270, state.preview.sensorOrientationDegrees)
        assertEquals(listOf(CameraMode.PHOTO), state.modeTabs.modes)
    }

    @Test
    fun cameraState_beforeTheCameraIsBound_hasNoSensorOrientation() {
        val state = map()

        assertNull(state.preview.sensorOrientationDegrees)
    }

    @Test
    fun lensFacing_isTheBoundLensInEveryMode() {
        val front = ViewfinderState(
            mode = CameraMode.PHOTO,
            requiresVideoModeOnly = false,
            session = ViewfinderSessionState(lensFacing = LensFacing.FRONT),
        )

        assertEquals(LensFacing.FRONT, mapState(front).lensFacing)
        assertEquals(LensFacing.FRONT, mapState(front.copy(mode = CameraMode.QR_SCAN)).lensFacing)
        assertEquals(LensFacing.BACK, map().lensFacing)
    }

    @Test
    fun cancelButton_isOnlyForACaptureSessionThatIsNotBusy() {
        val counting = map(
            isCaptureSession = true,
            capture = ViewfinderCaptureState(selfTimer = COUNTDOWN),
        )
        val starting = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            operation = VideoRecordingState.Starting(),
        )
        val recording = map(
            mode = CameraMode.VIDEO,
            isCaptureSession = true,
            operation = VideoRecordingState.Recording(),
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
        mode: CameraMode = CameraMode.PHOTO,
        requiresVideoModeOnly: Boolean = false,
        isCaptureSession: Boolean = false,
        showsCameraModeTabs: Boolean = true,
        settings: CameraSettings = CameraSettings(),
        session: ViewfinderSessionState = ViewfinderSessionState(),
        capture: ViewfinderCaptureState = ViewfinderCaptureState(),
        operation: VideoRecordingState = VideoRecordingState.Idle,
        quickVideo: QuickVideoPhase? = null,
        keepsScreenAwake: Boolean = false,
    ): ViewfinderUiState {
        return mapState(
            ViewfinderState(
                mode = mode,
                requiresVideoModeOnly = requiresVideoModeOnly,
                isCaptureSession = isCaptureSession,
                showsCameraModeTabs = showsCameraModeTabs,
                settings = settings,
                session = session,
                capture = capture,
                recording = ViewfinderRecordingState(
                    operation = operation,
                    quickVideo = quickVideo,
                ),
                keepsScreenAwake = keepsScreenAwake,
            ),
        )
    }

    private fun mapState(state: ViewfinderState): ViewfinderUiState {
        return mapper.map(
            state = state,
            interactions = interactionsMapper.map(state),
        )
    }

    private companion object {
        val COUNTDOWN = SelfTimerState.Running(remaining = 3.seconds, total = 3.seconds)
        val PHOTO = CaptureButtonKind.Photo(extensionMode = null)
    }
}
