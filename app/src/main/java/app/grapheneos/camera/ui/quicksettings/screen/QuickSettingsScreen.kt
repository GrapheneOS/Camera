package app.grapheneos.camera.ui.quicksettings.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import app.grapheneos.camera.ui.core.effect.CollectEvents
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.quicksettings.components.LocalQuickSettingsInset
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsHeader
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsRows
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheet
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.components.RowHighlightState
import app.grapheneos.camera.ui.quicksettings.components.quickSettingsInset
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction as Action
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction.RequiresIdleRecorder
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsInsets
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsUiState
import app.grapheneos.camera.ui.settingvalues.modeGroupSettingsTitle

private val SHEET_TOP_GAP = 16.dp

@Composable
internal fun QuickSettingsScreen(
    screenModel: QuickSettingsScreenModel,
    sheetState: QuickSettingsSheetState,
    visible: Boolean,
    insets: QuickSettingsInsets,
    highlight: QuickSetting?,
    recordingAudio: RecordingAudio?,
    onVisibleChange: (visible: Boolean) -> Unit,
    onNavigate: (QuickSettingsNavEvent) -> Unit,
    onRecordingMutedChange: (muted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()
    val effectHandler = rememberQuickSettingsEffectHandler()
    val rowHighlight = remember { RowHighlightState() }

    CollectEvents(
        events = screenModel.effects,
        onEvent = effectHandler::handle,
    )

    CollectEvents(
        events = screenModel.navigationEvents,
        onEvent = onNavigate,
    )

    LaunchedEffect(sheetState, visible) {
        sheetState.show(visible)
    }

    LaunchedEffect(highlight) {
        if (highlight == null) return@LaunchedEffect

        sheetState.awaitShown()
        rowHighlight.blink(highlight)
    }

    BackHandler(
        enabled = visible,
        onBack = { onVisibleChange(false) },
    )

    QuickSettingsContent(
        uiState = uiState,
        sheetState = sheetState,
        rowHighlight = rowHighlight,
        insets = insets,
        recordingAudio = recordingAudio,
        onSettle = onVisibleChange,
        onAction = screenModel::onAction,
        onRecordingMutedChange = onRecordingMutedChange,
        modifier = modifier,
    )

    QuickSettingsDialogs(
        dialog = uiState.dialog,
        onAction = screenModel::onAction,
    )
}

@Composable
internal fun QuickSettingsContent(
    uiState: QuickSettingsUiState,
    sheetState: QuickSettingsSheetState,
    rowHighlight: RowHighlightState,
    insets: QuickSettingsInsets,
    recordingAudio: RecordingAudio?,
    onSettle: (isShown: Boolean) -> Unit,
    onAction: (Action) -> Unit,
    onRecordingMutedChange: (muted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = insets.previewTop + SHEET_TOP_GAP)
            .clipToBounds(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        QuickSettingsSheet(
            state = sheetState,
            solidHeight = insets.previewBottom - insets.shutterRow,
            tailHeight = insets.shutterRow,
            onSettle = onSettle,
        ) { enabled ->
            QuickSettingsColumn(
                uiState = uiState,
                rowHighlight = rowHighlight,
                insets = insets,
                recordingAudio = recordingAudio,
                enabled = enabled,
                onAction = onAction,
                onRecordingMutedChange = onRecordingMutedChange,
            )
        }
    }
}

@Composable
private fun QuickSettingsColumn(
    uiState: QuickSettingsUiState,
    rowHighlight: RowHighlightState,
    insets: QuickSettingsInsets,
    recordingAudio: RecordingAudio?,
    enabled: Boolean,
    onAction: (Action) -> Unit,
    onRecordingMutedChange: (muted: Boolean) -> Unit,
) {
    val title = modeGroupSettingsTitle(group = uiState.modeGroup)
    val inset = quickSettingsInset(alignedControl = insets.alignedControl)

    CompositionLocalProvider(LocalQuickSettingsInset provides inset) {
        Column(modifier = Modifier.semantics { paneTitle = title }) {
            QuickSettingsHeader(
                modeGroup = uiState.modeGroup,
                settingsButtonVisible = uiState.settingsButtonVisible,
                enabled = enabled,
                onSettingsClick = {
                    onAction(RequiresIdleRecorder.CameraSettingsClicked)
                },
                onSettingsLongClick = {
                    onAction(RequiresIdleRecorder.CameraSettingsLongClicked)
                },
            )
            QuickSettingsRows(
                uiState = uiState,
                recordingAudio = recordingAudio,
                rowHighlight = rowHighlight,
                enabled = enabled,
                onAction = onAction,
                onRecordingMutedChange = onRecordingMutedChange,
            )
        }
    }
}
