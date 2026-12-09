package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
                ScreenshotOverlayButtonRow(toggleChecked = checked)
            }
            ScreenshotOverlayButtonRow(
                toggleChecked = true,
                enabled = false,
            )
        }
    }
}

@Composable
private fun ScreenshotOverlayButtonRow(
    toggleChecked: Boolean?,
    enabled: Boolean = true,
) {
    val toggle = toggleChecked?.let { checked ->
        AttachedToggle(
            checked = checked,
            icon = PREVIEW_MIC_OFF_ICON,
            checkedIcon = PREVIEW_MIC_ICON,
            contentDescription = "Audio",
        )
    }
    OverlayButtonRow(
        trailingItems = listOfNotNull(toggle),
        leadingButton = { shape ->
            OverlayIconButton(
                onClick = {},
                icon = PREVIEW_RESTART_ICON,
                modifier = Modifier.semantics { contentDescription = "Settings" },
                enabled = enabled,
                shape = shape,
            )
        },
    ) { item, shape, revealProgress, isExiting ->
        AttachedOverlayIconToggleButton(
            toggle = item,
            shape = shape,
            revealProgress = revealProgress,
            isExiting = isExiting,
            onCheckedChange = {},
            enabled = enabled,
            colors = OverlayIconToggleButtonColors.tonalFromTheme(
                contentColor = MaterialTheme.colorScheme.error,
            ),
        )
    }
}
