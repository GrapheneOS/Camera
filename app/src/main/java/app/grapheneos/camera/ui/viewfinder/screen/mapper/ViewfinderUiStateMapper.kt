package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.input.CaptureControl
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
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
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableSet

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
            recording = recording(state),
            qr = qr(state),
            iconRotationDegrees = iconRotationDegrees(state),
            captureResult = captureResult(state),
            keepScreenOn = keepScreenOn(state),
            isSelfIlluminating = state.selfIlluminates(),
            isSettingsPanelAvailable = interactions.canOpenQuickSettings,
            selfTimerRemaining = state.capture.selfTimerRemaining,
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

    private fun shutterRow(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): ShutterRowUiModel {
        val operation = state.recording.operation
        val controls = when {
            state.capture.hasResult() -> ShutterRowUiModel(
                startButton = StartButtonUiModel.Retake,
                endButton = when (state.capture.result) {
                    is ViewfinderCaptureResult.Video -> EndButtonUiModel.PlayResult
                    else -> null
                },
            )

            state.capture.isSelfTimerRunning() -> ShutterRowUiModel(
                startButton = null,
                endButton = null,
            )

            state.isQrMode() -> ShutterRowUiModel(
                startButton = StartButtonUiModel.ScanAllCodes(
                    isEnabled = state.settings.scanAllCodes,
                ),
                endButton = null,
            )

            operation is VideoRecordingState.Recording -> ShutterRowUiModel(
                startButton = StartButtonUiModel.PauseResume(
                    isPaused = operation.isPaused,
                ),
                endButton = when {
                    state.requiresVideoModeOnly -> null
                    else -> EndButtonUiModel.Snapshot
                },
            )

            else -> ShutterRowUiModel(
                startButton = when {
                    state.isCaptureSession -> null
                    else -> StartButtonUiModel.Gallery(
                        thumbnail = state.gallery.thumbnail,
                        isSaving = state.capture.isSavingPicture,
                        enabled = interactions.canOpenGallery,
                    )
                },
                endButton = EndButtonUiModel.LensSwitch(
                    enabled = interactions.canSwitchLens,
                ),
            )
        }

        return controls.copy(
            captureButton = CaptureButtonUiModel(
                kind = captureButtonKind(state),
                visible = !state.capture.isShutterHeld,
                enabled = interactions.captureControl != CaptureControl.NONE,
            ),
        )
    }

    private fun captureButtonKind(state: ViewfinderState): CaptureButtonKind {
        return when {
            state.capture.hasResult() -> CaptureButtonKind.Confirm
            else -> modeCaptureButtonKind(state)
        }
    }

    private fun modeCaptureButtonKind(state: ViewfinderState): CaptureButtonKind {
        val selfTimerRemaining = state.capture.selfTimerRemaining

        return when (state.mode.category) {
            CameraModeCategory.PHOTO -> when (selfTimerRemaining) {
                null -> CaptureButtonKind.Photo
                else -> CaptureButtonKind.SelfTimer(
                    remaining = selfTimerRemaining,
                    total = state.settings.selfTimerDuration,
                )
            }

            CameraModeCategory.VIDEO -> CaptureButtonKind.Video(
                isRecording = state.recording.isActive(),
                includesAudio = state.settings.includeAudio,
            )

            CameraModeCategory.QR -> CaptureButtonKind.Torch(
                isEnabled = state.session.isTorchEnabled,
            )
        }
    }

    private fun recording(state: ViewfinderState): RecordingUiModel {
        return when (val operation = state.recording.operation) {
            VideoRecordingState.Idle -> RecordingUiModel()

            is VideoRecordingState.Starting -> RecordingUiModel(
                isActive = true,
                isPaused = operation.isPaused,
                isMuted = operation.isMuted,
            )

            is VideoRecordingState.Recording -> RecordingUiModel(
                isActive = true,
                isPaused = operation.isPaused,
                isMuted = operation.isMuted,
                muteToggleVisible = state.settings.includeAudio,
                timerVisible = true,
                duration = operation.duration,
            )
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
