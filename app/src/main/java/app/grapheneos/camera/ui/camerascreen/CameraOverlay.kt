package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    viewfinderScreenModel: ViewfinderScreenModel,
    previewOverlaysScreenModel: PreviewOverlaysScreenModel,
    statusBarScreenModel: StatusBarScreenModel,
    quickSettingsScreenModel: QuickSettingsScreenModel,
    sheet: QuickSettingsNavKey?,
    insets: CameraOverlayInsets,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onQuickSettingsNavigate: (QuickSettingsNavEvent) -> Unit,
    onCaptureButtonClick: () -> Unit,
) {
    if (!insets.isMeasured) return

    val modeStripHeight = maxOf(OVERLAY_ICON_BUTTON_SIZE, modeSelectorItemHeight())
    val layout = insets.captureControlsLayout(modeStripHeight)
    val previewBounds = insets.visiblePreviewBounds
    val previewOverlaysUiState by previewOverlaysScreenModel.uiState.collectAsStateWithLifecycle()

    ViewfinderOverlay(screenModel = viewfinderScreenModel) { uiState ->
        val statusBarVisible = uiState.isSettingsPanelAvailable && !uiState.recording.isActive

        Box(modifier = Modifier.fillMaxSize()) {
            BackgroundLayer(
                previewBounds = previewBounds,
                scrimBounds = insets.modeStripScrimBounds(layout.modeStripTopInset),
            )
            SettingsButtonLayer(
                uiState = uiState,
                previewBottomInset = insets.previewBottomInset,
                layout = layout,
                exposureButtonVisible = previewOverlaysUiState.isExposureAvailable,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onAction = viewfinderScreenModel::onAction,
                onPreviewOverlaysAction = previewOverlaysScreenModel::onAction,
            )
            PreviewOverlaysScreen(
                previewBounds = previewBounds,
                controlsInset = layout.zoomControlsBottomInset,
                screenModel = previewOverlaysScreenModel,
            )
            StatusBarLayer(
                screenModel = statusBarScreenModel,
                visible = statusBarVisible,
                height = insets.previewBounds.top,
                sheetState = sheetState,
                onAction = viewfinderScreenModel::onAction,
            )
            QuickSettingsLayer(
                screenModel = quickSettingsScreenModel,
                sheet = sheet,
                insets = insets,
                layout = layout,
                recordingAudio = uiState.recording.audio,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onNavigate = onQuickSettingsNavigate,
                onAction = viewfinderScreenModel::onAction,
            )
            CaptureControlsLayer(
                uiState = uiState,
                insets = insets,
                layout = layout,
                sheetState = sheetState,
                onSheetOpenChange = onSheetOpenChange,
                onCaptureButtonClick = onCaptureButtonClick,
                onAction = viewfinderScreenModel::onAction,
                onPreviewOverlaysAction = previewOverlaysScreenModel::onAction,
            )
        }
    }
}
