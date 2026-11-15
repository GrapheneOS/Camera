package app.grapheneos.camera.ui.viewfinder.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.components.capturebutton.CaptureButton
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.lensswitchbutton.LensSwitchButton
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterCore
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterTone
import app.grapheneos.camera.ui.components.squarebutton.SQUARE_BUTTON_SIZE
import app.grapheneos.camera.ui.components.squarebutton.SquareMarkButton
import app.grapheneos.camera.ui.components.squarebutton.model.SquareButtonMark
import app.grapheneos.camera.ui.components.thumbnailbutton.ThumbnailButton
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private val THUMBNAIL_INDICATOR_DELAY = 200.milliseconds

@Composable
internal fun ViewfinderShutterRow(
    shutterRow: ShutterRowUiModel,
    lensFacing: LensFacing,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShutterRowSlot(size = SQUARE_BUTTON_SIZE) {
            shutterRow.startButton?.let { button ->
                StartButton(
                    button = button,
                    onAction = onAction,
                )
            }
        }
        ShutterRowSlot(size = CaptureButtonSize.Regular.diameter) {
            CenterButton(
                captureButton = shutterRow.captureButton,
                onCaptureButtonClick = onCaptureButtonClick,
            )
        }
        ShutterRowSlot(size = SQUARE_BUTTON_SIZE) {
            shutterRow.endButton?.let { button ->
                EndButton(
                    button = button,
                    lensFacing = lensFacing,
                    onAction = onAction,
                )
            }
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
private fun StartButton(
    button: StartButtonUiModel,
    onAction: (ViewfinderAction) -> Unit,
) {
    when (button) {
        is StartButtonUiModel.Gallery -> GalleryButton(
            gallery = button,
            onAction = onAction,
        )

        StartButtonUiModel.Retake -> IconMarkButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            description = R.string.retake,
            onClick = { onAction(CaptureAction.RetakeClicked) },
        )

        is StartButtonUiModel.PauseResume -> PauseResumeButton(
            isPaused = button.isPaused,
            onAction = onAction,
        )

        is StartButtonUiModel.ScanAllCodes -> ScanAllCodesButton(
            isEnabled = button.isEnabled,
            onAction = onAction,
        )
    }
}

@Composable
private fun CenterButton(
    captureButton: CaptureButtonUiModel,
    onCaptureButtonClick: () -> Unit,
) {
    if (!captureButton.visible) return

    ViewfinderCaptureButton(
        captureButton = captureButton,
        onClick = onCaptureButtonClick,
    )
}

@Composable
private fun EndButton(
    button: EndButtonUiModel,
    lensFacing: LensFacing,
    onAction: (ViewfinderAction) -> Unit,
) {
    when (button) {
        is EndButtonUiModel.LensSwitch -> {
            val description = stringResource(R.string.flip_camera)

            LensSwitchButton(
                flipped = lensFacing == LensFacing.FRONT,
                onClick = { onAction(CameraAction.LensSwitchClicked) },
                icon = Icons.Rounded.Cached,
                modifier = Modifier.semantics { contentDescription = description },
                enabled = button.enabled,
            )
        }

        EndButtonUiModel.Snapshot -> {
            val description = stringResource(R.string.capture)

            CaptureButton(
                onClick = { onAction(CaptureAction.ShutterClicked) },
                core = ShutterCore.Disc,
                modifier = Modifier.semantics { contentDescription = description },
                size = CaptureButtonSize.Small,
            )
        }

        EndButtonUiModel.PlayResult -> IconMarkButton(
            icon = Icons.Rounded.PlayArrow,
            description = R.string.play_preview,
            onClick = { onAction(CaptureAction.PlayResultClicked) },
        )
    }
}

@Composable
private fun GalleryButton(
    gallery: StartButtonUiModel.Gallery,
    onAction: (ViewfinderAction) -> Unit,
) {
    val thumbnail = gallery.thumbnail
    val image = remember(thumbnail) { thumbnail?.asImageBitmap() }
    val description = stringResource(R.string.open_gallery)
    var showsProgress by remember(gallery.isAwaitingThumbnail) { mutableStateOf(false) }

    LaunchedEffect(gallery.isAwaitingThumbnail) {
        if (gallery.isAwaitingThumbnail) {
            delay(THUMBNAIL_INDICATOR_DELAY)
            showsProgress = true
        }
    }

    ThumbnailButton(
        image = image,
        onClick = { onAction(CaptureAction.GalleryClicked) },
        modifier = Modifier.semantics { contentDescription = description },
        enabled = gallery.enabled,
        progress = when {
            showsProgress -> RingProgress.Indeterminate
            else -> RingProgress.None
        },
        onLongClick = { onAction(CaptureAction.GalleryLongClicked) },
        onLongClickLabel = stringResource(R.string.share_last_capture),
        placeholderIcon = Icons.Rounded.PhotoLibrary,
    )
}

@Composable
private fun PauseResumeButton(
    isPaused: Boolean,
    onAction: (ViewfinderAction) -> Unit,
) {
    val description = when {
        isPaused -> stringResource(R.string.resume_recording)
        else -> stringResource(R.string.pause_recording)
    }

    SquareMarkButton(
        onClick = { onAction(RecordingAction.RecordingPauseToggled(paused = !isPaused)) },
        mark = when {
            isPaused -> SquareButtonMark.Core(
                core = ShutterCore.Dot,
                tone = ShutterTone.Recording,
            )

            else -> SquareButtonMark.Icon(icon = Icons.Rounded.Pause)
        },
        modifier = Modifier.semantics { contentDescription = description },
    )
}

@Composable
private fun ScanAllCodesButton(
    isEnabled: Boolean,
    onAction: (ViewfinderAction) -> Unit,
) {
    val onClick = { onAction(SettingsAction.ScanAllCodesToggled(enabled = !isEnabled)) }

    when {
        isEnabled -> IconMarkButton(
            icon = Icons.Rounded.Close,
            description = R.string.stop_scanning_all_formats,
            onClick = onClick,
        )

        else -> IconMarkButton(
            icon = Icons.Rounded.QrCodeScanner,
            description = R.string.scan_all_formats,
            onClick = onClick,
        )
    }
}

@Composable
private fun IconMarkButton(
    icon: ImageVector,
    @StringRes description: Int,
    onClick: () -> Unit,
) {
    val label = stringResource(description)

    SquareMarkButton(
        onClick = onClick,
        mark = SquareButtonMark.Icon(icon = icon),
        modifier = Modifier.semantics { contentDescription = label },
    )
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
