package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ExposureAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ManualAction
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.components.gesture.quickSettingsSheetDrag
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderBottomRow
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SubSettingUiModel

// The lowest layer, so the controls over it keep their own touches and only the space around them
// drags the sheet.
@Composable
internal fun BoxScope.SettingsButtonLayer(
    uiState: ViewfinderUiState,
    previewBottomInset: Dp,
    layout: CaptureControlsLayout,
    exposureButtonVisible: Boolean,
    manualExpanded: Boolean?,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    onPreviewOverlaysAction: (PreviewOverlaysAction) -> Unit,
) {
    val panelHeight = when {
        uiState.isSettingsPanelAvailable -> maxOf(previewBottomInset, layout.settingsRowTopInset)
        else -> previewBottomInset
    }
    val panelInput = when {
        uiState.isSettingsPanelAvailable -> Modifier.quickSettingsSheetDrag(
            state = sheetState,
            onSettle = onSheetOpenChange,
        )

        // A tap on the panel can otherwise reach the native preview and change focus.
        else -> Modifier.pointerInput(Unit) {
            awaitEachGesture { awaitFirstDown().consume() }
        }
    }

    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(panelHeight)
            .then(panelInput),
    ) {
        if (uiState.isSettingsPanelAvailable) {
            ViewfinderBottomRow(
                modeGroup = uiState.modeTabs.selectedGroup,
                subSetting = uiState.subSetting,
                exposureButtonVisible = exposureButtonVisible,
                manualExpanded = manualExpanded,
                onQuickSettingsClick = { onAction(SettingsAction.QuickSettingsButtonClicked) },
                onQuickSettingsLongClick = {
                    onAction(SettingsAction.QuickSettingsButtonLongClicked)
                },
                onSubSettingClick = { subSetting -> onAction(subSettingClicked(subSetting)) },
                onExposureClick = { onPreviewOverlaysAction(ExposureAction.ButtonClicked) },
                onManualClick = { onPreviewOverlaysAction(ManualAction.ToggleClicked) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = layout.settingsRowBottomInset),
                enabled = sheetState.isHidden,
                buttonColors = animatePanelIconButtonColors(
                    onPanel = layout.isSettingsRowOnPanel(previewBottomInset),
                ),
            )
        }
    }
}

private fun subSettingClicked(subSetting: SubSettingUiModel): ViewfinderAction {
    return when (subSetting) {
        is SubSettingUiModel.Audio -> RecordingAction.MuteToggled(muted = !subSetting.isMuted)
    }
}
