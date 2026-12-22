package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.choicebutton.ChoiceButton
import app.grapheneos.camera.ui.quicksettings.screen.model.OptionLimit
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickChoiceUiModel

@Composable
internal fun <T> QuickSettingsRow(
    label: String,
    setting: QuickChoiceUiModel<T>,
    onSelect: (T) -> Unit,
    onLimitClick: (OptionLimit) -> Unit,
    valueLabel: @Composable (T) -> String,
    icon: @Composable (T) -> ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlight: () -> Float = { 0f },
) {
    val selectedIndex = setting.options.indexOf(setting.selected)

    QuickSettingsRowLayout(
        label = label,
        value = valueLabel(setting.selected),
        selectedIndexFromEnd = setting.options.lastIndex - selectedIndex,
        modifier = modifier,
        highlight = highlight,
        onUnavailableClick = setting.limit?.let { limit -> { onLimitClick(limit) } },
        enabled = enabled,
    ) {
        setting.options.forEach { option ->
            QuickSettingsOption(
                rowLabel = label,
                value = valueLabel(option),
                icon = icon(option),
                selected = option == setting.selected,
                onClick = { onSelect(option) },
                enabled = enabled && option !in setting.unavailable,
            )
        }
    }
}

@Composable
internal fun QuickSettingsRow(
    label: String,
    checked: Boolean,
    onToggle: (enabled: Boolean) -> Unit,
    offIcon: ImageVector,
    onIcon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlight: () -> Float = { 0f },
) {
    val off = stringResource(R.string.quick_settings_off)
    val on = stringResource(R.string.quick_settings_on)

    QuickSettingsRowLayout(
        label = label,
        value = when {
            checked -> on
            else -> off
        },
        selectedIndexFromEnd = when {
            checked -> 0
            else -> 1
        },
        modifier = modifier,
        highlight = highlight,
    ) {
        QuickSettingsOption(
            rowLabel = label,
            value = off,
            icon = offIcon,
            selected = !checked,
            onClick = { onToggle(false) },
            enabled = enabled,
        )
        QuickSettingsOption(
            rowLabel = label,
            value = on,
            icon = onIcon,
            selected = checked,
            onClick = { onToggle(true) },
            enabled = enabled,
        )
    }
}

@Composable
private fun QuickSettingsOption(
    rowLabel: String,
    value: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val description = stringResource(R.string.quick_settings_option_description, rowLabel, value)

    ChoiceButton(
        selected = selected,
        onClick = {
            if (!selected) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            onClick()
        },
        modifier = Modifier.semantics { contentDescription = description },
        enabled = enabled,
        minSize = QUICK_SETTINGS_OPTION_SIZE,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
        )
    }
}
