package app.grapheneos.camera.ui.components.zoom

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.animateEnabledAlpha
import app.grapheneos.camera.ui.components.motion.revealResizing
import app.grapheneos.camera.ui.components.pillselector.PillSelectorColors
import app.grapheneos.camera.ui.components.ruler.RULER_SIZE
import app.grapheneos.camera.ui.components.ruler.RulerMetrics
import app.grapheneos.camera.ui.components.ruler.rememberRulerBindings
import app.grapheneos.camera.ui.components.ruler.rememberRulerMetrics
import app.grapheneos.camera.ui.components.ruler.rulerControls
import app.grapheneos.camera.ui.components.zoom.gesture.ZoomBarState
import app.grapheneos.camera.ui.components.zoom.gesture.ZoomControlExpander
import app.grapheneos.camera.ui.components.zoom.gesture.rememberZoomBarState
import app.grapheneos.camera.ui.components.zoom.gesture.rememberZoomControlExpander
import app.grapheneos.camera.ui.components.zoom.gesture.zoomControlInput
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn

/**
 * Collapsed, it shows [stops], and a tap on one reports it through [onStopClick]. A horizontal
 * swipe or a long press on the stops calls [onExpand], and the same touch goes on moving the value
 * as on the expanded bar. [expanded] belongs to the caller: it expands on [onExpand] and collapses
 * whenever the screen decides to. [onPressChanged] reports a hold until release or cancellation,
 * so a screen that collapses on a timer can wait for the release. [expandLabel] names
 * the accessibility action that expands the stops, the only way to the bar without a gesture.
 * [zoomInLabel] and [zoomOutLabel] name the accessibility actions that move the value one tick of
 * the bar, collapsed or expanded. The left and right arrow keys do the same, and on the stops they
 * expand them too; keyboard focus moves along as the control expands and collapses.
 * Set [animateValueChanges] to false when [value] is already driven by a continuous gesture, and
 * [holdAtStops] to false where a drag must never pause on a stop, as in a video being recorded.
 * Set [showContainer] to false when the caller draws the container behind the control.
 */
@Composable
internal fun ZoomControl(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    stops: List<Float>,
    valueSuffix: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onStopClick: (Float) -> Unit,
    expandLabel: String,
    zoomInLabel: String,
    zoomOutLabel: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showCurrentValue: Boolean = true,
    showContainer: Boolean = true,
    animateValueChanges: Boolean = true,
    holdAtStops: Boolean = true,
    onValueChangeFinished: () -> Unit = {},
    onPressChanged: (Boolean) -> Unit = {},
    barColors: ZoomBarColors = ZoomBarColors.fromTheme(),
    stopsColors: PillSelectorColors = PillSelectorColors.fromTheme(),
    interactionSource: MutableInteractionSource? = null,
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val scale = remember(valueRange, stops) {
        ZoomBarScale(
            valueRange = valueRange,
            stops = stops,
        )
    }
    val metrics = rememberRulerMetrics()
    val state = rememberZoomBarState(
        value = value,
        scale = scale,
        bindings = rememberRulerBindings(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            tickSpacing = metrics.tickSpacing,
        ),
        animateValueChanges = animateValueChanges,
        holdAtStops = holdAtStops,
    )
    val expander = rememberZoomControlExpander(
        enabled = enabled,
        expanded = expanded,
        onExpand = onExpand,
        onPressChanged = onPressChanged,
    )
    val alpha by animateEnabledAlpha(enabled = enabled)

    ZoomControlLayers(
        value = value,
        stops = stops,
        valueSuffix = valueSuffix,
        expanded = expanded,
        expander = expander,
        onStopClick = onStopClick,
        expandLabel = expandLabel,
        zoomInLabel = zoomInLabel,
        zoomOutLabel = zoomOutLabel,
        enabled = enabled,
        showCurrentValue = showCurrentValue,
        showContainer = showContainer,
        alpha = { alpha },
        state = state,
        scale = scale,
        metrics = metrics,
        barColors = barColors,
        stopsColors = stopsColors,
        interactionSource = resolvedInteractionSource,
        modifier = modifier.zoomControlInput(
            state = state,
            expander = expander,
            enabled = enabled,
            layoutDirection = LocalLayoutDirection.current,
            interactionSource = resolvedInteractionSource,
        ),
    )
}

