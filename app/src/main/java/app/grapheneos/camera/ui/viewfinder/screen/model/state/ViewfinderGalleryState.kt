package app.grapheneos.camera.ui.viewfinder.screen.model.state

import android.graphics.Bitmap
import app.grapheneos.camera.data.media.model.CapturedItem

data class ViewfinderGalleryState(
    val thumbnail: Bitmap? = null,
    val thumbnailItem: CapturedItem? = null,
    val isThumbnailLoaded: Boolean = false,
    val animateThumbnailChange: Boolean = false,
    val secureCapturedItems: List<CapturedItem> = emptyList(),
)
