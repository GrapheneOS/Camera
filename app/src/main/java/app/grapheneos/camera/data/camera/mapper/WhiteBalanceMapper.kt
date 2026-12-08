package app.grapheneos.camera.data.camera.mapper

import android.hardware.camera2.CameraMetadata
import app.grapheneos.camera.data.camera.model.WhiteBalance
import javax.inject.Inject

interface WhiteBalanceMapper {
    fun map(whiteBalance: WhiteBalance): Int
}

internal class WhiteBalanceMapperImpl @Inject constructor() : WhiteBalanceMapper {
    override fun map(whiteBalance: WhiteBalance): Int {
        return when (whiteBalance) {
            WhiteBalance.AUTO -> CameraMetadata.CONTROL_AWB_MODE_AUTO
            WhiteBalance.INCANDESCENT -> CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT
            WhiteBalance.FLUORESCENT -> CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT
            WhiteBalance.WARM_FLUORESCENT -> CameraMetadata.CONTROL_AWB_MODE_WARM_FLUORESCENT
            WhiteBalance.DAYLIGHT -> CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT
            WhiteBalance.CLOUDY -> CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
            WhiteBalance.TWILIGHT -> CameraMetadata.CONTROL_AWB_MODE_TWILIGHT
            WhiteBalance.SHADE -> CameraMetadata.CONTROL_AWB_MODE_SHADE
        }
    }
}
