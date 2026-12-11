package app.grapheneos.camera.domain.capture.model

data class CaptureImageRequest(
    val storageLocation: String,
    val includeLocation: Boolean,
    val saveAsPreviewed: Boolean,
    val removeExif: Boolean,
)
