package app.grapheneos.camera.domain.capture.model

data class PictureTakerState(
    val isTaking: Boolean = false,
    val isAwaitingThumbnail: Boolean = false,
)
