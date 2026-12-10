package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.grapheneos.camera.ui.components.motion.POP_IN
import app.grapheneos.camera.ui.components.motion.POP_OUT
import app.grapheneos.camera.ui.components.motion.ProvideContentRotation
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderRecordingTimer
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel

private val PREVIEW_EDGE_PADDING = 12.dp

@Composable
internal fun BoxScope.RecordingTimerLayer(
    recording: RecordingUiModel,
    rotationDegrees: Float,
    insets: CameraOverlayInsets,
    layout: CaptureControlsLayout,
) {
    val visibleTimer = recording.takeIf { it.timerVisible }?.let {
        VisibleTimer(
            recording = it,
            rotationDegrees = rotationDegrees,
        )
    }

    val transition = updateTransition(
        targetState = visibleTimer,
        label = "Recording timer",
    )
    val shownTimer = visibleTimer ?: transition.currentState
    // The mode strip sits above Quick Settings. A timer at the preview edge sits behind it.
    val zIndex = when (shownTimer?.position) {
        TimerPosition.ModeStrip -> 1f
        else -> 0f
    }

    transition.AnimatedContent(
        modifier = Modifier
            .matchParentSize()
            .zIndex(zIndex),
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None using null },
        contentKey = { it != null },
    ) { timer ->
        if (timer != null) {
            PositionedRecordingTimer(
                timer = timer,
                insets = insets,
                layout = layout,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AnimatedVisibilityScope.PositionedRecordingTimer(
    timer: VisibleTimer,
    insets: CameraOverlayInsets,
    layout: CaptureControlsLayout,
    modifier: Modifier = Modifier,
) {
    val preview = insets.visiblePreviewBounds
    val previewWidth = preview.right - preview.left
    val previewHeight = preview.bottom - preview.top
    val minimumPreviewSize = PREVIEW_EDGE_PADDING * 2
    val position = when {
        minOf(previewWidth, previewHeight) <= minimumPreviewSize -> TimerPosition.ModeStrip
        else -> timer.position
    }

    Box(modifier = modifier) {
        val positionModifier = when (position) {
            TimerPosition.ModeStrip -> {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = layout.modeStripBottomInset)
                    .height(layout.modeStripHeight)
            }

            TimerPosition.LeftPreviewEdge, TimerPosition.RightPreviewEdge -> {
                val rightInset = insets.windowSize.width - preview.right
                val bottomInset = insets.windowSize.height - preview.bottom

                Modifier
                    .matchParentSize()
                    .absolutePadding(
                        left = preview.left.coerceAtLeast(0.dp) + PREVIEW_EDGE_PADDING,
                        top = preview.top.coerceAtLeast(0.dp) + PREVIEW_EDGE_PADDING,
                        right = rightInset.coerceAtLeast(0.dp) + PREVIEW_EDGE_PADDING,
                        bottom = bottomInset.coerceAtLeast(0.dp) + PREVIEW_EDGE_PADDING,
                    )
            }
        }

        Box(
            modifier = positionModifier,
            contentAlignment = position.alignment,
        ) {
            ProvideContentRotation(degrees = timer.rotationDegrees) {
                ViewfinderRecordingTimer(
                    recording = timer.recording,
                    modifier = Modifier.animateEnterExit(
                        enter = POP_IN,
                        exit = POP_OUT,
                    ),
                )
            }
        }
    }
}

private data class VisibleTimer(
    val recording: RecordingUiModel,
    val rotationDegrees: Float,
) {
    // The viewfinder layout stays upright when the recording is landscape.
    val position = when (rotationDegrees) {
        90f -> TimerPosition.LeftPreviewEdge
        270f -> TimerPosition.RightPreviewEdge
        else -> TimerPosition.ModeStrip
    }
}

private enum class TimerPosition(
    val alignment: Alignment,
) {
    ModeStrip(alignment = Alignment.Center),
    LeftPreviewEdge(alignment = AbsoluteAlignment.CenterLeft),
    RightPreviewEdge(alignment = AbsoluteAlignment.CenterRight),
}
