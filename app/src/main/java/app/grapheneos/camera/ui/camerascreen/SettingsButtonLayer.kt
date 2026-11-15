package app.grapheneos.camera.ui.camerascreen

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.ui.core.theme.SelfIlluminationTheme
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderBottomRow
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState

@Composable
internal fun BoxScope.SettingsButtonLayer(
    uiState: ViewfinderUiState,
    visible: Boolean,
    enabled: Boolean,
    bottomInset: Dp,
    onAction: (ViewfinderAction) -> Unit,
) {
    if (!visible) return

    SelfIlluminationTheme(selfIlluminating = uiState.isSelfIlluminating) {
        ViewfinderBottomRow(
            isVideoMode = uiState.mode.category == CameraModeCategory.VIDEO,
            muteToggleVisible = uiState.recording.muteToggleVisible,
            isMuted = uiState.recording.isMuted,
            onQuickSettingsClick = { onAction(SettingsAction.QuickSettingsButtonClicked) },
            onMutedChange = { muted -> onAction(RecordingAction.MuteToggled(muted = muted)) },
            enabled = enabled,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = bottomInset),
        )
    }
}
