package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import kotlin.time.Duration

internal data class PreviewContentState(
    val mode: CameraMode = CameraMode.CAMERA,
    val lensFacing: LensFacing = LensFacing.BACK,
    val isPreviewStreaming: Boolean = false,
    val isTakingPicture: Boolean = false,
    val controlsHidden: Boolean = false,
    val isRecording: Boolean = false,
    val isRecordingHeldOnShutter: Boolean = false,
    val isTransitionFrameVisible: Boolean = false,
    val isCaptureResultVisible: Boolean = false,
    val selfTimerRemaining: Duration? = null,
) {

    fun modeSlot(): ModeSlot {
        return ModeSlot(
            mode = mode,
            lensFacing = lensFacing,
        )
    }
}
