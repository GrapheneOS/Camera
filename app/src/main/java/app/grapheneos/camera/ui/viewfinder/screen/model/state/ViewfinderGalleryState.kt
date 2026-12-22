package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.data.media.model.CapturedItem

data class ViewfinderGalleryState(
    val thumbnail: ViewfinderThumbnail = ViewfinderThumbnail.Loading,
    val secureCapturedItems: List<CapturedItem> = emptyList(),
)
