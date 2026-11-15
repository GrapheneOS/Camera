package app.grapheneos.camera.domain.capture.model

import kotlin.time.Duration

sealed interface VideoRecordingState {

    data object Idle : VideoRecordingState

    sealed interface Active : VideoRecordingState {
        val isPaused: Boolean
        val isMuted: Boolean
    }

    data class Starting(
        override val isPaused: Boolean = false,
        override val isMuted: Boolean = false,
    ) : Active

    data class Recording(
        override val isPaused: Boolean = false,
        override val isMuted: Boolean = false,
        val duration: Duration = Duration.ZERO,
    ) : Active
}
