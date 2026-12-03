package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import kotlin.time.Duration

@Immutable
data class RecordingUiModel(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val audio: RecordingAudio = RecordingAudio.NONE,
    val isHeldOnShutter: Boolean = false,
    val timerVisible: Boolean = false,
    val duration: Duration = Duration.ZERO,
)
