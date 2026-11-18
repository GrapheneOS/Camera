package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.grapheneos.camera.ui.common.components.bottomBar
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreen
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.navigation.QuickSettingsNavKey
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreenModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderOverlay
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction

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
    val onShutterDrag = previewOverlays.rememberShutterDragZoom(insets)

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
            QuickSettingsLayer(
                quickSettings = quickSettings,
                sheetState = sheetState,
                sheet = sheet,
                insets = insets,
                recording = uiState.recording,
                onSheetOpenChange = onSheetOpenChange,
                onNavigate = onQuickSettingsNavigate,
                onAction = viewfinder::onAction,
            )
            CaptureControlsLayer(
                uiState = uiState,
                insets = insets,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onCaptureButtonClick = onCaptureButtonClick,
                onShutterDrag = onShutterDrag,
                onAction = viewfinder::onAction,
            )
        }
    }
}

@Composable
private fun PreviewOverlaysScreenModel.rememberShutterDragZoom(
    insets: CameraOverlayInsets,
): (ShutterDrag) -> Unit {
    val bottomY = insets.height - WindowInsets.bottomBar.asPaddingValues().calculateBottomPadding()

    return remember(this, insets, bottomY) {
        { drag: ShutterDrag ->
            onAction(
                ZoomAction.ShutterDragged(
                    offset = drag.offsetY,
                    upwardTravel = drag.pressY - insets.previewCenterY,
                    downwardTravel = bottomY - drag.pressY,
                ),
            )
        }
    }
}
