package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterCore
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterTone
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.components.squarebutton.SquareMarkButton
import app.grapheneos.camera.ui.components.squarebutton.model.SquareButtonMark
import app.grapheneos.camera.ui.components.thumbnailbutton.ThumbnailButton
import app.grapheneos.camera.ui.components.thumbnailbutton.ThumbnailButtonColors
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ThumbnailUiModel
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private val THUMBNAIL_INDICATOR_DELAY = 200.milliseconds

@Composable
internal fun ShutterRowStartButton(
    button: StartButtonUiModel,
    colors: SquareButtonColors,
    onAction: (ViewfinderAction) -> Unit,
) {
    when (button) {
        is StartButtonUiModel.Gallery -> GalleryButton(
            gallery = button,
            colors = colors,
            onAction = onAction,
        )

        StartButtonUiModel.Retake -> ShutterRowIconButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            description = R.string.retake,
            colors = colors,
            onClick = { onAction(CaptureAction.RetakeClicked) },
        )

        is StartButtonUiModel.PauseResume -> PauseResumeButton(
            isPaused = button.isPaused,
            colors = colors,
            onAction = onAction,
        )

        is StartButtonUiModel.ScanAllCodes -> ScanAllCodesButton(
            isEnabled = button.isEnabled,
            colors = colors,
            onAction = onAction,
        )
    }
}

@Composable
private fun GalleryButton(
    gallery: StartButtonUiModel.Gallery,
    colors: SquareButtonColors,
    onAction: (ViewfinderAction) -> Unit,
) {
    val shown = gallery.thumbnail as? ThumbnailUiModel.Shown
    val isEmpty = gallery.thumbnail == ThumbnailUiModel.Empty
    val image = remember(shown?.bitmap) { shown?.bitmap?.asImageBitmap() }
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
        animateImageChange = shown?.animateChange ?: false,
        enabled = gallery.enabled,
        progress = when {
            showsProgress -> RingProgress.Indeterminate
            else -> RingProgress.None
        },
        onLongClick = { onAction(CaptureAction.GalleryLongClicked) },
        onLongClickLabel = stringResource(R.string.share_last_capture),
        placeholderIcon = Icons.Rounded.PhotoLibrary.takeIf { isEmpty },
        colors = ThumbnailButtonColors.fromTheme().copy(buttonColors = colors),
    )
}

@Composable
private fun PauseResumeButton(
    isPaused: Boolean,
    colors: SquareButtonColors,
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
        colors = colors,
    )
}

@Composable
private fun ScanAllCodesButton(
    isEnabled: Boolean,
    colors: SquareButtonColors,
    onAction: (ViewfinderAction) -> Unit,
) {
    val onClick = { onAction(SettingsAction.ScanAllCodesToggled(enabled = !isEnabled)) }

    when {
        isEnabled -> ShutterRowIconButton(
            icon = Icons.Rounded.Close,
            description = R.string.stop_scanning_all_formats,
            colors = colors,
            onClick = onClick,
        )

        else -> ShutterRowIconButton(
            icon = Icons.Rounded.QrCodeScanner,
            description = R.string.scan_all_formats,
            colors = colors,
            onClick = onClick,
        )
    }
}
