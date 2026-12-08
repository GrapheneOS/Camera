package app.grapheneos.camera.ui.previewoverlays.components

import android.icu.text.NumberFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.WhiteBalance
import app.grapheneos.camera.ui.components.adjustmentbar.AdjustmentBar
import app.grapheneos.camera.ui.components.overlayiconbutton.OVERLAY_ICON_BUTTON_SIZE
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.components.pillselector.PillSelector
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

private val ROW_SPACING = 8.dp
private val EDGE_PADDING = 8.dp
private val ITEM_PADDING_HORIZONTAL = 10.dp
private val ITEM_PADDING_VERTICAL = 6.dp
private const val NANOS_PER_SECOND = 1_000_000_000.0
private const val LONGEST_FRACTION_SECONDS = 0.25

@Composable
internal fun ManualControls(
    manual: ManualUiModel,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = ROW_SPACING),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = OVERLAY_ICON_BUTTON_SIZE),
            contentAlignment = Alignment.Center,
        ) {
            when (val adjustment = manual.adjustment) {
                is ManualAdjustmentUiModel.Slider -> ManualSlider(
                    slider = adjustment,
                    selected = manual.selected,
                    onAction = onAction,
                )
                is ManualAdjustmentUiModel.WhiteBalances -> WhiteBalanceSelector(
                    whiteBalances = adjustment,
                    onAction = onAction,
                )
                is ManualAdjustmentUiModel.CompensationUnavailable -> ManualHint(
                    text = stringResource(R.string.manual_compensation_unavailable),
                )
            }
        }
        ParameterSelector(
            manual = manual,
            onAction = onAction,
        )
    }
}

@Composable
private fun ManualSlider(
    slider: ManualAdjustmentUiModel.Slider,
    selected: ManualParameterUiModel,
    onAction: (Action) -> Unit,
) {
    val description = stringResource(parameterDescription(selected.parameter))
    val valueDescription = valueLabel(selected.value)
    val resetDescription = stringResource(R.string.manual_reset_to_auto)

    Box(modifier = Modifier.fillMaxWidth()) {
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
                .align(Alignment.Center)
                .padding(horizontal = OVERLAY_ICON_BUTTON_SIZE + EDGE_PADDING * 2)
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
                    .padding(end = EDGE_PADDING)
                    .semantics { contentDescription = resetDescription },
            )
        }
    }
}

@Composable
private fun WhiteBalanceSelector(
    whiteBalances: ManualAdjustmentUiModel.WhiteBalances,
    onAction: (Action) -> Unit,
) {
    PillSelector(
        items = whiteBalances.choices,
        selected = whiteBalances.selected,
        key = { it },
        onItemSelected = { onAction(Action.WhiteBalanceSelected(it)) },
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = EDGE_PADDING),
    ) { whiteBalance ->
        BasicText(
            text = stringResource(whiteBalanceLabel(whiteBalance)),
            modifier = Modifier.padding(
                horizontal = ITEM_PADDING_HORIZONTAL,
                vertical = ITEM_PADDING_VERTICAL,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
        )
    }
}

@Composable
private fun ParameterSelector(
    manual: ManualUiModel,
    onAction: (Action) -> Unit,
) {
    PillSelector(
        items = manual.parameters,
        selected = manual.selected,
        key = { it.parameter },
        onItemSelected = { onAction(Action.ParameterSelected(it.parameter)) },
    ) { item ->
        Column(
            modifier = Modifier.padding(
                horizontal = ITEM_PADDING_HORIZONTAL,
                vertical = ITEM_PADDING_VERTICAL,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                text = stringResource(parameterLabel(item)),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
            BasicText(
                text = valueLabel(item.value),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ManualHint(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .background(
                color = MaterialTheme.cameraColors.overlayScrim,
                shape = CircleShape,
            )
            .padding(
                horizontal = ITEM_PADDING_HORIZONTAL,
                vertical = ITEM_PADDING_VERTICAL,
            ),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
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
            onAction = {},
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
