package app.grapheneos.camera.ui.previewoverlays.components

import android.icu.text.NumberFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.WhiteBalance
import app.grapheneos.camera.ui.components.adjustmentbar.AdjustmentBar
import app.grapheneos.camera.ui.components.motion.revealResizing
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.components.pillselector.PillSelectorColors
import app.grapheneos.camera.ui.components.ruler.RULER_SIZE
import app.grapheneos.camera.ui.core.preview.CameraPreviewViewfinder
import app.grapheneos.camera.ui.core.theme.cameraColors
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ManualAction as Action
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualAdjustmentUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualParameterUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualValueUiModel
import kotlin.math.roundToInt
import kotlinx.collections.immutable.persistentListOf

private val SECTION_SPACING = 8.dp
private val PILL_SPACING = 4.dp
private val PILL_SIZE = 60.dp
private val CHOICE_HEIGHT = 48.dp
private val ITEM_PADDING_HORIZONTAL = 10.dp
private val ITEM_PADDING_VERTICAL = 6.dp
private val HINT_MAX_WIDTH = 280.dp
private const val NANOS_PER_SECOND = 1_000_000_000.0
private const val LONGEST_FRACTION_SECONDS = 0.25

/**
 * [control] is what normally sits above the shutter. An open adjustment takes its place, and the
 * parameter buttons go below it.
 */
@Composable
internal fun ManualControls(
    manual: ManualUiModel?,
    expanded: Boolean,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
    control: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = SECTION_SPACING),
    ) {
        AnimatedContent(
            targetState = manual?.takeIf { expanded && it.adjustment != null },
            transitionSpec = { revealResizing() },
            contentAlignment = Alignment.BottomCenter,
            contentKey = { open -> open?.selected?.parameter },
        ) { open ->
            when (open) {
                null -> control()
                else -> ManualAdjustment(
                    manual = open,
                    onAction = onAction,
                    modifier = Modifier.graphicsLayer { this.alpha = alpha() },
                )
            }
        }
        AnimatedVisibility(
            visible = expanded && manual != null,
            modifier = Modifier.graphicsLayer { this.alpha = alpha() },
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            manual?.let { visibleManual ->
                ParameterSelector(
                    manual = visibleManual,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun ManualAdjustment(
    manual: ManualUiModel,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RULER_SIZE.height),
        contentAlignment = Alignment.Center,
    ) {
        when (val adjustment = manual.adjustment) {
            is ManualAdjustmentUiModel.Slider -> manual.selected?.let { selected ->
                ManualSlider(
                    slider = adjustment,
                    selected = selected,
                    onAction = onAction,
                )
            }
            is ManualAdjustmentUiModel.WhiteBalances -> WhiteBalanceSelector(
                whiteBalances = adjustment,
                onAction = onAction,
            )
            is ManualAdjustmentUiModel.CompensationUnavailable -> ManualHint(
                text = stringResource(R.string.manual_compensation_unavailable),
            )
            null -> Unit
        }
    }
}

@Composable
private fun BoxScope.ManualSlider(
    slider: ManualAdjustmentUiModel.Slider,
    selected: ManualParameterUiModel,
    onAction: (Action) -> Unit,
) {
    val description = stringResource(parameterDescription(selected.parameter))
    val valueDescription = valueLabel(selected.value)
    val resetDescription = stringResource(R.string.manual_reset_to_auto)

    AdjustmentBar(
        value = slider.index.toFloat(),
        onValueChange = { value -> onAction(Action.StopSelected(value.roundToInt())) },
        valueRange = 0f..(slider.count - 1).toFloat(),
        steps = slider.count - 2,
        onPressChanged = { pressed ->
            if (pressed) {
                onAction(Action.SliderPressed)
            }
        },
        modifier = Modifier
            .padding(horizontal = OVERLAY_ICON_BUTTON_SIZE + SECTION_SPACING * 2)
            .semantics {
                contentDescription = description
                stateDescription = valueDescription
            },
    )
    if (slider.isResetVisible) {
        OverlayIconButton(
            onClick = { onAction(Action.AutoClicked) },
            icon = Icons.Outlined.RestartAlt,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = SECTION_SPACING)
                .semantics { contentDescription = resetDescription },
        )
    }
}

@Composable
private fun WhiteBalanceSelector(
    whiteBalances: ManualAdjustmentUiModel.WhiteBalances,
    onAction: (Action) -> Unit,
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SECTION_SPACING)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(space = PILL_SPACING),
    ) {
        whiteBalances.choices.forEach { whiteBalance ->
            ManualPill(
                selected = whiteBalance == whiteBalances.selected,
                onClick = { onAction(Action.WhiteBalanceSelected(whiteBalance)) },
                modifier = Modifier.defaultMinSize(
                    minWidth = PILL_SIZE,
                    minHeight = CHOICE_HEIGHT,
                ),
            ) { contentColor ->
                BasicText(
                    text = stringResource(whiteBalanceLabel(whiteBalance)),
                    modifier = Modifier.padding(horizontal = ITEM_PADDING_HORIZONTAL),
                    style = MaterialTheme.typography.labelLarge,
                    color = { contentColor },
                )
            }
        }
    }
}

