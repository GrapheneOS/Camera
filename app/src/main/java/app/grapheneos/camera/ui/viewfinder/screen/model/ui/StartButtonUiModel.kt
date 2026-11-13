package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable

@Immutable
sealed interface StartButtonUiModel {

    data object LensSwitch : StartButtonUiModel

    data object Retake : StartButtonUiModel

    data class PauseResume(
        val isPaused: Boolean,
    ) : StartButtonUiModel

    data class ScanAllCodes(
        val isOn: Boolean,
    ) : StartButtonUiModel
}
