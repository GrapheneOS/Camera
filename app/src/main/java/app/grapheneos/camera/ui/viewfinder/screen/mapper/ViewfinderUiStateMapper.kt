package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.input.CaptureControl
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoPhase
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderThumbnail
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureResultUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.PreviewUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.QrUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SubSettingUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ThumbnailUiModel
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList

interface ViewfinderUiStateMapper {

    fun map(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): ViewfinderUiState
}

internal class ViewfinderUiStateMapperImpl @Inject constructor() : ViewfinderUiStateMapper {

    override fun map(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): ViewfinderUiState {
        return ViewfinderUiState(
            mode = state.mode,
            lensFacing = state.session.lensFacing,
            preview = preview(state),
            modeTabs = modeTabs(state),
            shutterRow = shutterRow(
                state = state,
                interactions = interactions,
            ),
            cancelButtonVisible = interactions.canCancelCaptureSession,
            controlsHidden = state.hidesControls(),
            recording = recording(state),
            qr = qr(state),
            iconRotationDegrees = iconRotationDegrees(state),
            captureResult = captureResult(state),
            keepScreenOn = keepScreenOn(state),
            isSelfIlluminating = state.selfIlluminates(),
            isSettingsPanelAvailable = interactions.canOpenQuickSettings,
            subSetting = subSetting(state),
            selfTimerRemaining = state.capture.selfTimerRemaining(),
            isTakingPicture = state.capture.picture.isTaking,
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
            modes = state.stripModes().toImmutableList(),
            selectedGroup = state.stripGroup(),
            selectedMode = state.mode,
            targetMode = state.modeStripTarget(),
            selectionId = state.modeStrip.selectionId,
        )
    }

    private fun modeTabsVisible(state: ViewfinderState): Boolean {
        return state.showsCameraModeTabs &&
            !state.recording.isRecording() &&
            state.recording.quickVideo == null &&
            !state.capture.isSelfTimerRunning()
    }

    private fun shutterRow(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): ShutterRowUiModel {
        val result = state.capture.result
        val hidesSideButtons = state.capture.isSelfTimerRunning() ||
            state.recording.hidesSideButtons()
        val controls = when {
            result != null -> resultRow(result)

            hidesSideButtons -> ShutterRowUiModel(
                startButton = null,
                endButton = null,
            )

            state.isQrMode() -> qrRow(state)

            else -> captureRow(
                state = state,
                interactions = interactions,
            )
        }

        return controls.copy(
            captureButton = captureButton(
                state = state,
                interactions = interactions,
            ),
        )
    }

    private fun resultRow(result: ViewfinderCaptureResult): ShutterRowUiModel {
        return ShutterRowUiModel(
            startButton = StartButtonUiModel.Retake,
            endButton = when (result) {
                is ViewfinderCaptureResult.Photo -> null
                is ViewfinderCaptureResult.Video -> EndButtonUiModel.PlayResult
            },
        )
    }

    private fun qrRow(state: ViewfinderState): ShutterRowUiModel {
        return ShutterRowUiModel(
            startButton = StartButtonUiModel.ScanAllCodes(isEnabled = state.settings.scanAllCodes),
            endButton = null,
        )
    }

    private fun captureRow(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): ShutterRowUiModel {
        return when (val operation = state.recording.operation) {
            is VideoRecordingState.Recording -> recordingRow(
                state = state,
                recording = operation,
            )

            is VideoRecordingState.Idle,
            is VideoRecordingState.Starting,
            -> cameraRow(
                state = state,
                interactions = interactions,
            )
        }
    }

    private fun recordingRow(
        state: ViewfinderState,
        recording: VideoRecordingState.Recording,
    ): ShutterRowUiModel {
        return ShutterRowUiModel(
            startButton = StartButtonUiModel.PauseResume(isPaused = recording.isPaused),
            endButton = when {
                state.requiresVideoModeOnly -> null
                else -> EndButtonUiModel.Snapshot
            },
        )
    }

    private fun cameraRow(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): ShutterRowUiModel {
        return ShutterRowUiModel(
            startButton = when {
                state.isCaptureSession -> null
                else -> StartButtonUiModel.Gallery(
                    thumbnail = thumbnail(state.gallery.thumbnail),
                    isAwaitingThumbnail = state.capture.picture.isAwaitingThumbnail,
                    enabled = interactions.canOpenGallery,
                )
            },
            endButton = EndButtonUiModel.LensSwitch(enabled = interactions.canSwitchLens),
        )
    }

