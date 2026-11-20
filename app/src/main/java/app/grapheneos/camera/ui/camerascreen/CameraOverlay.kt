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
        val settingsAvailable = uiState.isSettingsPanelAvailable &&
            !uiState.captureResult.visible &&
            !uiState.controlsHidden
        val isModeSwitching = uiState.modeTabs.isSwitching
        val statusBarVisible = settingsAvailable && !uiState.recording.isActive && !isModeSwitching
        val controlsEnabled = sheetState.isHidden &&
            !uiState.preview.lastFrameVisible &&
            !isModeSwitching

        Box(modifier = Modifier.fillMaxSize()) {
            BackgroundLayer(
                previewBounds = previewBounds,
                scrimBounds = insets.modeStripScrimBounds(layout.modeStripTopInset),
            )
            SettingsButtonLayer(
                uiState = uiState,
                visible = settingsAvailable,
                enabled = controlsEnabled,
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
                shutterRowTopInset = layout.shutterRowTopInset,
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
