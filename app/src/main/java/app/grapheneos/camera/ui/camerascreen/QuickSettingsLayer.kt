package app.grapheneos.camera.ui.camerascreen

import androidx.compose.runtime.Composable
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.navigation.QuickSettingsNavKey
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreen
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreenModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsInsets
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel

@Composable
internal fun QuickSettingsLayer(
    quickSettings: QuickSettingsScreenModel,
    sheet: QuickSettingsNavKey?,
    insets: CameraOverlayInsets,
    layout: CaptureControlsLayout,
    recording: RecordingUiModel,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onNavigate: (QuickSettingsNavEvent) -> Unit,
    onAction: (ViewfinderAction) -> Unit,
) {
    QuickSettingsScreen(
        screenModel = quickSettings,
        sheetState = sheetState,
        visible = sheet != null,
        insets = QuickSettingsInsets(
            previewTop = insets.previewBounds.top,
            previewBottom = insets.previewBottomInset,
            shutterRow = layout.shutterRowTopInset,
            alignedControl = layout.shutterRow.sideButtonSpan,
        ),
        highlight = sheet?.highlight,
        recordingMuted = recordingMuted(recording),
        onVisibleChange = onSheetOpenChange,
        onNavigate = onNavigate,
        onRecordingMutedChange = { muted -> onAction(RecordingAction.MuteToggled(muted)) },
    )
}

private fun recordingMuted(recording: RecordingUiModel): Boolean? {
    return when {
        recording.muteToggleVisible -> recording.isMuted
        else -> null
    }
}
