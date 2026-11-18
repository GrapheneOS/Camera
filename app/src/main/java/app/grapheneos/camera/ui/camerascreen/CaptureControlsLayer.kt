package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.SETTLE_COLOR_SPEC
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.core.theme.LocalCameraColors
import app.grapheneos.camera.ui.core.theme.SelfIlluminationTheme
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.components.gesture.quickSettingsSheetDrag
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderCancelButton
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderModeStrip
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderRecordingTimer
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderShutterRow
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState

private val CANCEL_BUTTON_PADDING = 16.dp

internal val CANCEL_BUTTON_SPACE = CANCEL_BUTTON_PADDING + OVERLAY_ICON_BUTTON_SIZE

@Composable
internal fun BoxScope.CaptureControlsLayer(
    uiState: ViewfinderUiState,
    insets: CameraOverlayInsets,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onCaptureButtonClick: () -> Unit,
    onShutterDrag: (ShutterDrag) -> Unit,
    onAction: (ViewfinderAction) -> Unit,
) {
    SelfIlluminationTheme(selfIlluminating = uiState.isSelfIlluminating) {
        val colors = MaterialTheme.cameraColors
        val containerColor by animateColorAsState(
            targetValue = when {
                insets.previewBottom >= insets.shutterRowTop -> colors.controlContainer
                else -> colors.overlayScrim
            },
            animationSpec = SETTLE_COLOR_SPEC,
        )

        CompositionLocalProvider(
            LocalCameraColors provides colors.copy(overlayScrim = containerColor),
        ) {
            ViewfinderShutterRow(
                shutterRow = uiState.shutterRow,
                lensFacing = uiState.lensFacing,
                onCaptureButtonClick = onCaptureButtonClick,
                onAction = onAction,
                onShutterDrag = onShutterDrag,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = insets.shutterRowBottom),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = insets.modeStripBottom)
                .height(insets.modeStripTop - insets.modeStripBottom),
            contentAlignment = Alignment.Center,
        ) {
            when {
                uiState.recording.timerVisible -> ViewfinderRecordingTimer(
                    recording = uiState.recording,
                )

                uiState.modeTabs.visible -> ViewfinderModeStrip(
                    modeTabs = uiState.modeTabs,
                    sheetFraction = sheetState::visibleFraction,
                    onAction = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(unbounded = true)
                        .quickSettingsSheetDrag(
                            state = sheetState,
                            onSettle = onSheetOpenChange,
                            enabled = uiState.isSettingsPanelAvailable,
                        ),
                )
            }
        }
        if (uiState.cancelButtonVisible) {
            ViewfinderCancelButton(
                onClick = { onAction(CaptureAction.CancelClicked) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(all = CANCEL_BUTTON_PADDING),
            )
        }
    }
}
