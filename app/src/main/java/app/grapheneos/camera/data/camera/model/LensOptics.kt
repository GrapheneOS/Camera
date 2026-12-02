package app.grapheneos.camera.data.camera.model

data class LensOptics(
    val focalLength: Float,
    val sensorDiagonal: Float,
) {

    fun zoomRatioFrom(reference: LensOptics): Float {
        return (focalLength / sensorDiagonal) / (reference.focalLength / reference.sensorDiagonal)
    }
}
