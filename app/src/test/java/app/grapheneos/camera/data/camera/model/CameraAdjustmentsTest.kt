package app.grapheneos.camera.data.camera.model

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraAdjustmentsTest {

    private val adjustments = CameraAdjustments().withCamera(
        slot = ModeSlot(
            mode = CameraMode.CAMERA,
            lensFacing = LensFacing.BACK,
        ),
        adjustments = ADJUSTABLE,
    )

    @Test
    fun aModeWithoutExtension_offersWhatItsLensDoes() {
        assertEquals(ADJUSTABLE, adjustments.of(slot(CameraMode.VIDEO)))
    }

    @Test
    fun anExtensionModeNotBoundYet_offersWhatItsLensDoes() {
        assertEquals(ADJUSTABLE, adjustments.of(slot(CameraMode.NIGHT)))
    }

    @Test
    fun aBoundExtensionMode_offersWhatItReported() {
        val withNight = adjustments.withCamera(
            slot = slot(CameraMode.NIGHT),
            adjustments = LensAdjustments(),
        )

        assertEquals(LensAdjustments(), withNight.of(slot(CameraMode.NIGHT)))
        assertEquals(ADJUSTABLE, withNight.of(slot(CameraMode.CAMERA)))
    }

    @Test
    fun aCameraNotReadYet_offersNothing() {
        val front = ModeSlot(
            mode = CameraMode.CAMERA,
            lensFacing = LensFacing.FRONT,
        )

        assertEquals(LensAdjustments(), adjustments.of(front))
    }

    private fun slot(mode: CameraMode): ModeSlot {
        return ModeSlot(
            mode = mode,
            lensFacing = LensFacing.BACK,
        )
    }

    private companion object {
        private val ADJUSTABLE = LensAdjustments(isExposureAdjustable = true)
    }
}
