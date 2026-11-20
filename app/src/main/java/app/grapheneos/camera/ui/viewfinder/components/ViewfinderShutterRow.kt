package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.squarebutton.SQUARE_BUTTON_SIZE
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.core.animation.crossfade
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel

private val SHUTTER_ROW_MAX_WIDTH = 384.dp

@Composable
internal fun ViewfinderShutterRow(
    shutterRow: ShutterRowUiModel,
    lensFacing: LensFacing,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    modifier: Modifier = Modifier,
    buttonColors: SquareButtonColors = SquareButtonColors.fromTheme(),
    onShutterDrag: (ShutterDrag) -> Unit = {},
    shutterDiameter: Dp = CaptureButtonSize.Regular.diameter,
) {
    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = SHUTTER_ROW_MAX_WIDTH)
            .fillMaxWidth(),
    ) {
        val centerSize = minOf(shutterDiameter, maxWidth / 2)
        val sideSize = minOf(SQUARE_BUTTON_SIZE, (maxWidth - centerSize) / 2)
        val spaceBetweenButtons = (maxWidth - sideSize * 2 - centerSize) / 4
        val lockDistance = centerSize / 2 + spaceBetweenButtons + sideSize / 2

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(shutterDiameter),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShutterRowSideSlot(
                button = shutterRow.startButton,
                size = sideSize,
            ) { button ->
                ShutterRowStartButton(
                    button = button,
                    colors = buttonColors,
                    onAction = onAction,
                )
            }
            Box(
                modifier = Modifier.size(size = centerSize),
                contentAlignment = Alignment.Center,
            ) {
                ShutterRowCenterButton(
                    captureButton = shutterRow.captureButton,
                    lockDistance = lockDistance,
                    colors = captureButtonColors(buttonColors),
                    onCaptureButtonClick = onCaptureButtonClick,
                    onAction = onAction,
                    onShutterDrag = onShutterDrag,
                )
            }
            ShutterRowSideSlot(
                button = shutterRow.endButton,
                size = sideSize,
            ) { button ->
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

// Keyed by the kind of button, so a button that only changes its state is not faded.
@Composable
private fun <T : Any> ShutterRowSideSlot(
    button: T?,
    size: Dp,
    content: @Composable (T) -> Unit,
) {
    Box(
        modifier = Modifier.size(size = size),
        contentAlignment = Alignment.Center,
    ) {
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
