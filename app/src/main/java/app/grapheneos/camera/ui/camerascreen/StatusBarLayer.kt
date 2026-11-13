package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreen
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel

@Composable
internal fun StatusBarLayer(
    statusBar: StatusBarScreenModel,
    sheetState: QuickSettingsSheetState,
    enabled: Boolean,
    height: Dp,
    reserveCancelButtonSpace: Boolean,
    onItemClick: (QuickSetting) -> Unit,
) {
    val startPadding = when {
        reserveCancelButtonSpace -> CANCEL_BUTTON_SPACE
        else -> 0.dp
    }

    StatusBarScreen(
        screenModel = statusBar,
        enabled = enabled,
        onItemClick = onItemClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(start = startPadding)
            .graphicsLayer { alpha = 1f - sheetState.visibleFraction() },
    )
}
