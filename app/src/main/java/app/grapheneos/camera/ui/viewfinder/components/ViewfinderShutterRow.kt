package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.motion.crossfade
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel

private val PREVIEW_GEOMETRY = ShutterRowGeometry(
    availableWidth = 411.dp,
    shutterDiameter = CaptureButtonSize.Regular.diameter,
)

@Composable
internal fun ViewfinderShutterRow(
    shutterRow: ShutterRowUiModel,
    lensFacing: LensFacing,
    geometry: ShutterRowGeometry,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    modifier: Modifier = Modifier,
    buttonColors: SquareButtonColors = SquareButtonColors.fromTheme(),
    progressColor: Color = MaterialTheme.cameraColors.overlayAccent,
    onShutterDrag: (ShutterDrag) -> Unit = {},
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .width(geometry.rowWidth)
                .height(geometry.shutterDiameter),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShutterRowSideSlot(
                button = shutterRow.startButton,
                size = geometry.sideSize,
            ) { button ->
                ShutterRowStartButton(
                    button = button,
                    colors = buttonColors,
                    progressColor = progressColor,
                    onAction = onAction,
                )
            }
            Box(
                modifier = Modifier.size(size = geometry.centerSize),
                contentAlignment = Alignment.Center,
            ) {
                ShutterRowCenterButton(
                    captureButton = shutterRow.captureButton,
                    lockDistance = geometry.lockDistance,
                    colors = captureButtonColors(buttonColors),
                    onCaptureButtonClick = onCaptureButtonClick,
                    onAction = onAction,
                    onShutterDrag = onShutterDrag,
                )
            }
            ShutterRowSideSlot(
                button = shutterRow.endButton,
                size = geometry.sideSize,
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
            geometry = PREVIEW_GEOMETRY,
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
            geometry = PREVIEW_GEOMETRY,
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
            geometry = PREVIEW_GEOMETRY,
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
            geometry = PREVIEW_GEOMETRY,
            onCaptureButtonClick = {},
            onAction = {},
        )
    }
}
