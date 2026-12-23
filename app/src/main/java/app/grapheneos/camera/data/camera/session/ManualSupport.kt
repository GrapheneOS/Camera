package app.grapheneos.camera.data.camera.session

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import app.grapheneos.camera.data.camera.mapper.WhiteBalanceMapper
import app.grapheneos.camera.data.camera.model.ManualCapabilities
import app.grapheneos.camera.data.camera.model.WhiteBalance
import javax.inject.Inject

interface ManualSupport {

    fun isManualSensorSupported(cameraInfo: CameraInfo): Boolean

    fun capabilities(cameraInfo: CameraInfo): ManualCapabilities
}

internal class ManualSupportImpl @Inject constructor(
    private val whiteBalanceMapper: WhiteBalanceMapper,
) : ManualSupport {

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    override fun isManualSensorSupported(cameraInfo: CameraInfo): Boolean {
        val capabilities = Camera2CameraInfo.from(cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)

        return capabilities?.contains(
            CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR,
        ) == true
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    override fun capabilities(cameraInfo: CameraInfo): ManualCapabilities {
        val info = Camera2CameraInfo.from(cameraInfo)
        val isManualSensor = isManualSensorSupported(cameraInfo)
        val isoRange = info
            .getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            ?.takeIf { isManualSensor }
        val exposureTimeRange = info
            .getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            ?.takeIf { isManualSensor }
        val maxFrameDuration = info
            .getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_MAX_FRAME_DURATION)
        val awbModes = info
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
            ?: intArrayOf()
        val afModes = info
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
            ?: intArrayOf()
        // 0 is a lens that cannot be moved.
        val minimumFocusDistance = info
            .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
            ?.takeIf { it > 0f && CameraMetadata.CONTROL_AF_MODE_OFF in afModes }

        return ManualCapabilities(
            isoRange = isoRange?.let { it.lower..it.upper },
            exposureTimeRange = exposureTimeRange?.let { range ->
                // A frame cannot expose for longer than it lasts.
                range.lower..minOf(range.upper, maxFrameDuration ?: range.upper)
            },
            whiteBalances = WhiteBalance.entries.filter { whiteBalanceMapper.map(it) in awbModes },
            minimumFocusDistance = minimumFocusDistance,
        )
    }
}
