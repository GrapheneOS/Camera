package app.grapheneos.camera.ui.components.adjustmentbar

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.adjustmentbar.gesture.AdjustmentBarState
import app.grapheneos.camera.ui.components.adjustmentbar.gesture.adjustmentBarPress
import app.grapheneos.camera.ui.components.adjustmentbar.gesture.rememberAdjustmentBarState
import app.grapheneos.camera.ui.components.motion.animateEnabledAlpha
import app.grapheneos.camera.ui.components.ruler.RULER_SIZE
import app.grapheneos.camera.ui.components.ruler.RulerMetrics
import app.grapheneos.camera.ui.components.ruler.rememberRulerBindings
import app.grapheneos.camera.ui.components.ruler.rememberRulerMetrics
import app.grapheneos.camera.ui.components.ruler.rulerInput
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.preview.PREVIEW_BRIGHTNESS_HIGH_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_BRIGHTNESS_LOW_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_COOL_TINT
import app.grapheneos.camera.ui.core.preview.PREVIEW_WARM_TINT

/**
 * The indicator stays in the center and the scale moves under it. [onValueChange] is called for
 * every tick that passes the indicator during a drag, and for the nearest tick on release before
 * [onValueChangeFinished]. Tapping or holding [startIcon] or [endIcon] steps toward that end of
 * [valueRange]. Any change of [value] that is not a drag, such as a step or a reset, is animated to.
 * [onPressChanged] reports a hold on the scale or either icon until all pointers are released,
 * the gesture is canceled, or the bar is disabled or removed. Set [showContainer] to false when the
 * caller draws the container behind the bar. A [defaultValue] inside [valueRange] is marked on the
 * scale, and major ticks are counted from it.
 */
@Composable
internal fun AdjustmentBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    majorTickInterval: Int = 4,
    defaultValue: Float? = null,
    startIcon: ImageVector? = null,
    endIcon: ImageVector? = null,
    showContainer: Boolean = true,
    onValueChangeFinished: () -> Unit = {},
    onPressChanged: (Boolean) -> Unit = {},
    colors: AdjustmentBarColors = AdjustmentBarColors.fromTheme(),
    interactionSource: MutableInteractionSource? = null,
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val currentOnPressChanged by rememberUpdatedState(onPressChanged)
    val scale = remember(valueRange, steps, majorTickInterval, defaultValue) {
        AdjustmentBarScale(
            valueRange = valueRange,
            steps = steps,
            majorTickInterval = majorTickInterval,
            defaultValue = defaultValue,
        )
    }
    val metrics = rememberRulerMetrics()
    val state = rememberAdjustmentBarState(
        value = value,
        scale = scale,
        bindings = rememberRulerBindings(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            tickSpacing = metrics.tickSpacing,
        ),
    )
    val tint = rememberAdjustmentBarTint(colors = colors)
    val alpha by animateEnabledAlpha(enabled = enabled)

    Box(
        modifier = modifier
            .size(size = RULER_SIZE)
            .graphicsLayer { this.alpha = alpha }
            .adjustmentBarPress(
                enabled = enabled,
                onPressChanged = { pressed -> currentOnPressChanged(pressed) },
            )
            .rulerInput(
                state = state,
                rangeInfo = ProgressBarRangeInfo(
                    current = value,
                    range = valueRange,
                    steps = steps,
                ),
                enabled = enabled,
                layoutDirection = LocalLayoutDirection.current,
                interactionSource = resolvedInteractionSource,
            ),
    ) {
        AdjustmentBarLayers(
            state = state,
            enabled = enabled,
            scale = scale,
            startIcon = startIcon,
            endIcon = endIcon,
            showContainer = showContainer,
            tint = tint,
            metrics = metrics,
            colors = colors,
            interactionSource = resolvedInteractionSource,
        )
    }
}

@Composable
private fun BoxScope.AdjustmentBarLayers(
    state: AdjustmentBarState,
    enabled: Boolean,
    scale: AdjustmentBarScale,
    startIcon: ImageVector?,
    endIcon: ImageVector?,
    showContainer: Boolean,
    tint: AdjustmentBarTint,
    metrics: RulerMetrics,
    colors: AdjustmentBarColors,
    interactionSource: InteractionSource,
) {
    val isFocused by interactionSource.collectIsFocusedAsState()

    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val window = adjustmentBarWindow(
                    height = size.height,
                    hasStartIcon = startIcon != null,
                    hasEndIcon = endIcon != null,
                )

                onDrawBehind {
                    drawAdjustmentBar(
                        position = state.position,
                        scale = scale,
                        window = window,
                        isFocused = isFocused,
                        showContainer = showContainer,
                        tint = tint,
                        metrics = metrics,
                        colors = colors,
                    )
                }
            },
    )
    if (startIcon != null) {
        AdjustmentBarIcon(
            icon = startIcon,
            tint = colors.startIconColor,
            enabled = enabled,
            tryStep = { state.stepWithFeedback(ticks = -1) },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(size = RULER_SIZE.height),
        )
    }
    if (endIcon != null) {
        AdjustmentBarIcon(
            icon = endIcon,
            tint = colors.endIconColor,
            enabled = enabled,
            tryStep = { state.stepWithFeedback(ticks = 1) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(size = RULER_SIZE.height),
        )
    }
}

@PreviewLightDark
@Composable
private fun AdjustmentBarPreview() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            PreviewAdjustmentBar(value = 0f)
            PreviewAdjustmentBar(value = 7f)
            PreviewAdjustmentBar(value = -12f)
            PreviewAdjustmentBar(
                value = 2f,
                hasIcons = false,
            )
            PreviewAdjustmentBar(
                value = 0f,
                enabled = false,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AdjustmentBarTintPreview() {
    CameraPreviewColumn {
        val colors = AdjustmentBarColors.fromTheme().copy(
            startTint = PREVIEW_COOL_TINT,
            endTint = PREVIEW_WARM_TINT,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            PreviewAdjustmentBar(
                value = -6f,
                colors = colors,
            )
            PreviewAdjustmentBar(
                value = 6f,
                colors = colors,
            )
            PreviewAdjustmentBar(
                value = 12f,
                colors = colors,
            )
        }
    }
}

@Composable
private fun PreviewAdjustmentBar(
    value: Float,
    hasIcons: Boolean = true,
    enabled: Boolean = true,
    colors: AdjustmentBarColors = AdjustmentBarColors.fromTheme(),
) {
    var currentValue by remember { mutableFloatStateOf(value) }

    AdjustmentBar(
        value = currentValue,
        onValueChange = { currentValue = it },
        valueRange = -12f..12f,
        steps = 23,
        enabled = enabled,
        startIcon = PREVIEW_BRIGHTNESS_LOW_ICON.takeIf { hasIcons },
        endIcon = PREVIEW_BRIGHTNESS_HIGH_ICON.takeIf { hasIcons },
        colors = colors,
    )
}
