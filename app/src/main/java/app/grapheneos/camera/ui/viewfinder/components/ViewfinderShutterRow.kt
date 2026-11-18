package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.components.capturebutton.CaptureButtonColors
import app.grapheneos.camera.ui.components.capturebutton.gesture.rememberCaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonDirection
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonHoldEnd
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTarget
import app.grapheneos.camera.ui.components.squarebutton.SQUARE_BUTTON_SIZE
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.core.animation.crossfade
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.components.gesture.rememberShutterDragTracker
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel

@Composable
internal fun ViewfinderShutterRow(
    shutterRow: ShutterRowUiModel,
    lensFacing: LensFacing,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    modifier: Modifier = Modifier,
    buttonColors: SquareButtonColors = SquareButtonColors.fromTheme(),
    onShutterDrag: (ShutterDrag) -> Unit = {},
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val lockTarget = rememberLockTarget(rowWidth = maxWidth)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShutterRowSideSlot(button = shutterRow.startButton) { button ->
                ShutterRowStartButton(
                    button = button,
                    colors = buttonColors,
                    onAction = onAction,
                )
            }
            ShutterRowSlot(size = CaptureButtonSize.Regular.diameter) {
                CenterButton(
                    captureButton = shutterRow.captureButton,
                    lockTarget = lockTarget,
                    colors = captureButtonColors(buttonColors),
                    onCaptureButtonClick = onCaptureButtonClick,
                    onAction = onAction,
                    onShutterDrag = onShutterDrag,
                )
            }
            ShutterRowSideSlot(button = shutterRow.endButton) { button ->
                ShutterRowEndButton(
                    button = button,
                    lensFacing = lensFacing,
                    colors = buttonColors,
                    onAction = onAction,
                )
            }
        }
    }
}

// SpaceEvenly leaves four equal gaps around the three slots.
@Composable
private fun rememberLockTarget(rowWidth: Dp): CaptureButtonTarget {
    val label = stringResource(R.string.lock_recording)

    return remember(rowWidth, label) {
        val captureButtonSize = CaptureButtonSize.Regular.diameter
        val gap = (rowWidth - SQUARE_BUTTON_SIZE * 2 - captureButtonSize) / 4

        CaptureButtonTarget(
            direction = CaptureButtonDirection.Start,
            distance = captureButtonSize / 2 + gap + SQUARE_BUTTON_SIZE / 2,
            icon = Icons.Rounded.Lock,
            accessibilityLabel = label,
        )
    }
}

// Keyed by the kind of button, so a button that only changes its state is not faded.
@Composable
private fun <T : Any> ShutterRowSideSlot(
    button: T?,
    content: @Composable (T) -> Unit,
) {
    ShutterRowSlot(size = SQUARE_BUTTON_SIZE) {
        AnimatedContent(
            targetState = button,
            transitionSpec = { crossfade() },
            contentAlignment = Alignment.Center,
            contentKey = { shown -> shown?.let { it::class } },
        ) { shown ->
            shown?.let { content(it) }
        }
    }
}

@Composable
private fun ShutterRowSlot(
    size: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier.size(size = size),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun CenterButton(
    captureButton: CaptureButtonUiModel,
    lockTarget: CaptureButtonTarget,
    colors: CaptureButtonColors,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    onShutterDrag: (ShutterDrag) -> Unit,
) {
    if (!captureButton.visible) return

    val recordsOnHold = captureButton.recordsOnHold
    val holdState = rememberCaptureButtonHoldState()
    val interactionSource = remember { MutableInteractionSource() }
    val dragTracker = rememberShutterDragTracker(
        holdState = holdState,
        lockTarget = lockTarget,
        interactionSource = interactionSource,
    )

    ViewfinderCaptureButton(
        captureButton = captureButton,
        onClick = onCaptureButtonClick,
        modifier = Modifier.onGloballyPositioned { coordinates ->
            dragTracker.onPositioned(coordinates)
        },
        onHoldStart = {
            onAction(CaptureAction.ShutterHold.Started)
        }.takeIf { recordsOnHold },
        onHoldDrag = { delta ->
            dragTracker.drag(delta)?.let(onShutterDrag)
        },
        onHoldEnd = { end ->
            onAction(holdEndAction(end))
        },
        holdTargets = when {
            recordsOnHold -> listOf(lockTarget)
            else -> emptyList()
        },
        holdState = holdState,
        colors = colors,
        interactionSource = interactionSource,
    )
}

private fun holdEndAction(end: CaptureButtonHoldEnd): ViewfinderAction {
    return when (end) {
        is CaptureButtonHoldEnd.Committed -> CaptureAction.ShutterHold.Locked
        is CaptureButtonHoldEnd.Released -> CaptureAction.ShutterHold.Released
        is CaptureButtonHoldEnd.Cancelled -> CaptureAction.ShutterHold.Released
    }
}

@PreviewLightDark
@Composable
private fun ViewfinderShutterRowPreview() {
    CameraPreviewTheme {
        ViewfinderShutterRow(
            shutterRow = ShutterRowUiModel(),
            lensFacing = LensFacing.BACK,
            onCaptureButtonClick = {},
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ViewfinderShutterRowStartingPreview() {
    CameraPreviewTheme {
        ViewfinderShutterRow(
            shutterRow = ShutterRowUiModel(
                startButton = StartButtonUiModel.Gallery(enabled = false),
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Video(
                        isRecording = true,
                        includesAudio = true,
                    ),
                ),
                endButton = EndButtonUiModel.LensSwitch(enabled = false),
            ),
            lensFacing = LensFacing.BACK,
            onCaptureButtonClick = {},
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ViewfinderShutterRowRecordingPreview() {
    RecordingRowPreview(isPaused = false)
}

@PreviewLightDark
@Composable
private fun ViewfinderShutterRowPausedPreview() {
    RecordingRowPreview(isPaused = true)
}

@Composable
private fun RecordingRowPreview(isPaused: Boolean) {
    CameraPreviewTheme {
        ViewfinderShutterRow(
            shutterRow = ShutterRowUiModel(
                startButton = StartButtonUiModel.PauseResume(isPaused = isPaused),
                captureButton = CaptureButtonUiModel(
                    kind = CaptureButtonKind.Video(
                        isRecording = true,
                        includesAudio = true,
                    ),
                ),
                endButton = EndButtonUiModel.Snapshot,
            ),
            lensFacing = LensFacing.BACK,
            onCaptureButtonClick = {},
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ViewfinderShutterRowResultPreview() {
    CameraPreviewTheme {
        ViewfinderShutterRow(
            shutterRow = ShutterRowUiModel(
                startButton = StartButtonUiModel.Retake,
                captureButton = CaptureButtonUiModel(kind = CaptureButtonKind.Confirm),
                endButton = EndButtonUiModel.PlayResult,
            ),
            lensFacing = LensFacing.BACK,
            onCaptureButtonClick = {},
            onAction = {},
        )
    }
}
