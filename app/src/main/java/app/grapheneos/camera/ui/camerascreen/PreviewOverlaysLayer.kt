package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreen
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.PreviewAction
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState

@Composable
internal fun PreviewOverlaysLayer(
    screenModel: PreviewOverlaysScreenModel,
    previewBounds: DpRect,
    controlsInset: Dp,
    sheetState: QuickSettingsSheetState,
) {
    val isCovered = !sheetState.isHidden

    LaunchedEffect(screenModel, isCovered) {
        screenModel.onAction(PreviewAction.PreviewCoveredChanged(isCovered = isCovered))
    }

    PreviewOverlaysScreen(
        previewBounds = previewBounds,
        controlsInset = controlsInset,
        uncoveredFraction = sheetState::hiddenFraction,
        screenModel = screenModel,
    )
}
