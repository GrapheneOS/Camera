package app.grapheneos.camera.data.camera.mapper

import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import app.grapheneos.camera.data.camera.model.ManualSettings
import app.grapheneos.camera.data.camera.model.WhiteBalance
import javax.inject.Inject

interface ManualRequestMapper {
    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    fun map(settings: ManualSettings): CaptureRequestOptions
}

internal class ManualRequestMapperImpl @Inject constructor(
    private val whiteBalanceMapper: WhiteBalanceMapper,
) : ManualRequestMapper {
    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    override fun map(settings: ManualSettings): CaptureRequestOptions {
        val builder = CaptureRequestOptions.Builder()

        addExposure(builder, settings)
        if (settings.whiteBalance != WhiteBalance.AUTO) {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                whiteBalanceMapper.map(settings.whiteBalance),
            )
        }
        settings.focusDistance?.let { distance ->
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CameraMetadata.CONTROL_AF_MODE_OFF,
            )
            builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, distance)
        }
        return builder.build()
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun addExposure(
        builder: CaptureRequestOptions.Builder,
        settings: ManualSettings,
    ) {
        val iso = settings.iso ?: return
        val exposureTimeNanos = settings.exposureTimeNanos ?: return

        builder.setCaptureRequestOption(
            CaptureRequest.CONTROL_AE_MODE,
            CameraMetadata.CONTROL_AE_MODE_OFF,
        )
        builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
        builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, exposureTimeNanos)
    }
}
