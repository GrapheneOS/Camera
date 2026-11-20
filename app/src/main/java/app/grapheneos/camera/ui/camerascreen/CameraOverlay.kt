package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreen
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.navigation.QuickSettingsNavKey
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreenModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderOverlay
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel

@Composable
internal fun CameraOverlay(
    viewfinder: ViewfinderScreenModel,
    previewOverlays: PreviewOverlaysScreenModel,
    statusBar: StatusBarScreenModel,
    quickSettings: QuickSettingsScreenModel,
    sheetState: QuickSettingsSheetState,
    sheet: QuickSettingsNavKey?,
    insets: CameraOverlayInsets,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onQuickSettingsNavigate: (QuickSettingsNavEvent) -> Unit,
    onCaptureButtonClick: () -> Unit,
) {
    if (!insets.isMeasured) return

    ViewfinderOverlay(screenModel = viewfinder) { uiState ->
        val controlsShown = uiState.isSettingsPanelAvailable &&
            !uiState.captureResult.visible &&
            !uiState.controlsHidden
        val isModeSwitching = uiState.modeTabs.isSwitching
        val statusBarVisible = controlsShown && !uiState.recording.isActive && !isModeSwitching
        val controlsEnabled = sheetState.isHidden &&
            !uiState.preview.lastFrameVisible &&
            !isModeSwitching

        Box(modifier = Modifier.fillMaxSize()) {
            BackgroundLayer(
                previewBounds = insets.previewBounds,
            )
            SettingsButtonLayer(
                uiState = uiState,
                visible = controlsShown,
                enabled = controlsEnabled,
                insets = insets,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onAction = viewfinder::onAction,
            )
            PreviewOverlaysScreen(
                previewBounds = insets.previewBounds,
                shutterRowInset = insets.shutterRowTop,
                screenModel = previewOverlays,
            )
            StatusBarLayer(
                statusBar = statusBar,
                visible = statusBarVisible,
                enabled = controlsEnabled,
                height = insets.previewBounds.top,
                reserveCancelButtonSpace = uiState.cancelButtonVisible,
                sheetState = sheetState,
                onAction = viewfinder::onAction,
            )
            QuickSettingsLayer(
                quickSettings = quickSettings,
                sheet = sheet,
                insets = insets,
                recording = uiState.recording,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onNavigate = onQuickSettingsNavigate,
                onAction = viewfinder::onAction,
            )
            CaptureControlsLayer(
                uiState = uiState,
                previewOverlays = previewOverlays,
                insets = insets,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onCaptureButtonClick = onCaptureButtonClick,
                onAction = viewfinder::onAction,
            )
        }
    }
}
