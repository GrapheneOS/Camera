package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.grapheneos.camera.R
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import app.grapheneos.camera.ui.components.motion.crossfadeResizing
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction as Action
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction.RequiresIdleRecorder
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsUiState
import app.grapheneos.camera.ui.settingvalues.aspectRatioIcon
import app.grapheneos.camera.ui.settingvalues.aspectRatioLabel
import app.grapheneos.camera.ui.settingvalues.flashIcon
import app.grapheneos.camera.ui.settingvalues.flashLabel
import app.grapheneos.camera.ui.settingvalues.frameRateIcon
import app.grapheneos.camera.ui.settingvalues.frameRateLabel
import app.grapheneos.camera.ui.settingvalues.selfTimerIcon
import app.grapheneos.camera.ui.settingvalues.selfTimerLabel
import app.grapheneos.camera.ui.settingvalues.videoQualityIcon
import app.grapheneos.camera.ui.settingvalues.videoQualityTitleId

@Composable
internal fun QuickSettingsRows(
    uiState: QuickSettingsUiState,
    recordingAudio: RecordingAudio?,
    enabled: Boolean,
    rowHighlight: RowHighlightState,
    onAction: (Action) -> Unit,
    onRecordingMutedChange: (muted: Boolean) -> Unit,
) {
    FlashRow(
        uiState = uiState,
        enabled = enabled,
        rowHighlight = rowHighlight,
        onAction = onAction,
    )
    PhotoRows(
        uiState = uiState,
        enabled = enabled,
        rowHighlight = rowHighlight,
        onAction = onAction,
    )
    VideoRows(
        uiState = uiState,
        recordingAudio = recordingAudio,
        enabled = enabled,
        rowHighlight = rowHighlight,
        onAction = onAction,
        onRecordingMutedChange = onRecordingMutedChange,
    )
}

@Composable
private fun FlashRow(
    uiState: QuickSettingsUiState,
    enabled: Boolean,
    rowHighlight: RowHighlightState,
    onAction: (Action) -> Unit,
) {
    AnimatedSettingRow(
        setting = uiState.flash,
        enabled = enabled,
        layoutKey = { it.options },
    ) { flash, rowEnabled ->
        QuickSettingsRow(
            enabled = rowEnabled,
            label = stringResource(R.string.flash_mode),
            setting = flash,
            onSelect = { mode -> onAction(Action.FlashModeSelected(mode)) },
            onLimitClick = { limit -> onAction(Action.LimitClicked(limit)) },
            valueLabel = { mode -> flashLabel(mode) },
            icon = { mode -> flashIcon(mode) },
            highlight = { rowHighlight.alphaOf(QuickSetting.FLASH) },
        )
    }
}

@Composable
private fun PhotoRows(
    uiState: QuickSettingsUiState,
    enabled: Boolean,
    rowHighlight: RowHighlightState,
    onAction: (Action) -> Unit,
) {
    AnimatedSettingRow(
        setting = uiState.selfTimer,
        enabled = enabled,
        layoutKey = { it.options },
    ) { selfTimer, rowEnabled ->
        QuickSettingsRow(
            enabled = rowEnabled,
            label = stringResource(R.string.timer),
            setting = selfTimer,
            onSelect = { duration -> onAction(RequiresIdleRecorder.SelfTimerSelected(duration)) },
            onLimitClick = { limit -> onAction(Action.LimitClicked(limit)) },
            valueLabel = { duration -> selfTimerLabel(duration) },
            icon = { duration -> selfTimerIcon(duration) },
            highlight = { rowHighlight.alphaOf(QuickSetting.SELF_TIMER) },
        )
    }
    AnimatedSettingRow(
        setting = uiState.aspectRatio,
        enabled = enabled,
        layoutKey = { it.options },
    ) { aspectRatio, rowEnabled ->
        QuickSettingsRow(
            enabled = rowEnabled,
            label = stringResource(R.string.aspect_ratio),
            setting = aspectRatio,
            onSelect = { ratio -> onAction(RequiresIdleRecorder.AspectRatioSelected(ratio)) },
            onLimitClick = { limit -> onAction(Action.LimitClicked(limit)) },
            valueLabel = { ratio -> aspectRatioLabel(ratio) },
            icon = { ratio -> aspectRatioIcon(ratio) },
        )
    }
}

