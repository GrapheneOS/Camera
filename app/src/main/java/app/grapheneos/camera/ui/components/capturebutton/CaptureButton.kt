package app.grapheneos.camera.ui.components.capturebutton

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.capturebutton.gesture.CaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.gesture.captureButtonInput
import app.grapheneos.camera.ui.components.capturebutton.gesture.rememberCaptureButtonGestureListener
import app.grapheneos.camera.ui.components.capturebutton.gesture.rememberCaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.gesture.rememberCaptureButtonKeyHandler
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonDirection
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonHoldEnd
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTarget
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTrigger
import app.grapheneos.camera.ui.components.motion.LocalContentRotation
import app.grapheneos.camera.ui.components.motion.animateEnabledAlpha
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterCore
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterTone
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.PREVIEW_CLOSE_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_LOCK_ICON

/**
 * Passing [onHoldStart] lets the button be held. While held, its core can be dragged out to
 * [holdTargets], which are drawn outside the button's bounds.
 */
@Composable
internal fun CaptureButton(
    onClick: () -> Unit,
    core: ShutterCore,
    modifier: Modifier = Modifier,
    size: CaptureButtonSize = CaptureButtonSize.Regular,
    tone: ShutterTone = ShutterTone.Neutral,
    enabled: Boolean = true,
    progress: RingProgress = RingProgress.None,
    trigger: CaptureButtonTrigger = CaptureButtonTrigger.Release,
    icon: ImageVector? = null,
    onHoldStart: (() -> Unit)? = null,
    onHoldDrag: (delta: Offset) -> Unit = {},
    onHoldEnd: (CaptureButtonHoldEnd) -> Unit = {},
    holdTargets: List<CaptureButtonTarget> = emptyList(),
    holdState: CaptureButtonHoldState = rememberCaptureButtonHoldState(),
    colors: CaptureButtonColors = CaptureButtonColors.fromTheme(),
    interactionSource: MutableInteractionSource? = null,
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val alpha by animateEnabledAlpha(enabled = enabled)
    val keyHandler = rememberCaptureButtonKeyHandler(
        interactionSource = resolvedInteractionSource,
        enabled = enabled,
    )
    val gestureListener = rememberCaptureButtonGestureListener(
        enabled = enabled,
        trigger = trigger,
        holdState = holdState,
        holdTargets = holdTargets,
        onClick = onClick,
        onHoldStart = onHoldStart,
        onHoldDrag = onHoldDrag,
        onHoldEnd = onHoldEnd,
    )

    Box(
        modifier = modifier
            .size(size = size.diameter)
            .captureButtonInput(
                enabled = enabled,
                isHoldTurnedOff = holdState.isHeld && onHoldStart == null,
                holdTargets = holdTargets,
                listener = gestureListener,
                keyHandler = keyHandler,
                interactionSource = resolvedInteractionSource,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CaptureButtonLayers(
            core = core,
            tone = tone,
            contentAlpha = { alpha },
            progress = progress,
            icon = icon,
            holdTargets = holdTargets,
            holdState = holdState,
            colors = colors,
            interactionSource = resolvedInteractionSource,
        )
    }
}

@Composable
private fun CaptureButtonLayers(
    core: ShutterCore,
    tone: ShutterTone,
    contentAlpha: () -> Float,
    progress: RingProgress,
    icon: ImageVector?,
    holdTargets: List<CaptureButtonTarget>,
    holdState: CaptureButtonHoldState,
    colors: CaptureButtonColors,
    interactionSource: InteractionSource,
) {
    val rotation = LocalContentRotation.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val targetVisibility by animateVisibility(visible = holdState.isHeld)
    val pull = animateHoldPull(
        holdState = holdState,
        targets = holdTargets,
    )

    CaptureButtonTargetBackgrounds(
        targets = holdTargets,
        holdState = holdState,
        visibility = { targetVisibility },
        color = colors.containerColor,
    )
    CaptureButtonFace(
        core = core,
        isPressed = isPressed,
        isHeld = holdState.isHeld,
        isArmed = holdState.armedTarget != null,
        isFocused = isFocused,
        hasProgress = progress != RingProgress.None,
        coreColor = colors.coreColors.color(tone),
        coreAlpha = contentAlpha,
        containerColor = colors.containerColor,
        focusColor = colors.focusColor,
        pull = pull,
        dockProgress = holdDockProgress(pull = pull, targets = holdTargets),
        rotation = rotation,
        modifier = Modifier.fillMaxSize(),
    )
    CaptureButtonProgressIndicator(
        progress = progress,
        color = colors.progressColor,
        trackColor = colors.progressTrackColor,
        modifier = Modifier.fillMaxSize(),
    )
    CaptureButtonIcon(
        icon = icon,
        isPressed = isPressed,
        isHeld = holdState.isHeld,
        tint = colors.contentColor(
            core = core,
            tone = tone,
        ),
        alpha = contentAlpha,
        pull = pull,
        rotation = rotation,
    )
    CaptureButtonTargetIcons(
        targets = holdTargets,
        holdState = holdState,
        visibility = { targetVisibility },
        rotation = rotation,
        tint = colors.contentColor,
    )
}

@PreviewLightDark
@Composable
private fun CaptureButtonPreview() {
    CameraPreviewColumn {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            PreviewCaptureButton(
                core = ShutterCore.Disc,
            )
            PreviewCaptureButton(
                core = ShutterCore.Dot,
            )
            PreviewCaptureButton(
                core = ShutterCore.Square,
                tone = ShutterTone.Recording,
            )
            PreviewCaptureButton(
                core = ShutterCore.Dot,
                tone = ShutterTone.Recording,
            )
            PreviewCaptureButton(
                core = ShutterCore.None,
                icon = PREVIEW_CLOSE_ICON,
            )
            PreviewCaptureButton(
                core = ShutterCore.Disc,
                icon = PREVIEW_CLOSE_ICON,
            )
            PreviewCaptureButton(
                core = ShutterCore.Disc,
                enabled = false,
            )
            PreviewCaptureButton(
                core = ShutterCore.Disc,
                size = CaptureButtonSize.Small,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CaptureButtonProgressPreview() {
    CameraPreviewColumn {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            PreviewCaptureButton(
                core = ShutterCore.Disc,
                progress = RingProgress.Indeterminate,
            )
            PreviewCaptureButton(
                core = ShutterCore.Disc,
                progress = RingProgress.Determinate(
                    fraction = { 0.6f },
                ),
            )
            PreviewCaptureButton(
                core = ShutterCore.None,
                progress = RingProgress.Segmented(
                    segments = 10,
                    fraction = { 0.7f },
                ),
                icon = PREVIEW_CLOSE_ICON,
            )
            PreviewCaptureButton(
                core = ShutterCore.None,
                progress = RingProgress.Segmented(
                    segments = 3,
                    fraction = { 2f / 3 },
                ),
                icon = PREVIEW_CLOSE_ICON,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CaptureButtonHoldPreview() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            PreviewHeldCaptureButton(progress = 0f)
            PreviewHeldCaptureButton(progress = 0.5f)
            PreviewHeldCaptureButton(progress = 1f)
        }
    }
}

@Composable
private fun PreviewHeldCaptureButton(progress: Float) {
    val travelled = with(LocalDensity.current) { PREVIEW_TARGET.distance.toPx() } * progress
    val holdState = remember {
        CaptureButtonHoldState().apply {
            start()
            move(
                offset = Offset(x = -travelled, y = 0f),
                armedTarget = PREVIEW_TARGET.takeIf { progress >= 1f },
            )
        }
    }

    CaptureButton(
        onClick = {},
        core = ShutterCore.Dot,
        modifier = Modifier.padding(start = PREVIEW_TARGET.distance),
        tone = ShutterTone.Recording,
        onHoldStart = {},
        holdTargets = listOf(PREVIEW_TARGET),
        holdState = holdState,
    )
}

@Composable
private fun PreviewCaptureButton(
    core: ShutterCore,
    size: CaptureButtonSize = CaptureButtonSize.Regular,
    tone: ShutterTone = ShutterTone.Neutral,
    enabled: Boolean = true,
    progress: RingProgress = RingProgress.None,
    icon: ImageVector? = null,
) {
    CaptureButton(
        onClick = {},
        core = core,
        size = size,
        tone = tone,
        enabled = enabled,
        progress = progress,
        icon = icon,
    )
}

private val PREVIEW_TARGET = CaptureButtonTarget(
    direction = CaptureButtonDirection.Start,
    distance = 120.dp,
    icon = PREVIEW_LOCK_ICON,
    accessibilityLabel = "Lock",
)
