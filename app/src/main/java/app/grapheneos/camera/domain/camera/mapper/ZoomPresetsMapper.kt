package app.grapheneos.camera.domain.camera.mapper

import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal interface ZoomPresetsMapper {

    fun map(
        zoom: CameraZoom,
        lensFacing: LensFacing,
    ): List<Float>
}

internal class ZoomPresetsMapperImpl @Inject constructor() : ZoomPresetsMapper {

    override fun map(
        zoom: CameraZoom,
        lensFacing: LensFacing,
    ): List<Float> {
        val range = zoom.minZoomRatio..zoom.maxZoomRatio
        val widest = zoom.minZoomRatio.takeIf { lensFacing == LensFacing.BACK }
        val lensPresets = zoom.lensZoomRatios
            .filter { ratio -> ratio > ONE_X }
            .map(::nominalRatio)
        // Of two presets too close together, the earlier one is kept.
        val candidates = listOfNotNull(ONE_X, widest) + lensPresets + TWO_X

        return candidates
            .filter { it in range }
            .fold(emptyList<Float>()) { presets, candidate ->
                val isCovered = presets.any { preset ->
                    areClose(
                        first = preset,
                        second = candidate,
                    )
                }

                when {
                    isCovered -> presets
                    else -> presets + candidate
                }
            }
            .sorted()
            .ifEmpty { listOf(zoom.minZoomRatio) }
    }

    private fun nominalRatio(lensZoomRatio: Float): Float {
        return (lensZoomRatio * TENTHS).roundToInt() / TENTHS
    }

    private fun areClose(
        first: Float,
        second: Float,
    ): Boolean {
        return max(first, second) / min(first, second) < MIN_PRESET_SPACING
    }

    private companion object {
        private const val ONE_X = 1f
        private const val TWO_X = 2f
        private const val TENTHS = 10f
        private const val MIN_PRESET_SPACING = 1.25f
    }
}
