package app.grapheneos.camera.data.camera.session

import app.grapheneos.camera.data.camera.mapper.ManualRequestMapper
import app.grapheneos.camera.data.camera.model.ManualCapabilities
import app.grapheneos.camera.data.camera.model.ManualSettings
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ManualControlTest {

    private val manualSupport = mockk<ManualSupport> {
        every { capabilities(any()) } returns CAPABILITIES
    }
    private val written = slot<ManualSettings>()
    private val requestMapper = mockk<ManualRequestMapper> {
        every { map(capture(written)) } returns mockk()
    }
    private val writer = mockk<CaptureOptionsWriter>(relaxed = true)
    private val meteringTracker = mockk<MeteringTracker>(relaxed = true) {
        every { iso } returns 200
        every { exposureTimeNanos } returns 20_000_000L
    }
    private val control = ManualControlImpl(
        manualSupport = manualSupport,
        manualRequestMapper = requestMapper,
        captureOptionsWriter = writer,
        meteringTracker = meteringTracker,
    )

    @Test
    fun setIso_whileAutomatic_startsFromTheMeteredExposureTime() {
        attach(CameraMode.MANUAL)

        control.setIso(800)

        assertEquals(
            ManualSettings(iso = 800, exposureTimeNanos = 20_000_000L),
            written.captured,
        )
    }

    @Test
    fun setExposureTime_outsideTheRange_isBroughtWithinIt() {
        attach(CameraMode.MANUAL)

        control.setExposureTime(Long.MAX_VALUE)

        assertEquals(1_000_000_000L, written.captured.exposureTimeNanos)
        assertEquals(200, written.captured.iso)
    }

    @Test
    fun attach_anotherMode_dropsTheManualValues() {
        attach(CameraMode.MANUAL)
        control.setIso(800)

        attach(CameraMode.CAMERA)

        assertEquals(ManualSettings(), written.captured)
        assertNull(control.camera.value)
    }

    @Test
    fun attach_theSameLensAgain_keepsTheManualValues() {
        attach(CameraMode.MANUAL)
        control.setIso(800)
        control.detach()

        attach(CameraMode.MANUAL)

        assertEquals(800, control.camera.value?.settings?.iso)
    }

    @Test
    fun attach_theOtherLens_dropsTheManualValues() {
        attach(CameraMode.MANUAL)
        control.setIso(800)

        attach(CameraMode.MANUAL, LensFacing.FRONT)

        assertEquals(ManualSettings(), control.camera.value?.settings)
    }

    @Test
    fun setIso_afterDetaching_writesNothing() {
        attach(CameraMode.MANUAL)
        control.detach()

        control.setIso(800)

        verify(exactly = 1) { writer.write(any(), any()) }
    }

    private fun attach(mode: CameraMode, lensFacing: LensFacing = LensFacing.BACK) {
        control.attach(
            camera = mockk(relaxed = true),
            mode = mode,
            lensFacing = lensFacing,
        )
    }

    private companion object {
        val CAPABILITIES = ManualCapabilities(
            isoRange = 50..3200,
            exposureTimeRange = 100_000L..1_000_000_000L,
        )
    }
}
