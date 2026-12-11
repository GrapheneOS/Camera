package app.grapheneos.camera.data.camera.session

import android.hardware.camera2.CameraCharacteristics
import android.os.Build
import android.util.Log
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import app.grapheneos.camera.data.camera.model.LensOptics
import javax.inject.Inject
import kotlin.math.hypot

interface LensZoomRatioReader {

    /**
     * Approximate, one per lens: a crop of a lens's sensor is left out. Empty when the lenses
     * cannot be described. May block.
     */
    fun read(cameraInfo: CameraInfo): List<Float>
}

// CameraInfo.getIntrinsicZoomRatio would answer this, but CameraX 1.6.2 throws
// UnsupportedOperationException for it on physical camera infos. The static metadata of a logical
// camera describes its default physical camera, the one at zoom ratio 1.0.
internal class LensZoomRatioReaderImpl @Inject constructor() : LensZoomRatioReader {

    // CameraX loads the characteristics of a physical camera on first use and wraps whatever that
    // threw, a CameraAccessException included, in an IllegalStateException.
    override fun read(cameraInfo: CameraInfo): List<Float> {
        return try {
            lensZoomRatios(cameraInfo)
        } catch (exception: IllegalStateException) {
            Log.w(TAG, "Lenses of the camera could not be described", exception)
            emptyList()
        }
    }

    private fun lensZoomRatios(cameraInfo: CameraInfo): List<Float> {
        val reference = opticsOf(cameraInfo) ?: return emptyList()
        val lenses = cameraInfo.physicalCameraInfos.mapNotNull(::opticsOf)

        return reference.zoomRatiosFor(lenses)
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun opticsOf(cameraInfo: CameraInfo): LensOptics? {
        val camera2Info = Camera2CameraInfo.from(cameraInfo)
        val focalLength = camera2Info
            .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.firstOrNull()
        val sensorDiagonal = activeSensorDiagonal(camera2Info)

        return when {
            focalLength == null || sensorDiagonal == null -> null
            !focalLength.isMeasurable() || !sensorDiagonal.isMeasurable() -> null
            else -> LensOptics(
                focalLength = focalLength,
                sensorDiagonal = sensorDiagonal,
                opticalCenter = opticalCenter(camera2Info),
            )
        }
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun activeSensorDiagonal(camera2Info: Camera2CameraInfo): Float? {
        val physicalSize = camera2Info
            .getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val pixelArray = camera2Info
            .getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        val activeArray = camera2Info
            .getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)

        return when {
            physicalSize == null || pixelArray == null || activeArray == null -> null
            else -> hypot(
                physicalSize.width * activeArray.width() / pixelArray.width,
                physicalSize.height * activeArray.height() / pixelArray.height,
            )
        }
    }

    private fun Float.isMeasurable(): Boolean {
        return isFinite() && this > 0f
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun opticalCenter(camera2Info: Camera2CameraInfo): LensOptics.OpticalCenter? {
        val reference = camera2Info
            .getCameraCharacteristic(CameraCharacteristics.LENS_POSE_REFERENCE)
        val coordinates = camera2Info
            .getCameraCharacteristic(CameraCharacteristics.LENS_POSE_TRANSLATION)

        return when {
            reference == null || coordinates == null -> null
            isUndefinedPoseReference(reference) -> null
            coordinates.size != POSE_DIMENSIONS || !coordinates.all(Float::isFinite) -> null
            else -> LensOptics.OpticalCenter(
                reference = reference,
                x = coordinates[0],
                y = coordinates[1],
                z = coordinates[2],
            )
        }
    }

    private fun isUndefinedPoseReference(reference: Int): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            reference == CameraCharacteristics.LENS_POSE_REFERENCE_UNDEFINED
    }

    private companion object {
        private const val TAG = "LensZoomRatioReader"
        private const val POSE_DIMENSIONS = 3
    }
}
