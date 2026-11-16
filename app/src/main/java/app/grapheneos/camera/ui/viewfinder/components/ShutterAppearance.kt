package app.grapheneos.camera.ui.viewfinder.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.ui.graphics.vector.ImageVector
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTrigger
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterCore
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterTone
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind

internal data class ShutterAppearance(
    @param:StringRes val description: Int,
    val core: ShutterCore,
    val icon: ImageVector? = null,
    val tone: ShutterTone = ShutterTone.Neutral,
    val trigger: CaptureButtonTrigger = CaptureButtonTrigger.Release,
) {

    companion object {
        fun of(kind: CaptureButtonKind): ShutterAppearance {
            return when (kind) {
                is CaptureButtonKind.Torch -> torch(kind)
                is CaptureButtonKind.Video -> video(kind)
                is CaptureButtonKind.QuickVideo -> quickVideo(kind)

                is CaptureButtonKind.Photo -> ShutterAppearance(
                    description = R.string.capture,
                    core = ShutterCore.Disc,
                )

                is CaptureButtonKind.Confirm -> ShutterAppearance(
                    description = R.string.confirm,
                    core = ShutterCore.Disc,
                    icon = Icons.Rounded.Check,
                )

                is CaptureButtonKind.SelfTimer -> ShutterAppearance(
                    description = R.string.cancel_timer,
                    core = ShutterCore.None,
                    icon = Icons.Rounded.Close,
                )
            }
        }

        private fun torch(kind: CaptureButtonKind.Torch): ShutterAppearance {
            return ShutterAppearance(
                description = when {
                    kind.isEnabled -> R.string.turn_torch_off
                    else -> R.string.turn_torch_on
                },
                core = ShutterCore.None,
                icon = when {
                    kind.isEnabled -> Icons.Rounded.FlashlightOn
                    else -> Icons.Rounded.FlashlightOff
                },
            )
        }

        private fun quickVideo(kind: CaptureButtonKind.QuickVideo): ShutterAppearance {
            return ShutterAppearance(
                description = R.string.stop_recording,
                core = when {
                    kind.isLocked -> ShutterCore.Square
                    else -> ShutterCore.Dot
                },
                tone = ShutterTone.Recording,
            )
        }

        private fun video(kind: CaptureButtonKind.Video): ShutterAppearance {
            return ShutterAppearance(
                description = when {
                    kind.isRecording -> R.string.stop_recording
                    kind.includesAudio -> R.string.start_recording
                    else -> R.string.rec_without_audio
                },
                core = when {
                    kind.isRecording -> ShutterCore.Square
                    else -> ShutterCore.Dot
                },
                icon = when {
                    kind.includesAudio -> null
                    else -> Icons.Rounded.MicOff
                },
                tone = when {
                    kind.isRecording -> ShutterTone.Recording
                    else -> ShutterTone.Neutral
                },
                trigger = CaptureButtonTrigger.Press,
            )
        }
    }
}
