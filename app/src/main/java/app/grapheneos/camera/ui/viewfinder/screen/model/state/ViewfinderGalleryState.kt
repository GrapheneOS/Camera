package app.grapheneos.camera.ui.viewfinder.screen.model.state

import android.graphics.Bitmap
import app.grapheneos.camera.data.media.model.CapturedItem

data class ViewfinderGalleryState(
    val thumbnail: Bitmap? = null,
    val thumbnailItem: CapturedItem? = null,
    val secureCapturedItems: List<CapturedItem> = emptyList(),
)
