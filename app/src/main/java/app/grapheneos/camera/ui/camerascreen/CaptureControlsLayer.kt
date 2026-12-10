package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.camerascreen.gesture.rememberShutterDragZoom
import app.grapheneos.camera.ui.components.motion.FADE_IN
import app.grapheneos.camera.ui.components.motion.FADE_OUT
import app.grapheneos.camera.ui.components.motion.SETTLE_COLOR_SPEC
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.components.gesture.quickSettingsSheetDrag
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderCancelButton
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderModeGroupToggle
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderModeStrip
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderShutterRow
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel

private val CANCEL_BUTTON_PADDING = 16.dp

@Composable
internal fun BoxScope.CaptureControlsLayer(
    uiState: ViewfinderUiState,
    insets: CameraOverlayInsets,
    layout: CaptureControlsLayout,
    sheetState: QuickSettingsSheetState,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    onPreviewOverlaysAction: (PreviewOverlaysAction) -> Unit,
) {
    val onShutterDrag = rememberShutterDragZoom(
        insets = insets,
        onPreviewOverlaysAction = onPreviewOverlaysAction,
    )
    val onPanel = insets.previewBottomInset >= layout.shutterRowTopInset
    val buttonColors = animatePanelButtonColors(onPanel = onPanel)
    val progressColor = animatePanelAccentColor(onPanel = onPanel)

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
        progressColor = progressColor,
        geometry = layout.shutterRow,
    )
    ModeStripSlot(
        modeTabs = uiState.modeTabs,
        previewBottomInset = insets.previewBottomInset,
        layout = layout,
        sheetState = sheetState,
        settingsPanelAvailable = uiState.isSettingsPanelAvailable,
        onSheetOpenChange = onSheetOpenChange,
        onAction = onAction,
    )
    ModeGroupToggleSlot(
        modeTabs = uiState.modeTabs,
        previewBottomInset = insets.previewBottomInset,
        layout = layout,
        onAction = onAction,
    )
    if (uiState.cancelButtonVisible) {
        ViewfinderCancelButton(
            onClick = { onAction(CaptureAction.CancelClicked) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    end = CANCEL_BUTTON_PADDING,
                    top = insets.previewBounds.top + CANCEL_BUTTON_PADDING,
                )
                .graphicsLayer { alpha = sheetState.hiddenFraction() },
            enabled = sheetState.isHidden,
        )
    }
}

@Composable
private fun BoxScope.ModeGroupToggleSlot(
    modeTabs: ModeTabsUiModel,
    previewBottomInset: Dp,
    layout: CaptureControlsLayout,
    onAction: (ViewfinderAction) -> Unit,
) {
    val visible = modeTabs.visible
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = layout.settingsRowBottomInset),
        enter = FADE_IN,
        exit = FADE_OUT,
    ) {
        ViewfinderModeGroupToggle(
            selected = modeTabs.selectedGroup,
            onSelected = { group ->
                onAction(CameraAction.ModeGroupSelected(group))
            },
            buttonColors = animatePanelIconButtonColors(
                onPanel = previewBottomInset >= layout.settingsRowTopInset,
            ),
            enabled = visible,
        )
    }
}

@Composable
private fun BoxScope.ModeStripSlot(
    modeTabs: ModeTabsUiModel,
    previewBottomInset: Dp,
    layout: CaptureControlsLayout,
    sheetState: QuickSettingsSheetState,
    settingsPanelAvailable: Boolean,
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

    val visible = modeTabs.visible
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = layout.modeStripBottomInset)
            .height(layout.modeStripHeight)
            .wrapContentHeight(align = Alignment.CenterVertically),
        enter = FADE_IN,
        exit = FADE_OUT,
    ) {
        ViewfinderModeStrip(
            modeTabs = modeTabs,
            contentColor = labelColor,
            sheetFraction = sheetState::visibleFraction,
            onAction = onAction,
            modifier = Modifier
                .fillMaxWidth()
                .quickSettingsSheetDrag(
                    state = sheetState,
                    onSettle = onSheetOpenChange,
                    enabled = visible && settingsPanelAvailable,
                ),
            enabled = visible,
        )
    }
}
