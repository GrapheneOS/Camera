package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.ui.components.capturebutton.CaptureButton
import app.grapheneos.camera.ui.components.capturebutton.CaptureButtonColors
import app.grapheneos.camera.ui.components.capturebutton.gesture.CaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.gesture.rememberCaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonHoldEnd
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTarget
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun ViewfinderCaptureButton(
    captureButton: CaptureButtonUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHoldStart: (() -> Unit)? = null,
    onHoldDrag: (delta: Offset) -> Unit = {},
    onHoldEnd: (CaptureButtonHoldEnd) -> Unit = {},
    holdTargets: List<CaptureButtonTarget> = emptyList(),
    holdState: CaptureButtonHoldState = rememberCaptureButtonHoldState(),
    colors: CaptureButtonColors = CaptureButtonColors.fromTheme(),
    interactionSource: MutableInteractionSource? = null,
) {
    val appearance = ShutterAppearance.of(captureButton.kind)
    val description = stringResource(appearance.description)
    val selfTimerProgress = rememberSelfTimerProgress(
        selfTimer = captureButton.kind as? CaptureButtonKind.SelfTimer,
    )
    val waitingProgress = rememberWaitingProgress(isWaiting = captureButton.isProcessing)

    CaptureButton(
        onClick = onClick,
        core = appearance.core,
        modifier = modifier.semantics { contentDescription = description },
        tone = appearance.tone,
        enabled = captureButton.enabled,
        progress = when (selfTimerProgress) {
            RingProgress.None -> waitingProgress
            else -> selfTimerProgress
        },
        trigger = appearance.trigger,
        icon = appearance.icon,
        onHoldStart = onHoldStart,
        onHoldDrag = onHoldDrag,
        onHoldEnd = onHoldEnd,
        holdTargets = holdTargets,
        holdState = holdState,
        colors = colors,
        interactionSource = interactionSource,
    )
}

@Composable
internal fun captureButtonColors(buttonColors: SquareButtonColors): CaptureButtonColors {
    return CaptureButtonColors.fromTheme().copy(
        containerColor = buttonColors.containerColor,
        contentColor = buttonColors.contentColor,
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderCaptureButtonPreview() {
    CameraPreviewTheme {
        Row {
            ViewfinderCaptureButton(
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Photo(extensionMode = null),
                ),
                onClick = {},
            )
            ViewfinderCaptureButton(
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Photo(extensionMode = ExtensionMode.NIGHT),
                ),
                onClick = {},
            )
            ViewfinderCaptureButton(
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Video(
                        isRecording = false,
                        includesAudio = false,
                    ),
                ),
                onClick = {},
            )
            ViewfinderCaptureButton(
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.SelfTimer(
                        remaining = 3.seconds,
                        total = 10.seconds,
                    ),
                ),
                onClick = {},
            )
            ViewfinderCaptureButton(
                captureButton = CaptureButtonUiModel(kind = CaptureButtonKind.Confirm),
                onClick = {},
            )
        }
    }
}
