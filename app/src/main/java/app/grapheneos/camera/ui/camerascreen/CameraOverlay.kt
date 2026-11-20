package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.grapheneos.camera.ui.components.modeselector.modeSelectorItemHeight
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreen
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.navigation.QuickSettingsNavKey
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreenModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderOverlay
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState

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

    val modeStripHeight = maxOf(OVERLAY_ICON_BUTTON_SIZE, modeSelectorItemHeight())
    val layout = insets.captureControlsLayout(modeStripHeight)
    val previewBounds = insets.visiblePreviewBounds

    ViewfinderOverlay(screenModel = viewfinder) { uiState ->
        val controls = OverlayControls(uiState = uiState)

        Box(modifier = Modifier.fillMaxSize()) {
            BackgroundLayer(
                previewBounds = previewBounds,
                scrimBounds = insets.modeStripScrimBounds(layout.modeStripTopInset),
            )
            SettingsButtonLayer(
                uiState = uiState,
                visible = controls.settingsVisible,
                enabled = controls.enabled && sheetState.isHidden,
                previewBottomInset = insets.previewBottomInset,
                layout = layout,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onAction = viewfinder::onAction,
            )
            PreviewOverlaysScreen(
                previewBounds = previewBounds,
                controlsInset = layout.zoomControlsBottomInset,
                screenModel = previewOverlays,
            )
            StatusBarLayer(
                statusBar = statusBar,
                visible = controls.statusBarVisible,
                enabled = controls.enabled && sheetState.isHidden,
                height = insets.previewBounds.top,
                reserveCancelButtonSpace = uiState.cancelButtonVisible,
                sheetState = sheetState,
                onAction = viewfinder::onAction,
            )
            QuickSettingsLayer(
                quickSettings = quickSettings,
                sheet = sheet,
                insets = insets,
                layout = layout,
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
                layout = layout,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onCaptureButtonClick = onCaptureButtonClick,
                onAction = viewfinder::onAction,
            )
        }
    }
}

private class OverlayControls(uiState: ViewfinderUiState) {
    private val isModeSwitching = uiState.modeTabs.isSwitching
    val settingsVisible = uiState.isSettingsPanelAvailable &&
        !uiState.captureResult.visible &&
        !uiState.controlsHidden
    val statusBarVisible = settingsVisible && !uiState.recording.isActive && !isModeSwitching
    val enabled = !uiState.preview.lastFrameVisible && !isModeSwitching
}
