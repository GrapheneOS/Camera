package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

@Immutable
sealed interface ThumbnailUiModel {

    data object Loading : ThumbnailUiModel

    data object Empty : ThumbnailUiModel

    data class Shown(
        val bitmap: Bitmap,
        val animateChange: Boolean,
    ) : ThumbnailUiModel
}
