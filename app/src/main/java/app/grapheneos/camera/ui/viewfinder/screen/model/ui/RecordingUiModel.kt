package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable
import kotlin.time.Duration

@Immutable
data class RecordingUiModel(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val isMuted: Boolean = false,
    val isHeldOnShutter: Boolean = false,
    val muteToggleVisible: Boolean = false,
    val timerVisible: Boolean = false,
    val duration: Duration = Duration.ZERO,
)
