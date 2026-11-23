package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.camerascreen.gesture.rememberShutterDragZoom
import app.grapheneos.camera.ui.components.motion.SETTLE_COLOR_SPEC
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.components.gesture.quickSettingsSheetDrag
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderCancelButton
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderModeGroupToggle
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderModeStrip
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderRecordingTimer
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderShutterRow
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState

private val CANCEL_BUTTON_PADDING = 16.dp

@Composable
internal fun BoxScope.CaptureControlsLayer(
    uiState: ViewfinderUiState,
    previewOverlays: PreviewOverlaysScreenModel,
    insets: CameraOverlayInsets,
    layout: CaptureControlsLayout,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
) {
    val onShutterDrag = rememberShutterDragZoom(
        previewOverlays = previewOverlays,
        insets = insets,
    )
    val buttonColors = animatePanelButtonColors(
        onPanel = insets.previewBottomInset >= layout.shutterRowTopInset,
    )

    ViewfinderShutterRow(
        shutterRow = uiState.shutterRow,
        lensFacing = uiState.lensFacing,
        onCaptureButtonClick = onCaptureButtonClick,
        onAction = onAction,
        onShutterDrag = onShutterDrag,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = layout.shutterRowBottomInset),
        buttonColors = buttonColors,
        geometry = layout.shutterRow,
    )
    ModeStripSlot(
        uiState = uiState,
        previewBottomInset = insets.previewBottomInset,
        layout = layout,
        sheetState = sheetState,
        onSheetOpenChange = onSheetOpenChange,
        onAction = onAction,
    )
    if (uiState.modeTabs.visible) {
        ViewfinderModeGroupToggle(
            selected = uiState.modeTabs.selectedGroup,
            onSelected = { group -> onAction(CameraAction.ModeGroupSelected(group)) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = layout.settingsRowBottomInset),
            onPreview = insets.previewBottomInset < layout.settingsRowTopInset,
        )
    }
    if (uiState.cancelButtonVisible) {
        ViewfinderCancelButton(
            onClick = { onAction(CaptureAction.CancelClicked) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    end = CANCEL_BUTTON_PADDING,
                    top = insets.previewBounds.top + CANCEL_BUTTON_PADDING,
                )
                .graphicsLayer { alpha = 1f - sheetState.visibleFraction() },
            enabled = sheetState.isHidden,
        )
    }
}

@Composable
private fun animatePanelButtonColors(onPanel: Boolean): SquareButtonColors {
    val colors = MaterialTheme.cameraColors
    val containerColor by animateColorAsState(
        targetValue = when {
            onPanel -> colors.controlContainer
            else -> colors.overlayScrim
        },
        animationSpec = SETTLE_COLOR_SPEC,
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            onPanel -> colors.onControlContainer
            else -> colors.overlay
        },
        animationSpec = SETTLE_COLOR_SPEC,
    )

    return SquareButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
    )
}

@Composable
private fun BoxScope.ModeStripSlot(
    uiState: ViewfinderUiState,
    previewBottomInset: Dp,
    layout: CaptureControlsLayout,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onAction: (ViewfinderAction) -> Unit,
) {
    val colors = MaterialTheme.cameraColors
    val labelColor by animateColorAsState(
        targetValue = when {
            previewBottomInset >= layout.modeStripTopInset -> colors.onBackground
            else -> colors.overlay
        },
        animationSpec = SETTLE_COLOR_SPEC,
    )

    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = layout.modeStripBottomInset)
            .height(layout.modeStripHeight),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.recording.timerVisible -> ViewfinderRecordingTimer(
                recording = uiState.recording,
            )

            uiState.modeTabs.visible -> ViewfinderModeStrip(
                modeTabs = uiState.modeTabs,
                contentColor = labelColor,
                sheetFraction = sheetState::visibleFraction,
                onAction = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .quickSettingsSheetDrag(
                        state = sheetState,
                        onSettle = onSheetOpenChange,
                        enabled = uiState.isSettingsPanelAvailable,
                    ),
            )
        }
    }
}
