package app.grapheneos.camera.data.camera.mapper

import android.annotation.SuppressLint
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import app.grapheneos.camera.data.camera.model.ManualSettings
import app.grapheneos.camera.data.camera.model.WhiteBalance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@SuppressLint("UnsafeOptInUsageError")
@RunWith(RobolectricTestRunner::class)
class ManualRequestMapperTest {

    private val mapper: ManualRequestMapper = ManualRequestMapperImpl(WhiteBalanceMapperImpl())

    @Test
    fun map_everythingAutomatic_overridesNothing() {
        val options = mapper.map(ManualSettings())
        assertNull(options.getCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE))
        assertNull(options.getCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE))
        assertNull(options.getCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE))
    }

    @Test
    fun map_manualExposure_turnsAutoExposureOff() {
        val options = mapper.map(ManualSettings(iso = 400, exposureTimeNanos = 8_000_000L))

        assertEquals(
            CameraMetadata.CONTROL_AE_MODE_OFF,
            options.getCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE),
        )
        assertEquals(400, options.getCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY))
        assertEquals(
            8_000_000L,
            options.getCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME),
        )
    }

    @Test
    fun map_whiteBalanceAndFocus_leaveAutoExposureAlone() {
        val options = mapper.map(
            ManualSettings(whiteBalance = WhiteBalance.CLOUDY, focusDistance = 2f),
        )

        assertNull(options.getCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE))
        assertEquals(
            CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT,
            options.getCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE),
        )
        assertEquals(
            CameraMetadata.CONTROL_AF_MODE_OFF,
            options.getCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE),
        )
        assertEquals(2f, options.getCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE))
    }
}
