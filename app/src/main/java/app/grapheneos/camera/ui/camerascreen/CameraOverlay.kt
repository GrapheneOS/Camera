package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreen
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.navigation.QuickSettingsNavKey
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreen
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreenModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsInsets
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderOverlay
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction

private val SHUTTER_ROW_BOTTOM_PADDING = 18.dp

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
    val shutterRowBottomInset = insets.modeStripTop + SHUTTER_ROW_BOTTOM_PADDING
    val shutterRowInset = shutterRowBottomInset + CaptureButtonSize.Regular.diameter

    ViewfinderOverlay(screenModel = viewfinder) { uiState ->
        val controlsShown = uiState.isSettingsPanelAvailable && !uiState.captureResult.visible
        val isModeSwitching = uiState.modeTabs.isSwitching
        val statusBarVisible = controlsShown && !uiState.recording.isActive && !isModeSwitching
        val controlsEnabled = sheetState.isHidden &&
            !uiState.preview.lastFrameVisible &&
            !isModeSwitching

        Box(modifier = Modifier.fillMaxSize()) {
            PreviewOverlaysScreen(
                previewBounds = insets.previewBounds,
                shutterRowInset = shutterRowInset,
                screenModel = previewOverlays,
            )

            StatusBarLayer(
                visible = statusBarVisible,
                statusBar = statusBar,
                sheetState = sheetState,
                enabled = controlsEnabled,
                height = insets.previewBounds.top,
                reserveCancelButtonSpace = uiState.cancelButtonVisible,
                onItemClick = { setting ->
                    viewfinder.onAction(SettingsAction.StatusBarClicked(setting))
                },
            )
            SettingsButtonLayer(
                uiState = uiState,
                visible = controlsShown,
                enabled = controlsEnabled,
                bottomInset = insets.bottomRow,
                onAction = viewfinder::onAction,
            )
            QuickSettingsScreen(
                screenModel = quickSettings,
                sheetState = sheetState,
                visible = sheet != null,
                insets = QuickSettingsInsets(
                    previewTop = insets.previewBounds.top,
                    previewBottom = insets.previewBottom,
                    shutterRow = shutterRowInset,
                ),
                highlight = sheet?.highlight,
                onVisibleChange = onSheetOpenChange,
                onNavigate = onQuickSettingsNavigate,
            )
            CaptureControlsLayer(
                uiState = uiState,
                shutterRowBottomInset = shutterRowBottomInset,
                modeStripTopInset = insets.modeStripTop,
                modeStripBottomInset = insets.modeStripBottom,
                onPanel = insets.previewBottom >= shutterRowInset,
                onCaptureButtonClick = onCaptureButtonClick,
                onAction = viewfinder::onAction,
            )
        }
    }
}
