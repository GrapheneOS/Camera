package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.ui.viewfinder.screen.model.input.CaptureControl
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import javax.inject.Inject
import kotlin.time.Duration

interface ViewfinderInteractionsMapper {
    fun map(state: ViewfinderState): ViewfinderInteractions
}

internal class ViewfinderInteractionsMapperImpl @Inject constructor() :
    ViewfinderInteractionsMapper {

    override fun map(state: ViewfinderState): ViewfinderInteractions {
        val isSelfTimerRunning = state.capture.isSelfTimerRunning()
        val hasOperation = state.capture.hasResult() ||
            state.recording.isActive() ||
            isSelfTimerRunning
        val canCancelCaptureSession = state.isCaptureSession &&
            !isSelfTimerRunning &&
            !state.recording.isRecording()
        val isIdle = !hasOperation &&
            !state.capture.isShutterHeld &&
            !state.capture.picture.isTaking
        val canStartQuickVideo = isIdle &&
            state.mode.category == CameraModeCategory.PHOTO &&
            !state.isCaptureSession &&
            state.session.canRecord
        val canOpenQuickSettings = !state.isQrMode() &&
            !state.capture.hasResult() &&
            !state.hidesControls()

        return ViewfinderInteractions(
            canSwitchMode = !hasOperation,
            canSwitchLens = !hasOperation && !state.isQrMode(),
            canOpenGallery = !hasOperation && !state.isCaptureSession,
            canOpenQuickSettings = canOpenQuickSettings,
            canOpenCameraSettings = !state.recording.isActive(),
            canCancelCaptureSession = canCancelCaptureSession,
            canStartQuickVideo = canStartQuickVideo,
            captureControl = captureControl(state),
        )
    }

    private fun captureControl(state: ViewfinderState): CaptureControl {
        return when {
            state.capture.isShutterHeld -> CaptureControl.NONE
            state.capture.hasResult() -> CaptureControl.CONFIRM_RESULT
            state.recording.isActive() -> CaptureControl.STOP_RECORDING
            state.capture.isSelfTimerRunning() -> CaptureControl.CANCEL_SELF_TIMER
            state.capture.picture.isTaking -> CaptureControl.NONE
            else -> modeControl(state)
        }
    }

    private fun modeControl(state: ViewfinderState): CaptureControl {
        return when (state.mode.category) {
            CameraModeCategory.PHOTO -> when (state.settings.selfTimerDuration) {
                Duration.ZERO -> CaptureControl.TAKE_PICTURE
                else -> CaptureControl.START_SELF_TIMER
            }

            CameraModeCategory.VIDEO -> CaptureControl.START_RECORDING
            CameraModeCategory.QR -> CaptureControl.TOGGLE_TORCH
        }
    }
}
