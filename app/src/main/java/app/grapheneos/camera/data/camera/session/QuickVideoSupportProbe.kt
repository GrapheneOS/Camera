package app.grapheneos.camera.data.camera.session

import android.util.Size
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

    private fun probe(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
        photo: PhotoBindSettings,
        features: LensFeatures,
    ): QuickVideoSupport {
        val videoQuality = videoQualitySupport.supported(cameraInfo).firstOrNull { quality ->
            quality.ordinal >= key.videoQuality.ordinal
        }

        // CameraX disables zero shutter lag when VideoCapture is bound. Preserve it when
        // the user selects it on a camera that supports it.
        val usesZeroShutterLag = photo.captureMode == CaptureMode.ZERO_SHUTTER_LAG &&
            features.isZslSupported

        return when {
            videoQuality == null || usesZeroShutterLag -> QuickVideoSupport.Unsupported

            else -> support(
                cameraInfo = cameraInfo,
                key = key,
                photo = photo,
                videoQuality = videoQuality,
            )
        }
    }

    private fun support(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
        photo: PhotoBindSettings,
        videoQuality: VideoQuality,
    ): QuickVideoSupport {
        val photoResolution = photoResolution(
            cameraInfo = cameraInfo,
            key = key,
            photo = photo,
        )

        return when {
            photoResolution != null && isSupported(
                cameraInfo = cameraInfo,
                key = key,
                photo = photo,
                photoResolution = photoResolution,
                videoQuality = videoQuality,
            ) -> QuickVideoSupport.Supported(
                photoResolution = photoResolution,
                videoQuality = videoQuality,
            )

            else -> QuickVideoSupport.Unsupported
        }
    }

    // Use the largest photo resolution CameraX can bind alongside preview alone as the baseline
    // for checking whether quick video fits.
    private fun photoResolution(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
        photo: PhotoBindSettings,
    ): Size? {
        val resolutions = photoResolutionSupport.outputResolutions(
            cameraInfo = cameraInfo,
            aspectRatio = key.aspectRatio,
            ultraHdr = key.ultraHdr,
            highResolution = key.selectHighestResolution,
        )

        return resolutions.firstOrNull { resolution ->
            isSupported(
                cameraInfo = cameraInfo,
                key = key,
                photo = photo,
                photoResolution = resolution,
                videoQuality = null,
            )
        }
    }

    // Without a feature group, CameraX answers by simulating the bind on its own: no round trip to
    // the camera service, and the answer bindToLifecycle() would reach.
    private fun isSupported(
        cameraInfo: CameraInfo,
        key: QuickVideoProbeKey,
        photo: PhotoBindSettings,
        photoResolution: Size,
        videoQuality: VideoQuality?,
    ): Boolean {
        val useCases = cameraSessionPlanFactory.createQuickVideoProbeUseCases(
            aspectRatio = key.aspectRatio,
            photo = PhotoBindRequest(
                settings = photo,
                ultraHdr = key.ultraHdr,
                resolution = photoResolution,
                targetRotation = Surface.ROTATION_0,
            ),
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
