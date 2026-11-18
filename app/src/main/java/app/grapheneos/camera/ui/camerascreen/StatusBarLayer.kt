package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.FADE_IN
import app.grapheneos.camera.ui.components.motion.FADE_OUT
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreen
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction

@Composable
internal fun StatusBarLayer(
    statusBar: StatusBarScreenModel,
    visible: Boolean,
    enabled: Boolean,
    height: Dp,
    reserveCancelButtonSpace: Boolean,
    sheetState: QuickSettingsSheetState,
    onAction: (ViewfinderAction) -> Unit,
) {
    val startPadding = when {
        reserveCancelButtonSpace -> CANCEL_BUTTON_SPACE
        else -> 0.dp
    }

    AnimatedVisibility(
        visible = visible,
        enter = FADE_IN,
        exit = FADE_OUT,
    ) {
        StatusBarScreen(
            screenModel = statusBar,
            enabled = enabled && visible,
            onItemClick = { setting -> onAction(SettingsAction.StatusBarClicked(setting)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(start = startPadding)
                .graphicsLayer { alpha = 1f - sheetState.visibleFraction() },
        )
    }
}
