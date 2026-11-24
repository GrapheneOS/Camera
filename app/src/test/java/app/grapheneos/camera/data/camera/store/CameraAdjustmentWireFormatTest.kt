package app.grapheneos.camera.data.camera.store

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraAdjustmentWireFormatTest {

    @Test
    fun lensesAndModes_areWrittenWithTheirWireNames() {
        val prefs = CameraAdjustmentPrefs(
            lenses = StoredCameraAdjustments(
                back = StoredLensAdjustments(isExposureAdjustable = true),
            ),
            modes = mapOf(
                "NIGHT" to StoredCameraAdjustments(back = StoredLensAdjustments()),
            ),
        )

        assertEquals(
            """{"lenses":{"back":{"exposure_adjustable":true}},""" +
                """"modes":{"NIGHT":{"back":{}}}}""",
            Json.encodeToString(CameraAdjustmentPrefs.serializer(), prefs),
        )
    }
}