@Composable
private fun ZoomControlLayers(
    value: Float,
    stops: List<Float>,
    valueSuffix: String,
    expanded: Boolean,
    expander: ZoomControlExpander,
    onStopClick: (Float) -> Unit,
    expandLabel: String,
    zoomInLabel: String,
    zoomOutLabel: String,
    enabled: Boolean,
    showCurrentValue: Boolean,
    showContainer: Boolean,
    alpha: () -> Float,
    state: ZoomBarState,
    scale: ZoomBarScale,
    metrics: RulerMetrics,
    barColors: ZoomBarColors,
    stopsColors: PillSelectorColors,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val stepActions = rememberStepActions(
        state = state,
        zoomInLabel = zoomInLabel,
        zoomOutLabel = zoomOutLabel,
    )
    var hasFocus by remember { mutableStateOf(false) }
    // Read at the swap: the leaving content may drop focus before the entering one takes it.
    val movesFocus = remember(expanded) { hasFocus }

    Box(
        modifier = modifier.clip(shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (showContainer) {
            ZoomControlContainer(
                color = barColors.containerColor,
                alpha = alpha,
            )
        }
        AnimatedContent(
            targetState = expanded,
            modifier = Modifier.onFocusChanged { focusState -> hasFocus = focusState.hasFocus },
            transitionSpec = { revealResizing() },
            contentAlignment = Alignment.Center,
        ) { isExpanded ->
            val focusRequester = rememberFocusRequester(
                requestsFocus = movesFocus && isExpanded == expanded,
            )

            when {
                isExpanded -> ZoomControlBar(
                    value = value,
                    valueSuffix = valueSuffix,
                    stepActions = stepActions,
                    focusRequester = focusRequester,
                    state = state,
                    scale = scale,
                    metrics = metrics,
                    enabled = enabled,
                    alpha = alpha,
                    colors = barColors,
                    interactionSource = interactionSource,
                )

                else -> ZoomControlStops(
                    value = value,
                    stops = stops,
                    valueSuffix = valueSuffix,
                    expander = expander,
                    onStopClick = onStopClick,
                    expandLabel = expandLabel,
                    stepActions = stepActions,
                    focusRequester = focusRequester,
                    enabled = enabled,
                    showCurrentValue = showCurrentValue,
                    colors = stopsColors,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.ZoomControlContainer(
    color: Color,
    alpha: () -> Float,
) {
    Spacer(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { this.alpha = alpha() }
            .background(
                color = color,
                shape = CircleShape,
            ),
    )
}

@Composable
private fun ZoomControlStops(
    value: Float,
    stops: List<Float>,
    valueSuffix: String,
    expander: ZoomControlExpander,
    onStopClick: (Float) -> Unit,
    expandLabel: String,
    stepActions: List<CustomAccessibilityAction>,
    focusRequester: FocusRequester,
    enabled: Boolean,
    showCurrentValue: Boolean,
    colors: PillSelectorColors,
) {
    val customActions = remember(expander, expandLabel, stepActions) {
        listOf(
            CustomAccessibilityAction(label = expandLabel) {
                expander.expand()
                true
            },
        ) + stepActions
    }

    ZoomStops(
        value = value,
        stops = stops,
        valueSuffix = valueSuffix,
        onStopClick = { stop ->
            if (expander.isCollapsed()) {
                onStopClick(stop)
            }
        },
        enabled = enabled,
        showCurrentValue = showCurrentValue,
        customActions = customActions,
        colors = colors.copy(containerColor = Color.Transparent),
        selectedStopFocusRequester = focusRequester,
    )
}

@Composable
private fun ZoomControlBar(
    value: Float,
    valueSuffix: String,
    stepActions: List<CustomAccessibilityAction>,
    focusRequester: FocusRequester,
    state: ZoomBarState,
    scale: ZoomBarScale,
    metrics: RulerMetrics,
    enabled: Boolean,
    alpha: () -> Float,
    colors: ZoomBarColors,
    interactionSource: MutableInteractionSource,
) {
    val valueDescription = rememberZoomFormat().format(value = value) + valueSuffix

    ZoomBarLayers(
        state = state,
        scale = scale,
        metrics = metrics,
        colors = colors.copy(containerColor = Color.Transparent),
        interactionSource = interactionSource,
        modifier = Modifier
            .size(size = RULER_SIZE)
            .graphicsLayer { this.alpha = alpha() }
            .focusRequester(focusRequester)
            .rulerControls(
                state = state,
                rangeInfo = ProgressBarRangeInfo(
                    current = scale.position(value = value),
                    range = 0f..scale.lastTick.toFloat(),
                    steps = scale.lastTick - 1,
                ),
                enabled = enabled,
                layoutDirection = LocalLayoutDirection.current,
                interactionSource = interactionSource,
                onSetProgress = { position ->
                    state.moveTo(value = scale.value(position = position))
                },
            )
            .semantics {
                stateDescription = valueDescription
                customActions = stepActions
            },
    )
}

@Composable
private fun rememberStepActions(
    state: ZoomBarState,
    zoomInLabel: String,
    zoomOutLabel: String,
): List<CustomAccessibilityAction> {
    return remember(state, zoomInLabel, zoomOutLabel) {
        listOf(
            CustomAccessibilityAction(label = zoomInLabel) { state.step(ticks = 1) },
            CustomAccessibilityAction(label = zoomOutLabel) { state.step(ticks = -1) },
        )
    }
}

@Composable
private fun rememberFocusRequester(requestsFocus: Boolean): FocusRequester {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(requestsFocus) {
        if (requestsFocus) {
            focusRequester.requestFocus()
        }
    }

    return focusRequester
}

@PreviewLightDark
@Composable
private fun ZoomControlPreview() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            PreviewZoomControl(expanded = false)
            PreviewZoomControl(expanded = true)
            PreviewZoomControl(
                expanded = false,
                enabled = false,
            )
        }
    }
}

@Composable
private fun PreviewZoomControl(
    expanded: Boolean,
    enabled: Boolean = true,
) {
    var currentValue by remember { mutableFloatStateOf(1.4f) }
    var isExpanded by remember { mutableStateOf(expanded) }

    ZoomControl(
        value = currentValue,
        onValueChange = { newValue -> currentValue = newValue },
        valueRange = 0.5f..8f,
        stops = listOf(0.5f, 1f, 2f),
        valueSuffix = "×",
        expanded = isExpanded,
        onExpand = { isExpanded = true },
        onStopClick = { stop -> currentValue = stop },
        expandLabel = "Adjust zoom",
        zoomInLabel = "Zoom in",
        zoomOutLabel = "Zoom out",
        enabled = enabled,
    )
}
