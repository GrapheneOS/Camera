package app.grapheneos.camera.data.camera.model

internal data class LensOptics(
    val focalLength: Float,
    val sensorDiagonal: Float,
    val opticalCenter: OpticalCenter? = null,
) {

    fun zoomRatioFrom(reference: LensOptics): Float {
        return (focalLength / sensorDiagonal) / (reference.focalLength / reference.sensorDiagonal)
    }

    fun zoomRatiosFor(lenses: List<LensOptics>): List<Float> {
        // Some devices report one optical center for every lens, so a match there proves nothing.
        val opticalCenters = lenses.mapNotNull { lens -> lens.opticalCenter }.toSet()
        val areCentersDistinct = opticalCenters.size > 1

        return lenses
            .filterNot { lens -> areCentersDistinct && lenses.any(lens::isCropOf) }
            .map { lens -> lens.zoomRatioFrom(reference = this) }
    }

    // A sensor crop can have its own Camera2 ID while sharing the same optics.
    private fun isCropOf(other: LensOptics): Boolean {
        return opticalCenter != null &&
            opticalCenter == other.opticalCenter &&
            focalLength == other.focalLength &&
            sensorDiagonal < other.sensorDiagonal
    }

    data class OpticalCenter(
        val reference: Int,
        val x: Float,
        val y: Float,
        val z: Float,
    )
}
