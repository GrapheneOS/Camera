package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.timerchip.TimerChip
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun ViewfinderRecordingTimer(
    recording: RecordingUiModel,
    modifier: Modifier = Modifier,
) {
    TimerChip(
        elapsed = recording.duration,
        modifier = modifier,
        label = when {
            recording.isPaused -> stringResource(R.string.recording_paused)
            else -> null
        },
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderRecordingTimerPreview() {
    CameraPreviewTheme {
        Column {
            ViewfinderRecordingTimer(
                recording = RecordingUiModel(duration = 65.seconds),
            )
            ViewfinderRecordingTimer(
                recording = RecordingUiModel(
                    isPaused = true,
                    duration = 65.seconds,
                ),
            )
        }
    }
}
