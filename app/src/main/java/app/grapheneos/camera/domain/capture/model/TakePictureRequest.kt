package app.grapheneos.camera.domain.capture.model

data class TakePictureRequest(
    val includeLocation: Boolean,
    val saveAsPreviewed: Boolean,
    val removeExif: Boolean,
)
