package app.grapheneos.camera.domain.camera.mapper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualStopsMapperTest {

    private val mapper: ManualStopsMapper = ManualStopsMapperImpl()

    @Test
    fun isoStops_endAtTheLimitsOfTheSensorAndStayWithinThem() {
        val stops = mapper.isoStops(29..7213)

        assertEquals(29, stops.first())
        assertEquals(7213, stops.last())
        assertEquals(stops.sorted(), stops)
        assertTrue(stops.all { it in 29..7213 })
    }

    @Test
    fun isoStops_aRangeNarrowerThanOneStop_isItsTwoEnds() {
        assertEquals(listOf(110, 120), mapper.isoStops(110..120))
    }

    @Test
    fun exposureTimeStops_leaveOutWhatTheSensorCannotDo() {
        val stops = mapper.exposureTimeStops(1_000_000L..1_000_000_000L)

        assertEquals(1_000_000L, stops.first())
        assertEquals(1_000_000_000L, stops.last())
        assertEquals(stops.sorted(), stops)
    }

    @Test
    fun exposureTimeStops_aRangeBetweenTwoStops_isEmpty() {
        assertEquals(emptyList<Long>(), mapper.exposureTimeStops(1_100_000L..1_200_000L))
    }
}