@Composable
private fun VideoRows(
    uiState: QuickSettingsUiState,
    recordingAudio: RecordingAudio?,
    enabled: Boolean,
    rowHighlight: RowHighlightState,
    onAction: (Action) -> Unit,
    onRecordingMutedChange: (muted: Boolean) -> Unit,
) {
    AnimatedSettingRow(
        setting = uiState.videoQuality,
        enabled = enabled,
        layoutKey = { it.options },
    ) { videoQuality, rowEnabled ->
        QuickSettingsRow(
            enabled = rowEnabled,
            label = stringResource(R.string.quick_settings_resolution),
            setting = videoQuality,
            onSelect = { quality -> onAction(RequiresIdleRecorder.VideoQualitySelected(quality)) },
            onLimitClick = { limit -> onAction(Action.LimitClicked(limit)) },
            valueLabel = { quality -> stringResource(videoQualityTitleId(quality)) },
            icon = { quality -> videoQualityIcon(quality) },
            highlight = { rowHighlight.alphaOf(QuickSetting.VIDEO_QUALITY) },
        )
    }
    AnimatedSettingRow(
        setting = uiState.videoFrameRate,
        enabled = enabled,
        layoutKey = { it.options },
    ) { videoFrameRate, rowEnabled ->
        QuickSettingsRow(
            enabled = rowEnabled,
            label = stringResource(R.string.quick_settings_frame_rate),
            setting = videoFrameRate,
            onSelect = { frameRate ->
                onAction(RequiresIdleRecorder.VideoFrameRateSelected(frameRate))
            },
            onLimitClick = { limit -> onAction(Action.LimitClicked(limit)) },
            valueLabel = { frameRate -> frameRateLabel(frameRate) },
            icon = { frameRate -> frameRateIcon(frameRate) },
        )
    }
    AudioRow(
        includeAudio = uiState.includeAudio,
        recordingAudio = recordingAudio,
        enabled = enabled,
        onAction = onAction,
        onRecordingMutedChange = onRecordingMutedChange,
    )
}

@Composable
private fun AudioRow(
    includeAudio: Boolean?,
    recordingAudio: RecordingAudio?,
    enabled: Boolean,
    onAction: (Action) -> Unit,
    onRecordingMutedChange: (muted: Boolean) -> Unit,
) {
    val setting = when (recordingAudio) {
        null -> includeAudio?.let { included ->
            AudioRowState(
                checked = included,
                isRecording = false,
            )
        }

        RecordingAudio.NONE -> null

        else -> AudioRowState(
            checked = recordingAudio == RecordingAudio.ON,
            isRecording = true,
        )
    }

    AnimatedSettingRow(
        setting = setting,
        enabled = enabled,
    ) { shownSetting, rowEnabled ->
        QuickSettingsRow(
            enabled = rowEnabled,
            label = stringResource(
                when {
                    shownSetting.isRecording -> R.string.recording_audio
                    else -> R.string.include_audio
                },
            ),
            checked = shownSetting.checked,
            onToggle = { checked ->
                when {
                    shownSetting.isRecording -> onRecordingMutedChange(!checked)
                    else -> onAction(RequiresIdleRecorder.AudioToggled(enabled = checked))
                }
            },
            offIcon = Icons.Outlined.MicOff,
            onIcon = Icons.Outlined.Mic,
        )
    }
}

@Composable
private fun <T> AnimatedSettingRow(
    setting: T?,
    enabled: Boolean,
    layoutKey: (T) -> Any = {},
    row: @Composable (setting: T, enabled: Boolean) -> Unit,
) {
    val currentLayoutKey by rememberUpdatedState(setting?.let(layoutKey))

    AnimatedContent(
        targetState = setting,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = { crossfadeResizing() },
        contentKey = { shownSetting -> shownSetting?.let(layoutKey) },
    ) { shownSetting ->
        Box(modifier = Modifier.fillMaxWidth()) {
            if (shownSetting != null) {
                val isCurrentLayout = layoutKey(shownSetting) == currentLayoutKey
                row(shownSetting, enabled && isCurrentLayout)
            }
        }
    }
}

@Immutable
private data class AudioRowState(
    val checked: Boolean,
    val isRecording: Boolean,
)