    private fun thumbnail(thumbnail: ViewfinderThumbnail): ThumbnailUiModel {
        return when (thumbnail) {
            is ViewfinderThumbnail.Loading -> ThumbnailUiModel.Loading
            is ViewfinderThumbnail.Empty -> ThumbnailUiModel.Empty
            is ViewfinderThumbnail.Shown -> ThumbnailUiModel.Shown(
                bitmap = thumbnail.bitmap,
                animateChange = thumbnail is ViewfinderThumbnail.Captured,
            )
        }
    }

    private fun captureButton(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): CaptureButtonUiModel {
        return CaptureButtonUiModel(
            kind = captureButtonKind(state),
            enabled = interactions.captureControl != CaptureControl.NONE,
            recordsOnHold = interactions.canStartQuickVideo || state.recording.isHeldOnShutter(),
            isProcessing = isCaptureProcessing(state),
        )
    }

    private fun isCaptureProcessing(state: ViewfinderState): Boolean {
        return when (state.recording.operation) {
            is VideoRecordingState.Starting -> true
            is VideoRecordingState.Recording -> false
            is VideoRecordingState.Idle -> {
                state.capture.picture.isTaking && state.mode.extensionMode != null
            }
        }
    }

    private fun captureButtonKind(state: ViewfinderState): CaptureButtonKind {
        return when {
            state.capture.hasResult() -> CaptureButtonKind.Confirm
            else -> modeButtonKind(state)
        }
    }

    private fun modeButtonKind(state: ViewfinderState): CaptureButtonKind {
        return when (state.mode.category) {
            CameraModeCategory.PHOTO -> photoButtonKind(state)

            CameraModeCategory.VIDEO -> CaptureButtonKind.Video(
                isRecording = state.recording.isActive(),
                includesAudio = state.settings.includeAudio,
            )

            CameraModeCategory.QR -> CaptureButtonKind.Torch(
                isEnabled = state.session.isTorchEnabled,
            )
        }
    }

    private fun photoButtonKind(state: ViewfinderState): CaptureButtonKind {
        val selfTimer = state.capture.selfTimer
        val quickVideo = state.recording.quickVideo

        return when {
            selfTimer is SelfTimerState.Running -> CaptureButtonKind.SelfTimer(
                remaining = selfTimer.remaining,
                total = selfTimer.total,
            )

            quickVideo is QuickVideoPhase.Locked -> CaptureButtonKind.QuickVideo(isLocked = true)
            quickVideo is QuickVideoPhase.Held -> CaptureButtonKind.QuickVideo(isLocked = false)
            else -> CaptureButtonKind.Photo(extensionMode = state.mode.extensionMode)
        }
    }

    private fun recording(state: ViewfinderState): RecordingUiModel {
        val isQuickVideoReleased = state.recording.quickVideo == QuickVideoPhase.Released

        return when (val operation = state.recording.operation) {
            is VideoRecordingState.Idle -> RecordingUiModel()

            is VideoRecordingState.Starting -> RecordingUiModel(
                isActive = true,
                isPaused = operation.isPaused,
                audio = recordingAudio(state),
                isHeldOnShutter = state.recording.isHeldOnShutter(),
            )

            is VideoRecordingState.Recording -> RecordingUiModel(
                isActive = true,
                isPaused = operation.isPaused,
                audio = recordingAudio(state),
                isHeldOnShutter = state.recording.isHeldOnShutter(),
                timerVisible = !isQuickVideoReleased,
                duration = operation.duration,
            )
        }
    }

    private fun subSetting(state: ViewfinderState): SubSettingUiModel? {
        if (state.recording.operation !is VideoRecordingState.Recording) return null

        return when (recordingAudio(state)) {
            RecordingAudio.ON -> SubSettingUiModel.Audio(isMuted = false)
            RecordingAudio.MUTED -> SubSettingUiModel.Audio(isMuted = true)
            RecordingAudio.NONE, null -> null
        }
    }

    private fun recordingAudio(state: ViewfinderState): RecordingAudio? {
        val activeRecording = state.recording.operation as? VideoRecordingState.Active
        val isQuickVideoReleased = state.recording.quickVideo == QuickVideoPhase.Released

        return when {
            activeRecording == null -> null
            isQuickVideoReleased || !state.includesAudio() -> RecordingAudio.NONE
            else -> activeRecording.audio
        }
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
