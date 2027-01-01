package app.grapheneos.camera.ui.previewoverlays.screen.mapper

import app.grapheneos.camera.data.camera.model.CameraExposure
import app.grapheneos.camera.data.camera.model.ManualCamera
import app.grapheneos.camera.data.camera.model.ManualCapabilities
import app.grapheneos.camera.data.camera.model.ManualSettings
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapperImpl
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualAdjustmentUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ManualUiStateMapperTest {

    private val mapper: ManualUiStateMapper = ManualUiStateMapperImpl(ManualStopsMapperImpl())

    @Test
    fun map_outsideManualMode_isNothing() {
        assertNull(mapper.map(ManualState()))
    }

    @Test
    fun map_withoutAManualSensor_offersNeitherIsoNorShutterSpeed() {
        val model = mapper.map(
            ManualState(
                camera = ManualCamera(ManualCapabilities(minimumFocusDistance = 10f)),
            ),
        )

        assertEquals(listOf(ManualParameter.Focus), model?.parameters?.map { it.parameter })
    }

    @Test
    fun map_withNothingPicked_opensNoAdjustment() {
        val model = mapper.map(
            ManualState(
                camera = ManualCamera(ManualCapabilities(minimumFocusDistance = 10f)),
            ),
        )

        assertNull(model?.selected)
        assertNull(model?.adjustment)
    }

    @Test
    fun map_aPickTheCameraDoesNotOffer_opensNoAdjustment() {
        val model = mapper.map(
            ManualState(
                camera = ManualCamera(ManualCapabilities(minimumFocusDistance = 10f)),
                selected = ManualParameter.Iso,
            ),
        )

        assertNull(model?.selected)
        assertNull(model?.adjustment)
    }

    @Test
    fun map_manualExposure_makesCompensationUnavailable() {
        val model = mapper.map(
            ManualState(
                camera = ManualCamera(
                    capabilities = ManualCapabilities(
                        isoRange = 50..3200,
                        exposureTimeRange = 100_000L..1_000_000_000L,
                    ),
                    settings = ManualSettings(iso = 100, exposureTimeNanos = 8_000_000L),
                ),
                exposure = EXPOSURE,
                selected = ManualParameter.ExposureCompensation,
            ),
        )

        assertEquals(ManualAdjustmentUiModel.CompensationUnavailable, model?.adjustment)
    }

    private companion object {
        val EXPOSURE = CameraExposure(
            compensationIndex = 0,
            compensationRange = -6..6,
            compensationStep = 0.5f,
            isCompensationSupported = true,
        )
    }
}
