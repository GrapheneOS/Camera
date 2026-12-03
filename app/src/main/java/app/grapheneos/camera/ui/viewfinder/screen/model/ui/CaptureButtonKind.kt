package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.data.core.model.ExtensionMode
import kotlin.time.Duration

@Immutable
sealed interface CaptureButtonKind {

    data object Confirm : CaptureButtonKind

    data class Photo(
        val extensionMode: ExtensionMode?,
    ) : CaptureButtonKind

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
