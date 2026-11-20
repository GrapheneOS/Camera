package app.grapheneos.camera.ui.viewfinder.screen.model.state

import android.graphics.Bitmap
import app.grapheneos.camera.data.media.model.CapturedItem

sealed interface ViewfinderThumbnail {

    data object Loading : ViewfinderThumbnail

    data object Empty : ViewfinderThumbnail

    sealed interface Shown : ViewfinderThumbnail {
        val bitmap: Bitmap
        val item: CapturedItem?
    }

    data class Stored(
        override val bitmap: Bitmap,
        override val item: CapturedItem,
    ) : Shown

    data class Captured(
        override val bitmap: Bitmap,
        override val item: CapturedItem?,
    ) : Shown
}
