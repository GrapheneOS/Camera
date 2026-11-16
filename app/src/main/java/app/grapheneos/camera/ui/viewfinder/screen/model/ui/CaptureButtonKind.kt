package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable
import kotlin.time.Duration

@Immutable
sealed interface CaptureButtonKind {

    data object Photo : CaptureButtonKind

    data object Confirm : CaptureButtonKind

    data class Video(
        val isRecording: Boolean,
        val includesAudio: Boolean,
    ) : CaptureButtonKind

    data class QuickVideo(
        val isLocked: Boolean,
    ) : CaptureButtonKind

    data class SelfTimer(
        val remaining: Duration,
        val total: Duration,
    ) : CaptureButtonKind

    data class Torch(
        val isEnabled: Boolean,
    ) : CaptureButtonKind
}
