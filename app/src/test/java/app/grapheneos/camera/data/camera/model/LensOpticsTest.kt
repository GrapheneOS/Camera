package app.grapheneos.camera.data.camera.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LensOpticsTest {

    @Test
    fun zoomRatio_growsWithFocalLengthAndShrinksWithSensorSize() {
        val reference = LensOptics(
            focalLength = 4f,
            sensorDiagonal = 8f,
        )
        val telephoto = LensOptics(
            focalLength = 10f,
            sensorDiagonal = 4f,
        )

        assertEquals(5f, telephoto.zoomRatioFrom(reference))
        assertEquals(0.2f, reference.zoomRatioFrom(telephoto))
        assertEquals(1f, reference.zoomRatioFrom(reference))
    }
}
