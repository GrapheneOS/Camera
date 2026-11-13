package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

@Immutable
sealed interface EndButtonUiModel {

    data object Snapshot : EndButtonUiModel

    data object PlayResult : EndButtonUiModel

    data class Gallery(
        val thumbnail: Bitmap? = null,
        val isSaving: Boolean = false,
    ) : EndButtonUiModel
}
