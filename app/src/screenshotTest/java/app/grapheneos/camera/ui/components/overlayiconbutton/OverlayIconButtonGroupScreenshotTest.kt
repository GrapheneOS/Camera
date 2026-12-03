package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_OFF_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_RESTART_ICON
import com.android.tools.screenshot.PreviewTest

@PreviewTest
@PreviewLightDark
@Composable
private fun OverlayIconButtonGroupStates() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            listOf(null, true, false).forEach { checked ->
                ScreenshotOverlayIconButtonGroup(toggleChecked = checked)
            }
            ScreenshotOverlayIconButtonGroup(
                toggleChecked = true,
                enabled = false,
            )
        }
    }
}

@Composable
private fun ScreenshotOverlayIconButtonGroup(
    toggleChecked: Boolean?,
    enabled: Boolean = true,
) {
    OverlayIconButtonGroup(
        onClick = {},
        icon = PREVIEW_RESTART_ICON,
        contentDescription = "Settings",
        toggle = toggleChecked?.let { checked ->
            AttachedToggle(
                checked = checked,
                icon = PREVIEW_MIC_OFF_ICON,
                checkedIcon = PREVIEW_MIC_ICON,
                contentDescription = "Audio",
            )
        },
        onToggleCheckedChange = {},
        enabled = enabled,
    )
}
