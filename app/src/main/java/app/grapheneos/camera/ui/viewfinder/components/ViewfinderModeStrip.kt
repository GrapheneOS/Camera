package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.components.modeselector.ModeSelector
import app.grapheneos.camera.ui.components.modeselector.ModeSelectorColors
import app.grapheneos.camera.ui.components.modeselector.gesture.rememberModeSelectorState
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.drop

@Composable
internal fun ViewfinderModeStrip(
    modeTabs: ModeTabsUiModel,
    sheetFraction: () -> Float,
    onAction: (ViewfinderAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modes = remember(modeTabs.availableModes) { modeTabs.availableModes.toList() }
    val selectedIndex = modes.indexOf(modeTabs.selectedMode)

    if (selectedIndex < 0) return

    val state = rememberModeSelectorState(initialIndex = selectedIndex)
    val currentOnAction = rememberUpdatedState(onAction)

    LaunchedEffect(state) {
        snapshotFlow { state.isDragging }
            .drop(1)
            .collect { dragging ->
                val action = when {
                    dragging -> CameraAction.ModeStrip.Dragged
                    else -> CameraAction.ModeStrip.TouchCancelled
                }
                currentOnAction.value(action)
            }
    }
    LaunchedEffect(state, modes, modeTabs.selectionId) {
        val target = modeTabs.targetMode
        val stripIndex = state.targetIndex ?: selectedIndex

        when {
            // Reported settled for the model to cancel the switch to a mode that is gone.
            target !in modes -> currentOnAction.value(CameraAction.ModeStrip.Settled(target))
            modes.indexOf(target) != stripIndex -> state.select(index = modes.indexOf(target))
        }
    }

    ModeSelector(
        labels = modes.map { mode -> stringResource(cameraModeLabel(mode)) },
        selectedIndex = selectedIndex,
        onModeSelected = { index -> onAction(CameraAction.ModeStrip.Settled(modes[index])) },
        modifier = modifier,
        onSettleStarted = { index -> onAction(CameraAction.ModeStrip.Released(modes[index])) },
        state = state,
        colors = modeStripColors(sheetFraction = sheetFraction()),
    )
}

// The labels sit on the screen's background, and on the settings sheet as it slides up over them.
@Composable
private fun modeStripColors(sheetFraction: Float): ModeSelectorColors {
    return ModeSelectorColors.fromTheme().copy(
        contentColor = lerp(
            start = MaterialTheme.cameraColors.onBackground,
            stop = MaterialTheme.colorScheme.onSurface,
            fraction = sheetFraction,
        ),
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderModeStripPreview() {
    CameraPreviewTheme {
        ViewfinderModeStrip(
            modeTabs = ModeTabsUiModel(
                visible = true,
                availableModes = persistentSetOf(
                    CameraMode.QR_SCAN,
                    CameraMode.NIGHT,
                    CameraMode.CAMERA,
                    CameraMode.VIDEO,
                ),
            ),
            sheetFraction = { 0f },
            onAction = {},
        )
    }
}
