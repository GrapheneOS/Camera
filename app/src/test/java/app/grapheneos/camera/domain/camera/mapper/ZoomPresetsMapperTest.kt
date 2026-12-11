package app.grapheneos.camera.domain.camera.mapper

import app.grapheneos.camera.data.camera.model.CameraZoom
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomPresetsMapperTest {

    private val mapper = ZoomPresetsMapperImpl()
    private val zoom = CameraZoom(
        zoomRatio = 1f,
        linearZoom = 0f,
        minZoomRatio = 0.5f,
        maxZoomRatio = 8f,
    )

    @Test
    fun wideAngleCamera_offersItsMinimumOneXAndTwoXButNotItsMaximum() {
        assertEquals(listOf(0.5f, 1f, 2f), mapper.map(zoom))
    }

    @Test
    fun wideAngleMinimum_isTheActualRatioRatherThanAHalf() {
        val wideAngle = zoom.copy(minZoomRatio = 0.5304938f)

        assertEquals(listOf(0.5304938f, 1f, 2f), mapper.map(wideAngle))
    }

    @Test
    fun minimumJustBelowOneX_isOfferedAlongsideIt() {
        val wideAngle = zoom.copy(minZoomRatio = 0.8958333f)

        assertEquals(listOf(0.8958333f, 1f, 2f), mapper.map(wideAngle))
    }

    @Test
    fun minimumThatRoundsToOneX_isNotOffered() {
        val nearlyOneX = zoom.copy(minZoomRatio = 0.97f)

        assertEquals(listOf(1f, 2f), mapper.map(nearlyOneX))
    }

    @Test
    fun oneXMinimum_offersOneXAndTwoX() {
        val oneX = zoom.copy(
            minZoomRatio = 1f,
            maxZoomRatio = 4f,
        )

        assertEquals(listOf(1f, 2f), mapper.map(oneX))
    }

    @Test
    fun lensZoomRatios_addNominalPresetsInsideTheRange() {
        val lenses = zoom.copy(lensZoomRatios = listOf(0.55f, 1.02f, 4.54f, 9.5f))

        assertEquals(listOf(0.5f, 1f, 2f, 5f), mapper.map(lenses))
    }

    @Test
    fun longLens_roundsUpToAWholeRatioFromItsHalf() {
        val lenses = zoom.copy(lensZoomRatios = listOf(4.5f))

        assertEquals(listOf(0.5f, 1f, 2f, 5f), mapper.map(lenses))
    }

    @Test
    fun longLens_keepsTenthsWhereAWholeRatioWouldLandBelowIt() {
        val lenses = zoom.copy(lensZoomRatios = listOf(5.42f))

        assertEquals(listOf(0.5f, 1f, 2f, 5.4f), mapper.map(lenses))
    }

    @Test
    fun lens_usesItsEstimateWhenItsNominalRatioIsOutOfRange() {
        val lenses = zoom.copy(
            maxZoomRatio = 4.8f,
            lensZoomRatios = listOf(4.54f),
        )

        assertEquals(listOf(0.5f, 1f, 2f, 4.54f), mapper.map(lenses))
    }

    @Test
    fun distinctTelephotoLenses_keepBothPresets() {
        val lenses = zoom.copy(
            maxZoomRatio = 30f,
            lensZoomRatios = listOf(3f, 9.8f),
        )

        assertEquals(listOf(0.5f, 1f, 2f, 3f, 10f), mapper.map(lenses))
    }

    @Test
    fun lensNearTwoX_replacesItButALensNearOneXDoesNot() {
        val lenses = zoom.copy(lensZoomRatios = listOf(1.1f, 2.2f))

        assertEquals(listOf(0.5f, 1f, 2.2f), mapper.map(lenses))
    }

    @Test
    fun lensJustBeyondTheMaximum_usesTheMaximum() {
        val lenses = zoom.copy(
            maxZoomRatio = 10f,
            lensZoomRatios = listOf(10.3475f),
        )

        assertEquals(listOf(0.5f, 1f, 2f, 10f), mapper.map(lenses))
    }

    @Test
    fun lensJustBeyondAFractionalMaximum_usesTheMaximum() {
        val lenses = zoom.copy(
            maxZoomRatio = 9.9f,
            lensZoomRatios = listOf(10.6f),
        )

        assertEquals(listOf(0.5f, 1f, 2f, 9.9f), mapper.map(lenses))
    }

    @Test
    fun lensFarBeyondTheMaximum_isLeftOut() {
        val lenses = zoom.copy(
            maxZoomRatio = 10f,
            lensZoomRatios = listOf(11.5f),
        )

        assertEquals(listOf(0.5f, 1f, 2f), mapper.map(lenses))
    }

    @Test
    fun lensBelowTheMinimum_isLeftOut() {
        val lenses = zoom.copy(
            minZoomRatio = 3f,
            lensZoomRatios = listOf(2.5f),
        )

        assertEquals(listOf(3f), mapper.map(lenses))
    }

    @Test
    fun presetsOutsideTheRange_areLeftOut() {
        val shortRange = zoom.copy(
            minZoomRatio = 1f,
            maxZoomRatio = 1.2f,
        )

        assertEquals(listOf(1f), mapper.map(shortRange))
    }

    @Test
    fun rangeWithoutPresets_keepsItsMinimum() {
        val unusualRange = zoom.copy(
            minZoomRatio = 3f,
            maxZoomRatio = 4f,
        )

        assertEquals(listOf(3f), mapper.map(unusualRange))
    }
}
