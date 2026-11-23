package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable

@Immutable
sealed interface SubSettingUiModel {

    data class Audio(
        val isMuted: Boolean,
    ) : SubSettingUiModel
}
