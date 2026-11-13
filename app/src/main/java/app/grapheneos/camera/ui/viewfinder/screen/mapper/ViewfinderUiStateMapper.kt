package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureResultUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.PreviewUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.QrUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SelfTimerUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import javax.inject.Inject
import kotlin.time.Duration
import kotlinx.collections.immutable.toImmutableSet

interface ViewfinderUiStateMapper {
    fun map(state: ViewfinderState): ViewfinderUiState
}

internal class ViewfinderUiStateMapperImpl @Inject constructor() : ViewfinderUiStateMapper {

    override fun map(state: ViewfinderState): ViewfinderUiState {
        return ViewfinderUiState(
            mode = state.mode,
            lensFacing = state.session.lensFacing,
            preview = preview(state),
            modeTabs = modeTabs(state),
            shutterRow = shutterRow(state),
            cancelButtonVisible = cancelButtonVisible(state),
            selfTimer = selfTimer(state),
            recording = recording(state),
            qr = qr(state),
            iconRotationDegrees = iconRotationDegrees(state),
            captureResult = captureResult(state),
            keepScreenOn = keepScreenOn(state),
            isSelfIlluminating = state.selfIlluminates(),
            isSettingsPanelAvailable = state.isSettingsPanelAvailable(),
            isTakingPicture = state.capture.isTakingPicture,
            handlesVolumeKeys = state.settings.volumeKeyAction != VolumeKeyAction.VOLUME,
            dialog = state.dialog,
        )
    }

    private fun preview(state: ViewfinderState): PreviewUiModel {
        return PreviewUiModel(
            aspectRatio = state.aspectRatio(),
            sensorOrientationDegrees = state.session.sensorOrientationDegrees,
            isStreaming = state.preview.isStreaming,
            lastFrameVisible = state.preview.isLastFrameShown,
            blursLastFrame = !state.isCaptureSession,
        )
    }

    private fun modeTabs(state: ViewfinderState): ModeTabsUiModel {
        return ModeTabsUiModel(
            visible = modeTabsVisible(state),
            availableModes = state.session.availableModes.toImmutableSet(),
            selectedMode = state.modeStripTarget(),
            selectionId = state.modeStrip.selectionId,
            isSwitching = state.modeStrip.isDragged || state.modeStrip.isSwitchPending,
        )
    }

    private fun modeTabsVisible(state: ViewfinderState): Boolean {
        return state.showsCameraModeTabs &&
            !state.recording.isRecording() &&
            !state.capture.isSelfTimerRunning()
    }

    private fun shutterRow(state: ViewfinderState): ShutterRowUiModel {
        return ShutterRowUiModel(
            startButton = startButton(state),
            captureButton = captureButton(state),
            endButton = endButton(state),
        )
    }

    private fun startButton(state: ViewfinderState): StartButtonUiModel? {
        return when {
            state.capture.hasResult() -> StartButtonUiModel.Retake
            state.capture.isSelfTimerRunning() -> null

            state.isQrMode() -> StartButtonUiModel.ScanAllCodes(
                isOn = state.settings.scanAllCodes,
            )

            state.recording.isRecording() -> StartButtonUiModel.PauseResume(
                isPaused = state.recording.isPaused,
            )

            else -> StartButtonUiModel.LensSwitch
        }
    }

    private fun captureButton(state: ViewfinderState): CaptureButtonUiModel {
        val isShutterHeld = state.capture.isShutterHeld

        return CaptureButtonUiModel(
            kind = captureButtonKind(state),
            visible = !isShutterHeld,
            enabled = !state.capture.isTakingPicture && !isShutterHeld,
        )
    }

    private fun captureButtonKind(state: ViewfinderState): CaptureButtonKind {
        val selfTimerRemaining = state.capture.selfTimerRemaining

        return when {
            state.capture.hasResult() -> CaptureButtonKind.Confirm

            state.isQrMode() -> CaptureButtonKind.Torch(
                isOn = state.session.isTorchOn,
            )

            state.isVideoMode() -> CaptureButtonKind.Video(
                isRecording = state.recording.isActive(),
            )

            selfTimerRemaining != null -> CaptureButtonKind.SelfTimer(
                remaining = selfTimerRemaining,
                total = state.settings.selfTimerDuration,
            )

            else -> CaptureButtonKind.Photo
        }
    }

    private fun endButton(state: ViewfinderState): EndButtonUiModel? {
        val isRecording = state.recording.isRecording()

        return when {
            state.isQrMode() || state.capture.isSelfTimerRunning() -> null
            isRecording && state.requiresVideoModeOnly -> null
            // A capture session must not reach the gallery; a video one only plays back its result.
            state.isCaptureSession -> playResultButton(state)
            isRecording -> EndButtonUiModel.Snapshot

            else -> EndButtonUiModel.Gallery(
                thumbnail = state.gallery.thumbnail,
                isSaving = state.capture.isSavingPicture,
            )
        }
    }

    private fun playResultButton(state: ViewfinderState): EndButtonUiModel? {
        return when {
            state.requiresVideoModeOnly && state.capture.hasResult() -> EndButtonUiModel.PlayResult
            else -> null
        }
    }

    private fun cancelButtonVisible(state: ViewfinderState): Boolean {
        return state.isCaptureSession &&
            !state.isQrMode() &&
            !state.capture.isSelfTimerRunning() &&
            !state.recording.isRecording()
    }

    private fun selfTimer(state: ViewfinderState): SelfTimerUiModel {
        if (state.isQrMode()) return SelfTimerUiModel()

        val duration = state.settings.selfTimerDuration

        return SelfTimerUiModel(
            remaining = state.capture.selfTimerRemaining,
            badge = when (duration) {
                Duration.ZERO -> ""
                else -> "${duration.inWholeSeconds}s"
            },
            badgeVisible = duration != Duration.ZERO &&
                !state.isVideoMode() &&
                !state.capture.isSelfTimerRunning(),
        )
    }

    private fun recording(state: ViewfinderState): RecordingUiModel {
        val recording = state.recording
        val includeAudio = state.settings.includeAudio

        return RecordingUiModel(
            isActive = recording.isActive(),
            isMuted = recording.isMuted,
            muteToggleVisible = recording.isRecording() && includeAudio,
            micOffIconVisible = !state.isQrMode() && state.isVideoMode() && !includeAudio,
            timerVisible = !state.isQrMode() && recording.isRecording(),
            duration = recording.duration,
        )
    }

    private fun qr(state: ViewfinderState): QrUiModel {
        return QrUiModel(
            overlayVisible = state.isQrMode(),
            scanTogglesVisible = state.isQrMode() && !state.settings.scanAllCodes,
        )
    }

    private fun iconRotationDegrees(state: ViewfinderState): Float {
        return when {
            state.autoRotateEnabled -> deviceRotationDegrees(state)
            else -> 0f
        }
    }

    private fun deviceRotationDegrees(state: ViewfinderState): Float {
        val orientation = state.recording.orientationAtStart
            ?: state.deviceOrientation
            ?: return 0f
        val degrees = state.displayRotation.degrees - orientation.degrees

        return degrees.mod(FULL_TURN_DEGREES).toFloat()
    }

    private fun captureResult(state: ViewfinderState): CaptureResultUiModel {
        return CaptureResultUiModel(
            visible = state.capture.hasResult(),
            image = state.capture.result?.image,
        )
    }

    private fun keepScreenOn(state: ViewfinderState): Boolean {
        return state.recording.isActive() || state.keepsScreenAwake
    }

    private companion object {
        private const val FULL_TURN_DEGREES = 360
    }
}
