package app.grapheneos.camera.domain.camera.mapper

import javax.inject.Inject

/* The values a manual control steps through, all of them within what the camera supports. */
interface ManualStopsMapper {
    fun isoStops(range: IntRange): List<Int>
    fun exposureTimeStops(rangeNanos: LongRange): List<Long>
}

internal class ManualStopsMapperImpl @Inject constructor() : ManualStopsMapper {

    override fun isoStops(range: IntRange): List<Int> {
        val inner = ISO_STOPS.filter { it > range.first && it < range.last }

        return (listOf(range.first) + inner + range.last).distinct()
    }

    override fun exposureTimeStops(rangeNanos: LongRange): List<Long> {
        return EXPOSURE_DENOMINATORS.map { NANOS_PER_SECOND / it }
            .plus(EXPOSURE_TENTHS.map { it * NANOS_PER_SECOND / TENTHS })
            .filter { it in rangeNanos }
    }

    private companion object {
        private const val NANOS_PER_SECOND = 1_000_000_000L
        private const val TENTHS = 10L

        private val ISO_STOPS = listOf(
            50, 64, 80, 100, 125, 160, 200, 250, 320, 400, 500, 640, 800, 1000, 1250, 1600,
            2000, 2500, 3200, 4000, 5000, 6400, 8000, 10000, 12800, 16000, 20000, 25600,
        )

        private val EXPOSURE_DENOMINATORS = listOf(
            16000L, 12000L, 8000L, 6000L, 4000L, 3000L, 2000L, 1500L, 1000L, 750L, 500L, 350L,
            250L, 180L, 125L, 90L, 60L, 45L, 30L, 20L, 15L, 10L, 8L, 6L, 4L,
        )

        private val EXPOSURE_TENTHS = listOf(3L, 5L, 10L, 20L, 40L, 80L, 150L, 300L)
    }
}
