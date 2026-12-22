package app.grapheneos.camera.ui.statusbar.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.VideoQuality
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.statusbar.screen.model.StatusItemUiModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private val PREVIEW_HEIGHT = 62.dp

private val PREVIEW_PHOTO_ITEMS = persistentListOf(
    StatusItemUiModel.Flash(mode = FlashMode.AUTO),
    StatusItemUiModel.SelfTimer(duration = 5.seconds),
)

private val PREVIEW_VIDEO_ITEMS = persistentListOf(
    StatusItemUiModel.Flash(mode = FlashMode.ON),
    StatusItemUiModel.Resolution(quality = VideoQuality.FHD),
)

@Composable
internal fun StatusBar(
    items: ImmutableList<StatusItemUiModel>,
    enabled: Boolean,
    onItemClick: (QuickSetting) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var cutout by remember { mutableStateOf(Rect.Zero) }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Layout(
            content = {
                items.forEach { item ->
                    StatusItem(
                        item = item,
                        enabled = enabled,
                        onClick = onItemClick,
                    )
                }
            },
            modifier = modifier.onPlaced { coordinates ->
                cutout = topCutout(
                    view = view,
                    coordinates = coordinates,
                )
            },
            measurePolicy = remember(cutout) { StatusBarMeasurePolicy(cutout = cutout) },
        )
    }
}

@PreviewLightDark
@Composable
private fun StatusBarPhotoPreview() {
    CameraPreviewTheme {
        StatusBar(
            items = PREVIEW_PHOTO_ITEMS,
            enabled = true,
            onItemClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(PREVIEW_HEIGHT),
        )
    }
}

@PreviewLightDark
@Composable
private fun StatusBarVideoPreview() {
    CameraPreviewTheme {
        StatusBar(
            items = PREVIEW_VIDEO_ITEMS,
            enabled = true,
            onItemClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(PREVIEW_HEIGHT),
        )
    }
}
