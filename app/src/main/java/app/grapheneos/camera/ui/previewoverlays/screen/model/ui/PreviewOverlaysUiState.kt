package app.grapheneos.camera.ui.previewoverlays.screen.model.ui

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.ui.components.compositiongrid.model.CompositionGridPattern
import kotlin.time.Duration

@Immutable
internal data class PreviewOverlaysUiState(
    val focus: FocusUiModel? = null,
    val control: PreviewControlUiModel? = null,
    val manual: ManualUiModel? = null,
    val isManualAvailable: Boolean = false,
    val isManualExpanded: Boolean = false,
    val gridPattern: CompositionGridPattern? = null,
    val isExposureAvailable: Boolean = false,
    val selfTimerRemaining: Duration? = null,
)
