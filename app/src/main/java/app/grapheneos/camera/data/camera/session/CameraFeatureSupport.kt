package app.grapheneos.camera.data.camera.session

import android.hardware.camera2.CameraCharacteristics
import android.util.Log
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.DynamicRange
import androidx.camera.core.ExperimentalZeroShutterLag
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import app.grapheneos.camera.data.camera.model.LensFeatures
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.VideoFrameRate
import javax.inject.Inject

interface CameraFeatureSupport {

    fun features(cameraInfo: CameraInfo): LensFeatures

    /**
     * Every camera rather than the one in use: a setting stays where the user left it whichever
     * camera the settings were opened from, and is applied wherever the camera supports it.
     */
    fun featuresByLens(provider: ProcessCameraProvider): Map<LensFacing, LensFeatures>

    fun hasManualSensor(provider: ProcessCameraProvider): Boolean
}

internal class CameraFeatureSupportImpl @Inject constructor(
    private val featureCombinationSupport: FeatureCombinationSupport,
    private val manualSupport: ManualSupport,
) : CameraFeatureSupport {

    // Stabilization, HDR video and 60 fps are only ever requested through the feature group (see bind),
    // which in turn needs the platform to be able to verify feature combinations, so a camera
    // that can stabilize or record HLG is not on its own enough: where the group cannot be used
    // nothing applies them, and offering the toggle there is offering a control that does
    // nothing.
    @androidx.annotation.OptIn(ExperimentalZeroShutterLag::class)
    override fun features(cameraInfo: CameraInfo): LensFeatures {
        val canUseFeatureGroup = featureCombinationSupport.canVerify(cameraInfo)

        return LensFeatures(
            isZslSupported = cameraInfo.isZslSupported,
            isVideoStabilizationSupported = canUseFeatureGroup && canStabilize(cameraInfo),
            isHdrVideoSupported = canUseFeatureGroup && canRecordHlg(cameraInfo),
            isHighFrameRateSupported = canUseFeatureGroup && canRunAtHighFrameRate(cameraInfo),
            isUltraHdrSupported = canCaptureUltraHdr(cameraInfo),
            isHardwareLevelFullOrBetter = isHardwareLevelFullOrBetter(cameraInfo),
        )
    }

    override fun featuresByLens(provider: ProcessCameraProvider): Map<LensFacing, LensFeatures> {
        return camerasByLens(provider) { cameraInfo ->
            features(cameraInfo)
        }
    }

    override fun hasManualSensor(provider: ProcessCameraProvider): Boolean {
        return LensFacing.entries
            .map(::cameraSelectorFor)
            .filter(provider::hasCamera)
            .any { manualSupport.isManualSensorSupported(provider.getCameraInfo(it)) }
    }

    // The toggle asks for both kinds of stabilization (see the preferred feature group in
    // bind), preferring the preview kind and falling back to the recording-only kind,
    // so it is meaningful whenever either one is available. Testing only the recorder
    // capability both hid the toggle on cameras that can stabilize the preview but not the
    // recording, and offered it on cameras where only the recorder can stabilize - where
    // the bind used to ask exclusively for preview stabilization, leaving the toggle with
    // nothing to do.
    private fun canStabilize(cameraInfo: CameraInfo): Boolean {
        return Preview.getPreviewCapabilities(cameraInfo).isStabilizationSupported ||
            Recorder.getVideoCapabilities(cameraInfo).isStabilizationSupported
    }

    private fun canRecordHlg(cameraInfo: CameraInfo): Boolean {
        val dynamicRanges = Recorder.getVideoCapabilities(cameraInfo).supportedDynamicRanges

        return DynamicRange.HLG_10_BIT in dynamicRanges
    }

    private fun canRunAtHighFrameRate(cameraInfo: CameraInfo): Boolean {
        val framesPerSecond = VideoFrameRate.FPS_60.framesPerSecond

        return cameraInfo.supportedFrameRateRanges.any { range ->
            range.lower == framesPerSecond && range.upper == framesPerSecond
        }
    }

    private fun canCaptureUltraHdr(cameraInfo: CameraInfo): Boolean {
        val outputFormats = ImageCapture.getImageCaptureCapabilities(cameraInfo)
            .supportedOutputFormats

        return ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR in outputFormats
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun isHardwareLevelFullOrBetter(cameraInfo: CameraInfo): Boolean {
        val level = try {
            Camera2CameraInfo.from(cameraInfo).getCameraCharacteristic(
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL,
            )
        } catch (exception: IllegalArgumentException) {
            Log.w(TAG, "Camera info carries no camera2 characteristics", exception)
            null
        }

        return level == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL ||
            level == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3
    }

    private companion object {
        const val TAG = "CameraFeatureSupport"
    }
}
