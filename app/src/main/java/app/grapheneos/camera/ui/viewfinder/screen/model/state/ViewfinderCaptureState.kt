package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.domain.capture.model.PictureTakerState
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import kotlin.time.Duration

data class ViewfinderCaptureState(
    val result: ViewfinderCaptureResult? = null,
    val isShutterHeld: Boolean = false,
    val picture: PictureTakerState = PictureTakerState(),
    val selfTimer: SelfTimerState = SelfTimerState.Inactive,
) {

    fun hasResult(): Boolean {
        return result != null
    }

    fun isSelfTimerRunning(): Boolean {
        return selfTimer is SelfTimerState.Running
    }

    fun selfTimerRemaining(): Duration? {
        return when (selfTimer) {
            is SelfTimerState.Inactive -> null
            is SelfTimerState.Running -> selfTimer.remaining
        }
    }
}
