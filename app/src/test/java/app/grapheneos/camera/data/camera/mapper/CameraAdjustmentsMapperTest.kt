package app.grapheneos.camera.data.camera.mapper

import app.grapheneos.camera.data.camera.model.CameraAdjustments
import app.grapheneos.camera.data.camera.model.LensAdjustments
import app.grapheneos.camera.data.camera.store.CameraAdjustmentPrefs
import app.grapheneos.camera.data.camera.store.StoredCameraAdjustments
import app.grapheneos.camera.data.camera.store.StoredLensAdjustments
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraAdjustmentsMapperTest {

    private val mapper = CameraAdjustmentsMapperImpl()

    @Test
    fun lensesAndExtensionModes_readBackAsTheyWereSaved() {
        val adjustments = CameraAdjustments(
            byLens = mapOf(
                LensFacing.BACK to LensAdjustments(isExposureAdjustable = true),
                LensFacing.FRONT to LensAdjustments(),
            ),
            byExtensionMode = mapOf(
                ModeSlot(
                    mode = CameraMode.NIGHT,
                    lensFacing = LensFacing.BACK,
                ) to LensAdjustments(),
            ),
        )

        assertEquals(adjustments, mapper.map(mapper.map(adjustments)))
    }

    @Test
    fun aModeThisVersionDoesNotKnow_isDropped() {
        val prefs = CameraAdjustmentPrefs(
            modes = mapOf(
                "TELEPORT" to StoredCameraAdjustments(
                    back = StoredLensAdjustments(isExposureAdjustable = true),
                ),
            ),
        )

        assertEquals(CameraAdjustments(), mapper.map(prefs))
    }
}
