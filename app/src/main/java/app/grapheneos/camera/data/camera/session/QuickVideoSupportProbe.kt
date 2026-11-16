package app.grapheneos.camera.data.camera.session

import android.view.Surface
import androidx.camera.core.CameraInfo
import androidx.camera.core.SessionConfig
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.LensFeatures
import app.grapheneos.camera.data.camera.model.PhotoBindRequest
import app.grapheneos.camera.data.camera.model.PhotoBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBinding
import app.grapheneos.camera.data.camera.model.QuickVideoProbeKey
import app.grapheneos.camera.data.camera.model.QuickVideoSupport
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.VideoQuality
import javax.inject.Inject

interface QuickVideoSupportProbe {

    /**
     * The video to bind beside the photo, or null when it would cost the photo anything: the
     * resolution it gets without the video, Ultra HDR, zero shutter lag. It is never above full
     * HD, and below the asked quality only where the camera does not record at it.
     */
    fun binding(
        cameraInfo: CameraInfo?,
        lensFacing: LensFacing,
        extensionMode: ExtensionMode?,
        settings: CameraBindSettings,
        features: LensFeatures,
    ): QuickVideoBinding?

    /** For a [binding] that failed to bind after all: it is not offered again. */
    fun reject(binding: QuickVideoBinding)
}

internal class QuickVideoSupportProbeImpl @Inject constructor(
    private val featureCombinationSupport: FeatureCombinationSupport,
    private val photoResolutionSupport: PhotoResolutionSupport,
    private val videoQualitySupport: VideoQualitySupport,
    private val cameraSessionPlanFactory: CameraSessionPlanFactory,
    private val cameraProbeCache: CameraProbeCache,
) : QuickVideoSupportProbe {

    override fun binding(
        cameraInfo: CameraInfo?,
        lensFacing: LensFacing,
        extensionMode: ExtensionMode?,
        settings: CameraBindSettings,
        features: LensFeatures,
    ): QuickVideoBinding? {
        val quickVideo = settings.quickVideo
        val photo = settings.photo

        if (quickVideo == null || photo == null || cameraInfo == null) return null

        val key = QuickVideoProbeKey(
            lensFacing = lensFacing,
            extensionMode = extensionMode,
            videoQuality = cappedQuality(quickVideo.quality),
            aspectRatio = settings.aspectRatio,
            captureMode = photo.captureMode,
            selectHighestResolution = photo.selectHighestResolution,
            ultraHdr = photo.usesUltraHdr(features),
        )
        val support = cameraProbeCache.getOrProbe(key) {
            probe(
                cameraInfo = cameraInfo,
                key = key,
                photo = photo,
                features = features,
            )
        }

        return (support as? QuickVideoSupport.Supported)?.let {
            QuickVideoBinding(
                probeKey = key,
                settings = quickVideo.copy(quality = it.videoQuality),
                photoResolution = it.photoResolution,
            )
        }
    }

    override fun reject(binding: QuickVideoBinding) {
        cameraProbeCache[binding.probeKey] = QuickVideoSupport.Unsupported
    }

    // The photo keeps the largest resolution of its aspect ratio, which is the one CameraX gives
    // it beside the preview alone. CameraX turns zero shutter lag off whenever a VideoCapture is
    // bound, so a camera using it has nothing to keep.
    private fun probe(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
        photo: PhotoBindSettings,
        features: LensFeatures,
    ): QuickVideoSupport {
        val photoResolution = photoResolutionSupport.largestOutputResolution(
            cameraInfo = cameraInfo,
            aspectRatio = key.aspectRatio,
            ultraHdr = key.ultraHdr,
            highResolution = key.selectHighestResolution,
        )
        val videoQuality = videoQualitySupport.supported(cameraInfo).firstOrNull { quality ->
            quality.ordinal >= key.videoQuality.ordinal
        }
        val usesZeroShutterLag = photo.captureMode == CaptureMode.ZERO_SHUTTER_LAG &&
            features.isZslSupported

        if (photoResolution == null || videoQuality == null || usesZeroShutterLag) {
            return QuickVideoSupport.Unsupported
        }

        val photoRequest = PhotoBindRequest(
            settings = photo,
            ultraHdr = key.ultraHdr,
            resolution = photoResolution,
            targetRotation = Surface.ROTATION_0,
        )
        val fits = isGuaranteed(cameraInfo = cameraInfo, key = key) || isConfirmed(
            cameraInfo = cameraInfo,
            key = key,
            photo = photoRequest,
            videoQuality = videoQuality,
        )

        return when {
            fits -> QuickVideoSupport.Supported(
                photoResolution = photoResolution,
                videoQuality = videoQuality,
            )

            else -> QuickVideoSupport.Unsupported
        }
    }

    // Ultra HDR, the high resolutions and extensions are outside the guarantee. A screen smaller
    // than 1080p makes the preview size smaller too; the bind then fails once and the video is
    // left out (see CameraSession).
    private fun isGuaranteed(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
    ): Boolean {
        return !key.ultraHdr &&
            !key.selectHighestResolution &&
            key.extensionMode == null &&
            featureCombinationSupport.guaranteesFullPhotoBesideVideo(cameraInfo)
    }

    // Only a camera whose platform can genuinely answer is asked (see FeatureCombinationSupport);
    // everywhere else the photo is left alone.
    private fun isConfirmed(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
        photo: PhotoBindRequest,
        videoQuality: VideoQuality,
    ): Boolean {
        if (!featureCombinationSupport.canVerify(cameraInfo)) return false

        val useCases = cameraSessionPlanFactory.createQuickVideoProbeUseCases(
            aspectRatio = key.aspectRatio,
            photo = photo,
            videoQuality = videoQuality,
        )

        return cameraInfo.isSessionConfigSupported(SessionConfig(useCases = useCases))
    }

    private fun cappedQuality(asked: VideoQuality): VideoQuality {
        return when {
            asked.ordinal < QUICK_VIDEO_QUALITY_CAP.ordinal -> QUICK_VIDEO_QUALITY_CAP
            else -> asked
        }
    }

    private companion object {
        val QUICK_VIDEO_QUALITY_CAP = VideoQuality.FHD
    }
}