@Composable
private fun ParameterSelector(
    manual: ManualUiModel,
    onAction: (Action) -> Unit,
) {
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(space = PILL_SPACING),
    ) {
        manual.parameters.forEach { item ->
            ManualPill(
                selected = item.parameter == manual.selected?.parameter,
                onClick = { onAction(Action.ParameterSelected(item.parameter)) },
                modifier = Modifier.size(size = PILL_SIZE),
            ) { contentColor ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        text = stringResource(parameterLabel(item)),
                        style = MaterialTheme.typography.labelLarge,
                        color = { contentColor },
                    )
                    val fullValue = valueLabel(item.value)
                    BasicText(
                        text = shortValueLabel(item.value),
                        modifier = Modifier.semantics { contentDescription = fullValue },
                        style = MaterialTheme.typography.labelSmall,
                        color = { contentColor },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualPill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (contentColor: Color) -> Unit,
) {
    val colors = PillSelectorColors.fromTheme()
    val containerColor = when {
        selected -> colors.selectedContainerColor
        else -> colors.containerColor
    }
    val contentColor = when {
        selected -> colors.selectedContentColor
        else -> colors.contentColor
    }

    Box(
        modifier = modifier
            .clip(shape = CircleShape)
            .background(color = containerColor)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(contentColor)
    }
}

@Composable
private fun ManualHint(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .widthIn(max = HINT_MAX_WIDTH)
            .background(
                color = MaterialTheme.cameraColors.overlayScrim,
                shape = CircleShape,
            )
            .padding(
                horizontal = ITEM_PADDING_HORIZONTAL,
                vertical = ITEM_PADDING_VERTICAL,
            ),
        style = MaterialTheme.typography.labelMedium,
        color = PillSelectorColors.fromTheme().contentColor,
    )
}

private fun parameterLabel(item: ManualParameterUiModel): Int {
    return when (item.parameter) {
        ManualParameter.Iso -> R.string.manual_iso
        ManualParameter.ShutterSpeed -> R.string.manual_shutter_speed
        ManualParameter.ExposureCompensation -> R.string.manual_exposure_compensation
        ManualParameter.WhiteBalance -> R.string.manual_white_balance
        ManualParameter.Focus -> when (item.value) {
            ManualValueUiModel.Auto -> R.string.manual_auto_focus
            else -> R.string.manual_manual_focus
        }
    }
}

private fun parameterDescription(parameter: ManualParameter): Int {
    return when (parameter) {
        ManualParameter.Iso -> R.string.manual_iso
        ManualParameter.ShutterSpeed -> R.string.manual_shutter_speed_description
        ManualParameter.ExposureCompensation -> R.string.exposure_compensation
        ManualParameter.WhiteBalance -> R.string.manual_white_balance_description
        ManualParameter.Focus -> R.string.manual_focus_description
    }
}

private fun whiteBalanceLabel(whiteBalance: WhiteBalance): Int {
    return when (whiteBalance) {
        WhiteBalance.AUTO -> R.string.manual_auto
        WhiteBalance.INCANDESCENT -> R.string.white_balance_incandescent
        WhiteBalance.FLUORESCENT -> R.string.white_balance_fluorescent
        WhiteBalance.WARM_FLUORESCENT -> R.string.white_balance_warm_fluorescent
        WhiteBalance.DAYLIGHT -> R.string.white_balance_daylight
        WhiteBalance.CLOUDY -> R.string.white_balance_cloudy
        WhiteBalance.TWILIGHT -> R.string.white_balance_twilight
        WhiteBalance.SHADE -> R.string.white_balance_shade
    }
}

@Composable
private fun shortValueLabel(value: ManualValueUiModel): String {
    return when (value) {
        is ManualValueUiModel.Preset -> {
            stringResource(whiteBalanceShortLabel(value.whiteBalance))
        }
        else -> valueLabel(value)
    }
}

private fun whiteBalanceShortLabel(whiteBalance: WhiteBalance): Int {
    return when (whiteBalance) {
        WhiteBalance.AUTO -> R.string.white_balance_auto_short
        WhiteBalance.INCANDESCENT -> R.string.white_balance_incandescent_short
        WhiteBalance.FLUORESCENT -> R.string.white_balance_fluorescent_short
        WhiteBalance.WARM_FLUORESCENT -> R.string.white_balance_warm_fluorescent_short
        WhiteBalance.DAYLIGHT -> R.string.white_balance_daylight_short
        WhiteBalance.CLOUDY -> R.string.white_balance_cloudy_short
        WhiteBalance.TWILIGHT -> R.string.white_balance_twilight_short
        WhiteBalance.SHADE -> R.string.white_balance_shade_short
    }
}

@Composable
private fun valueLabel(value: ManualValueUiModel): String {
    val locale = LocalLocale.current.platformLocale
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 1
            isGroupingUsed = false
        }
    }

    return when (value) {
        is ManualValueUiModel.Auto -> stringResource(R.string.manual_auto)
        is ManualValueUiModel.Iso -> format.format(value.iso)
        is ManualValueUiModel.ShutterSpeed -> shutterSpeedLabel(value.exposureTimeNanos, format)
        is ManualValueUiModel.ExposureCompensation -> format.format(value.value.toDouble())
        is ManualValueUiModel.Preset -> {
            stringResource(whiteBalanceLabel(value.whiteBalance))
        }
        is ManualValueUiModel.Focus -> when (value.percent) {
            0 -> stringResource(R.string.manual_focus_infinity)
            else -> stringResource(R.string.manual_focus_percent, value.percent)
        }
    }
}

