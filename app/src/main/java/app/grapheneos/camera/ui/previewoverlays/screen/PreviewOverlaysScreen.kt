package app.grapheneos.camera.ui.previewoverlays.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.grapheneos.camera.ui.components.compositiongrid.CompositionGrid
import app.grapheneos.camera.ui.components.compositiongrid.model.CompositionGridPattern
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.CameraPreviewViewfinder
import app.grapheneos.camera.ui.previewoverlays.components.ManualControls
import app.grapheneos.camera.ui.previewoverlays.components.PreviewControls
import app.grapheneos.camera.ui.previewoverlays.components.PreviewFocus
import app.grapheneos.camera.ui.previewoverlays.components.PreviewLayer
import app.grapheneos.camera.ui.previewoverlays.components.PreviewLevel
import app.grapheneos.camera.ui.previewoverlays.components.SelfTimerCountdown
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction as Action
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.LifecycleAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.FocusUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.LevelUiState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.PreviewOverlaysUiState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val CONTROLS_GAP = 8.dp
private val MANUAL_EDGE_PADDING = 8.dp

@Composable
internal fun PreviewOverlaysScreen(
    previewBounds: DpRect,
    controlsInset: Dp,
    modifier: Modifier = Modifier,
    uncoveredFraction: () -> Float = { 1f },
    screenModel: PreviewOverlaysScreenModel = viewModel<PreviewOverlaysViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()
    val level = screenModel.levelUiState.collectAsStateWithLifecycle()
    val zoomRatio = screenModel.zoomRatio.collectAsStateWithLifecycle()

    LifecycleResumeEffect(screenModel) {
        screenModel.onAction(LifecycleAction.ScreenResumed)
        onPauseOrDispose { screenModel.onAction(LifecycleAction.ScreenPaused) }
    }

    PreviewOverlaysContent(
        uiState = uiState,
        level = level,
        zoomRatio = { zoomRatio.value },
        previewBounds = previewBounds,
        controlsInset = controlsInset,
        modifier = modifier,
        uncoveredFraction = uncoveredFraction,
        onAction = screenModel::onAction,
    )
}

@Composable
private fun PreviewOverlaysContent(
    uiState: PreviewOverlaysUiState,
    level: State<LevelUiState>,
    zoomRatio: () -> Float,
    previewBounds: DpRect,
    controlsInset: Dp,
    modifier: Modifier = Modifier,
    uncoveredFraction: () -> Float = { 1f },
    onAction: (Action) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        PreviewIndicators(
            gridPattern = uiState.gridPattern,
            focus = uiState.focus,
            selfTimerRemaining = uiState.selfTimerRemaining,
            level = level,
            previewBounds = previewBounds,
            uncoveredFraction = uncoveredFraction,
        )
        uiState.manual?.let { manual ->
            Box(
                modifier = Modifier
                    .padding(top = previewBounds.top)
                    .height(height = previewBounds.bottom - previewBounds.top)
                    .padding(start = MANUAL_EDGE_PADDING),
                contentAlignment = Alignment.CenterStart,
            ) {
                ManualControls(
                    manual = manual,
                    onAction = onAction,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = controlsInset + CONTROLS_GAP),
        ) {
            PreviewControls(
                control = uiState.control,
                zoomRatio = zoomRatio,
                onAction = onAction,
                alpha = uncoveredFraction,
            )
        }
    }
}

@Composable
private fun BoxScope.PreviewIndicators(
    gridPattern: CompositionGridPattern?,
    focus: FocusUiModel?,
    selfTimerRemaining: Duration?,
    level: State<LevelUiState>,
    previewBounds: DpRect,
    uncoveredFraction: () -> Float,
) {
    PreviewLayer(bounds = previewBounds) {
        gridPattern?.let { pattern ->
            CompositionGrid(
                pattern = pattern,
                modifier = Modifier.matchParentSize(),
            )
        }
        PreviewLevel(
            level = level,
            alpha = uncoveredFraction,
            modifier = Modifier.align(Alignment.Center),
        )
        focus?.let { visibleFocus ->
            PreviewFocus(
                focus = visibleFocus,
                alpha = uncoveredFraction,
            )
        }
        selfTimerRemaining?.let { remaining ->
            SelfTimerCountdown(
                remaining = remaining,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewOverlaysPreview() {
    CameraPreviewColumn {
        CameraPreviewViewfinder(
            modifier = Modifier.size(
                width = 240.dp,
                height = 320.dp,
            ),
        ) {
            PreviewOverlaysContent(
                uiState = PreviewOverlaysUiState(
                    gridPattern = CompositionGridPattern.GoldenRatio,
                    selfTimerRemaining = 3.seconds,
                ),
                level = rememberUpdatedState(LevelUiState()),
                zoomRatio = { 1f },
                previewBounds = DpRect(
                    left = 0.dp,
                    top = 0.dp,
                    right = 240.dp,
                    bottom = 320.dp,
                ),
                controlsInset = 0.dp,
            )
        }
    }
}
