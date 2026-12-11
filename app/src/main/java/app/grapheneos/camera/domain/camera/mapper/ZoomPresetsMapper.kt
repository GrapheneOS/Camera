package app.grapheneos.camera.domain.camera.mapper

import app.grapheneos.camera.data.camera.model.CameraZoom
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal interface ZoomPresetsMapper {

    fun map(zoom: CameraZoom): List<Float>
}

internal class ZoomPresetsMapperImpl @Inject constructor() : ZoomPresetsMapper {

    override fun map(zoom: CameraZoom): List<Float> {
        val range = zoom.minZoomRatio..zoom.maxZoomRatio
        val widest = zoom.minZoomRatio.takeIf { it < WIDE_ANGLE_PRESET_LIMIT }
        val lensPresets = zoom.lensZoomRatios
            .filter { ratio -> ratio > ONE_X }
            .mapNotNull { ratio -> lensPreset(ratio = ratio, range = range) }
            .sorted()
        // In order of priority: 1× stays, a lower lens wins, and a lens replaces 2× close to it.
        val presets = withoutCloseRatios(
            ratios = (listOf(ONE_X) + lensPresets + TWO_X).filter { it in range },
        )

        return (listOfNotNull(widest) + presets)
            .sorted()
            .ifEmpty { listOf(zoom.minZoomRatio) }
    }

    private fun lensPreset(
        ratio: Float,
        range: ClosedFloatingPointRange<Float>,
    ): Float? {
        val maximum = range.endInclusive

        return when (ratio) {
            in range -> nominalRatio(ratio).takeIf { it in range } ?: ratio
            // A field-of-view estimate can be slightly higher than the logical camera's zoom limit.
            in maximum..maximum * MAX_LENS_ESTIMATE_EXCESS -> maximum
            else -> null
        }
    }

    // A whole-number preset is used only where it does not land below the lens's estimated ratio.
    private fun nominalRatio(ratio: Float): Float {
        val wholeRatio = ratio.roundToInt().toFloat()

        return when (ratio) {
            in WHOLE_PRESET_MIN_RATIO..wholeRatio -> wholeRatio
            else -> (ratio * TENTHS).roundToInt() / TENTHS
        }
    }

    private fun withoutCloseRatios(ratios: List<Float>): List<Float> {
        return buildList {
            for (ratio in ratios) {
                val isCloseToKept = any { kept -> areClose(first = kept, second = ratio) }

                if (!isCloseToKept) {
                    add(ratio)
                }
            }
        }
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
        private const val WIDE_ANGLE_PRESET_LIMIT = 0.95f
        private const val WHOLE_PRESET_MIN_RATIO = 4f
        private const val MAX_LENS_ESTIMATE_EXCESS = 1.1f
    }
}
