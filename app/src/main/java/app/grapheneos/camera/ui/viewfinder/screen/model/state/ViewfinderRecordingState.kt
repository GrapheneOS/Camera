package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.input.VolumeKey

data class ViewfinderRecordingState(
    val operation: VideoRecordingState = VideoRecordingState.Idle,
    val isSaving: Boolean = false,
    val retriesOnceStreaming: Boolean = false,
    val orientationAtStart: DeviceOrientation? = null,
    val quickVideo: QuickVideoPhase? = null,
    val isLightEnabled: Boolean = false,
    val heldVolumeKey: VolumeKey? = null,
) {

    fun isActive(): Boolean {
        return operation is VideoRecordingState.Active
    }

    fun isRecording(): Boolean {
        return operation is VideoRecordingState.Recording
    }

    fun isHeldOnShutter(): Boolean {
        return quickVideo == QuickVideoPhase.Held(QuickVideoInput.SHUTTER)
    }

    fun hidesControls(): Boolean {
        return quickVideo is QuickVideoPhase.Held && isRecording()
    }

    fun hidesSideButtons(): Boolean {
        return quickVideo is QuickVideoPhase.Held || quickVideo == QuickVideoPhase.Released
    }
}
