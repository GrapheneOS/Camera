package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.domain.capture.model.VideoRecordingState

data class ViewfinderRecordingState(
    val operation: VideoRecordingState = VideoRecordingState.Idle,
    val isSaving: Boolean = false,
    val retriesOnceStreaming: Boolean = false,
    val orientationAtStart: DeviceOrientation? = null,
) {

    fun isActive(): Boolean {
        return operation is VideoRecordingState.Active
    }

    fun isRecording(): Boolean {
        return operation is VideoRecordingState.Recording
    }
}
