package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable

@Immutable
sealed interface EndButtonUiModel {

    data object Snapshot : EndButtonUiModel

    data object PlayResult : EndButtonUiModel

    data class LensSwitch(
        val enabled: Boolean = true,
    ) : EndButtonUiModel
}
