package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

@Immutable
sealed interface StartButtonUiModel {

    data object Retake : StartButtonUiModel

    data class Gallery(
        val thumbnail: Bitmap? = null,
        val animateChange: Boolean = false,
        val isEmpty: Boolean = false,
        val isAwaitingThumbnail: Boolean = false,
        val enabled: Boolean = true,
    ) : StartButtonUiModel

    data class PauseResume(
        val isPaused: Boolean,
    ) : StartButtonUiModel

    data class ScanAllCodes(
        val isEnabled: Boolean,
    ) : StartButtonUiModel
}