@Composable
private fun shutterSpeedLabel(exposureTimeNanos: Long, format: NumberFormat): String {
    val seconds = exposureTimeNanos / NANOS_PER_SECOND

    return when {
        seconds <= LONGEST_FRACTION_SECONDS -> stringResource(
            R.string.manual_shutter_fraction,
            (1 / seconds).roundToInt(),
        )
        else -> stringResource(R.string.manual_shutter_seconds, format.format(seconds))
    }
}

@PreviewLightDark
@Composable
private fun ManualControlsPreview() {
    val shutterSpeed = ManualParameterUiModel(
        parameter = ManualParameter.ShutterSpeed,
        value = ManualValueUiModel.ShutterSpeed(exposureTimeNanos = 8_000_000L),
    )

    CameraPreviewViewfinder {
        ManualControls(
            manual = ManualUiModel(
                parameters = persistentListOf(
                    ManualParameterUiModel(
                        parameter = ManualParameter.Iso,
                        value = ManualValueUiModel.Iso(iso = 400),
                    ),
                    shutterSpeed,
                    ManualParameterUiModel(
                        parameter = ManualParameter.Focus,
                        value = ManualValueUiModel.Auto,
                    ),
                ),
                selected = shutterSpeed,
                adjustment = ManualAdjustmentUiModel.Slider(
                    index = 12,
                    count = 30,
                    isResetVisible = true,
                ),
            ),
            expanded = true,
            onAction = {},
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
