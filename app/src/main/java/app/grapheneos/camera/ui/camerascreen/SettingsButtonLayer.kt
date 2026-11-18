package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.ui.core.theme.SelfIlluminationTheme
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.components.gesture.quickSettingsSheetDrag
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderBottomRow
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState

// The lowest layer, so the controls over it keep their own touches and only the space around them
// drags the sheet.
@Composable
internal fun BoxScope.SettingsButtonLayer(
    uiState: ViewfinderUiState,
    visible: Boolean,
    enabled: Boolean,
    insets: CameraOverlayInsets,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onAction: (ViewfinderAction) -> Unit,
) {
    if (!visible) return

    SelfIlluminationTheme(selfIlluminating = uiState.isSelfIlluminating) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(insets.previewBottom)
                .quickSettingsSheetDrag(
                    state = sheetState,
                    onSettle = onSheetOpenChange,
                ),
        ) {
            ViewfinderBottomRow(
                isVideoMode = uiState.mode.category == CameraModeCategory.VIDEO,
                muteToggleVisible = uiState.recording.muteToggleVisible,
                isMuted = uiState.recording.isMuted,
                onQuickSettingsClick = { onAction(SettingsAction.QuickSettingsButtonClicked) },
                onMutedChange = { muted -> onAction(RecordingAction.MuteToggled(muted = muted)) },
                enabled = enabled,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = insets.bottomRow),
            )
        }
    }
}
