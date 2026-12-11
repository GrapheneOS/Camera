package app.grapheneos.camera.data.camera.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LensOpticsTest {

    private val main = LensOptics(
        focalLength = 6.9f,
        sensorDiagonal = 12.2f,
        opticalCenter = MAIN_CENTER,
    )
    private val telephoto = LensOptics(
        focalLength = 18f,
        sensorDiagonal = 7f,
        opticalCenter = TELEPHOTO_CENTER,
    )

    @Test
    fun zoomRatio_growsWithFocalLengthAndShrinksWithSensorSize() {
        val shortLens = LensOptics(
            focalLength = 4f,
            sensorDiagonal = 8f,
        )
        val longLens = LensOptics(
            focalLength = 10f,
            sensorDiagonal = 4f,
        )

        assertEquals(5f, longLens.zoomRatioFrom(shortLens))
        assertEquals(0.2f, shortLens.zoomRatioFrom(longLens))
        assertEquals(1f, shortLens.zoomRatioFrom(shortLens))
    }

    @Test
    fun zoomRatios_leaveOutACropOfALens() {
        val telephotoCrop = telephoto.copy(sensorDiagonal = telephoto.sensorDiagonal / 2f)

        assertEquals(
            listOf(1f, telephoto.zoomRatioFrom(main)),
            main.zoomRatiosFor(listOf(main, telephotoCrop, telephoto)),
        )
    }

    @Test
    fun zoomRatios_keepEveryLensWhenAllReportOneOpticalCenter() {
        val mainCrop = main.copy(sensorDiagonal = main.sensorDiagonal / 2f)
        val lenses = listOf(main, mainCrop)

        assertEquals(
            lenses.map { lens -> lens.zoomRatioFrom(main) },
            main.zoomRatiosFor(lenses),
        )
    }

    @Test
    fun zoomRatios_keepLensesWithDifferentOrUnknownOpticalCenters() {
        val otherTelephoto = telephoto.copy(
            sensorDiagonal = telephoto.sensorDiagonal / 2f,
            opticalCenter = TELEPHOTO_CENTER.copy(x = 0.02f),
        )
        val uncalibratedTelephoto = otherTelephoto.copy(opticalCenter = null)
        val lenses = listOf(main, telephoto, otherTelephoto, uncalibratedTelephoto)

        assertEquals(
            lenses.map { lens -> lens.zoomRatioFrom(main) },
            main.zoomRatiosFor(lenses),
        )
    }

    private companion object {
        private val MAIN_CENTER = LensOptics.OpticalCenter(
            reference = 0,
            x = 0f,
            y = 0f,
            z = 0f,
        )
        private val TELEPHOTO_CENTER = MAIN_CENTER.copy(x = -0.03f)
    }
}
