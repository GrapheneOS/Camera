package app.grapheneos.camera.domain.capture.model

import kotlin.time.Duration

sealed interface VideoRecordingState {

    data object Idle : VideoRecordingState

    sealed interface Active : VideoRecordingState {
        val isPaused: Boolean
        val audio: RecordingAudio
    }

    // Assumed on until the recording starts without it, so a mute chosen before then is kept.
    data class Starting(
        override val isPaused: Boolean = false,
        override val audio: RecordingAudio = RecordingAudio.ON,
    ) : Active

    data class Recording(
        override val isPaused: Boolean = false,
        override val audio: RecordingAudio = RecordingAudio.ON,
        val duration: Duration = Duration.ZERO,
    ) : Active
}
