package app.grapheneos.camera.data.camera.session

import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.params.StreamConfigurationMap
import android.os.Build
import android.util.Log
import android.util.Size
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import app.grapheneos.camera.data.camera.model.PhotoResolutions
import app.grapheneos.camera.data.core.model.AspectRatio
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

interface PhotoResolutionSupport {

    fun standardMegapixels(cameraInfo: CameraInfo): Int?

    /** Null when selecting the highest resolution would not give the camera more pixels. */
    fun resolutions(cameraInfo: CameraInfo): PhotoResolutions?

    /** Largest first. */
    fun outputResolutions(
        cameraInfo: CameraInfo,
        aspectRatio: AspectRatio,
        ultraHdr: Boolean,
        highResolution: Boolean,
    ): List<Size>
}

internal class PhotoResolutionSupportImpl @Inject constructor() : PhotoResolutionSupport {

    override fun standardMegapixels(cameraInfo: CameraInfo): Int? {
        return jpegStreams(cameraInfo)?.getOutputSizes(ImageFormat.JPEG).largestMegapixels()
    }

    override fun resolutions(cameraInfo: CameraInfo): PhotoResolutions? {
        val streams = jpegStreams(cameraInfo)
        val standard = streams?.getOutputSizes(ImageFormat.JPEG).largestMegapixels()
        val full = streams?.getHighResolutionOutputSizes(ImageFormat.JPEG).largestMegapixels()

        return when {
            standard == null || full == null || full <= standard -> null
            else -> PhotoResolutions(
                standardMegapixels = standard,
                fullMegapixels = full,
            )
        }
    }

    override fun outputResolutions(
        cameraInfo: CameraInfo,
        aspectRatio: AspectRatio,
        ultraHdr: Boolean,
        highResolution: Boolean,
    ): List<Size> {
        val streams = jpegStreams(cameraInfo) ?: return emptyList()
        val format = photoFormat(ultraHdr)
        val standard = streams.getOutputSizes(format)?.toList().orEmpty()
        val high = when {
            highResolution -> streams.getHighResolutionOutputSizes(format)?.toList().orEmpty()
            else -> emptyList()
        }

        return (standard + high)
            .distinct()
            .filter { size -> matches(size, aspectRatio) }
            .sortedByDescending { size -> size.width.toLong() * size.height }
    }

    // The same check as CameraX's AspectRatioUtil.hasMatchingAspectRatio, which isn't public API.
    private fun matches(
        size: Size,
        aspectRatio: AspectRatio,
    ): Boolean {
        val width = size.width
        val height = size.height
        val widthPerHeight = aspectRatio.width.toDouble() / aspectRatio.height
        val isWidthAligned = width % ALIGNMENT == 0
        val isHeightAligned = height % ALIGNMENT == 0

        return when {
            width.toLong() * aspectRatio.height == height.toLong() * aspectRatio.width -> true
            width.toLong() * height < VGA_AREA -> false

            isWidthAligned && isHeightAligned -> {
                isWithinAlignment(
                    side = width,
                    sideFromRatio = (height - ALIGNMENT) * widthPerHeight,
                ) || isWithinAlignment(
                    side = height,
                    sideFromRatio = (width - ALIGNMENT) / widthPerHeight,
                )
            }

            isWidthAligned -> isWithinAlignment(
                side = width,
                sideFromRatio = height * widthPerHeight,
            )

            isHeightAligned -> isWithinAlignment(
                side = height,
                sideFromRatio = width / widthPerHeight,
            )

            else -> false
        }
    }

    private fun isWithinAlignment(
        side: Int,
        sideFromRatio: Double,
    ): Boolean {
        return abs(side - sideFromRatio) < ALIGNMENT
    }

    private fun photoFormat(ultraHdr: Boolean): Int {
        return when {
            ultraHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                ImageFormat.JPEG_R
            }

            else -> ImageFormat.JPEG
        }
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun jpegStreams(cameraInfo: CameraInfo): StreamConfigurationMap? {
        return try {
            Camera2CameraInfo.from(cameraInfo).getCameraCharacteristic(
                CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP,
            )
        } catch (exception: IllegalArgumentException) {
            Log.w(TAG, "Camera info carries no camera2 characteristics", exception)
            null
        }
    }

    private fun Array<Size>?.largestMegapixels(): Int? {
        val pixels = this?.maxOfOrNull { it.width.toLong() * it.height } ?: return null

        return (pixels / PIXELS_PER_MEGAPIXEL).roundToInt()
    }

    private companion object {
        const val TAG = "PhotoResolutionSupport"
        const val PIXELS_PER_MEGAPIXEL = 1_000_000.0
        const val ALIGNMENT = 16
        const val VGA_AREA = 640L * 480
    }
}
