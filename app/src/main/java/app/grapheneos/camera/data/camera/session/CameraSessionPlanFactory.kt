package app.grapheneos.camera.data.camera.session

import android.annotation.SuppressLint
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.ExperimentalZeroShutterLag
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.MirrorMode
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.featuregroup.GroupableFeature
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.video.GroupableFeatures
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.video.internal.muxer.MediaMuxerImpl
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapper
import app.grapheneos.camera.data.camera.model.CameraBindRequest
import app.grapheneos.camera.data.camera.model.CameraSessionPlan
import app.grapheneos.camera.data.camera.model.FeatureGroupRequest
import app.grapheneos.camera.data.camera.model.PhotoBindRequest
import app.grapheneos.camera.data.camera.model.VideoBindSettings
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.VideoQuality
import javax.inject.Inject

interface CameraSessionPlanFactory {

    fun create(request: CameraBindRequest): CameraSessionPlan

    fun createQrAnalysis(): ImageAnalysis

    /** Nothing in these is set through a non-groupable API, so a feature group can be probed. */
    fun createProbeUseCases(aspectRatio: AspectRatio): List<UseCase>

    /** The photo alone where [videoQuality] is null. */
    fun createQuickVideoProbeUseCases(
        aspectRatio: AspectRatio,
        photo: PhotoBindRequest,
        videoQuality: VideoQuality?,
    ): List<UseCase>
}

internal class CameraSessionPlanFactoryImpl @Inject constructor(
    private val cameraXConstantsMapper: CameraXConstantsMapper,
) : CameraSessionPlanFactory {

    override fun create(request: CameraBindRequest): CameraSessionPlan {
        return CameraSessionPlan(
            videoCapture = buildVideoOutput(request),
            imageCapture = request.photo?.let { photo ->
                buildImageCapture(
                    photo = photo,
                    isManual = request.manualCaptureCallback != null,
                    aspectRatio = request.aspectRatio,
                )
            },
            preview = buildPreview(request),
            preferredFeatures = preferredFeatures(request),
        )
    }

    override fun createQrAnalysis(): ImageAnalysis {
        val resolutionStrategy = ResolutionStrategy(
            QR_ANALYSIS_SIZE,
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
        )

        return ImageAnalysis.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(resolutionStrategy)
                    .build(),
            )
            .setOutputImageRotationEnabled(true)
            .build()
    }

    override fun createProbeUseCases(aspectRatio: AspectRatio): List<UseCase> {
        return listOf(
            buildProbePreview(aspectRatio),
            VideoCapture.withOutput(Recorder.Builder().build()),
        )
    }

    override fun createQuickVideoProbeUseCases(
        aspectRatio: AspectRatio,
        photo: PhotoBindRequest,
        videoQuality: VideoQuality?,
    ): List<UseCase> {
        return listOfNotNull(
            buildProbePreview(
                aspectRatio = aspectRatio,
            ),
            buildImageCapture(
                photo = photo,
                aspectRatio = aspectRatio,
                isManual = false,
            ),
            videoQuality?.let { quality ->
                buildQuickVideoCapture(
                    quality = quality,
                    aspectRatio = aspectRatio,
                    mirrorOnFrontCamera = false,
                )
            },
        )
    }

    private fun buildProbePreview(aspectRatio: AspectRatio): Preview {
        return Preview.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(aspectRatioStrategy(aspectRatio))
                    .build(),
            )
            .build()
    }

    private fun aspectRatioStrategy(
        aspectRatio: AspectRatio,
        fallbackRule: Int = AspectRatioStrategy.FALLBACK_RULE_AUTO,
    ): AspectRatioStrategy {
        return AspectRatioStrategy(
            cameraXConstantsMapper.map(aspectRatio),
            fallbackRule,
        )
    }

    private fun buildVideoOutput(request: CameraBindRequest): VideoCapture<Recorder>? {
        val video = request.video
        val quickVideo = request.quickVideo

        return when {
            video != null -> buildVideoCapture(
                video = video,
                featureGroup = request.featureGroup,
            )

            quickVideo != null -> buildQuickVideoCapture(
                quality = quickVideo.quality,
                aspectRatio = request.aspectRatio,
                mirrorOnFrontCamera = quickVideo.mirrorOnFrontCamera,
            )

            else -> null
        }
    }

    private fun buildVideoCapture(
        video: VideoBindSettings,
        featureGroup: FeatureGroupRequest,
    ): VideoCapture<Recorder> {
        val recorderBuilder = recorderBuilder()

        when (featureGroup) {
            is FeatureGroupRequest.Requested -> {}
            FeatureGroupRequest.Unused -> {
                val quality = cameraXConstantsMapper.map(video.quality)
                recorderBuilder.setQualitySelector(QualitySelector.from(quality))
            }
        }

        // On cameras where the feature group is not used (see CameraFeatureSupport)
        // EIS is deliberately left off. The pre-1.6 stabilization setters cannot be applied
        // on top of the recorder's higher qualities -- UHD in particular is in none of the
        // stabilization-guaranteed configurations -- so requesting them would either kill
        // the preview or force the quality down. We keep the selected quality (4K by
        // default) and simply do not stabilize. This is the app's long-standing behavior
        // (EIS regressed here when it moved off the Camera2 API); the toggle is hidden
        // rather than left inert on these cameras, and implementing EIS for them -- the
        // pre-1.6 setters, restricted to the qualities that permit them -- is a separate
        // change that needs a device the feature group cannot serve to test on.

        return videoCapture(
            recorder = recorderBuilder.build(),
            mirrorOnFrontCamera = video.mirrorOnFrontCamera,
        )
    }

    // Plain streams only: stabilization, HDR and 60 fps would change the preview and the photo.
    // The video is framed as the photo is, so it records what the preview shows.
    private fun buildQuickVideoCapture(
        quality: VideoQuality,
        aspectRatio: AspectRatio,
        mirrorOnFrontCamera: Boolean,
    ): VideoCapture<Recorder> {
        val recorder = recorderBuilder()
            .setQualitySelector(QualitySelector.from(cameraXConstantsMapper.map(quality)))
            .setAspectRatio(cameraXConstantsMapper.map(aspectRatio))
            .build()

        return videoCapture(
            recorder = recorder,
            mirrorOnFrontCamera = mirrorOnFrontCamera,
        )
    }

    private fun videoCapture(
        recorder: Recorder,
        mirrorOnFrontCamera: Boolean,
    ): VideoCapture<Recorder> {
        val videoCaptureBuilder = VideoCapture.Builder(recorder)

        if (mirrorOnFrontCamera) {
            videoCaptureBuilder.setMirrorMode(MirrorMode.MIRROR_MODE_ON_FRONT_ONLY)
        }

        return videoCaptureBuilder.build()
    }

    @SuppressLint("RestrictedApi")
    private fun recorderBuilder(): Recorder.Builder {
        // camera-video 1.6 writes mp4 through the media3 muxer, which cannot keep up with
        // 2160p on a Tensor device: the audio queue overflows a few seconds in and stop
        // then has to drain everything the muxer is behind by. The platform muxer, which
        // is what every release up to 1.5 used, keeps up. Both live in an internal
        // package, so this has to be re-checked on every camera-video upgrade.
        return Recorder.Builder().setMuxerFactory { MediaMuxerImpl() }
    }

    // A given resolution is the one the photo gets without a video beside it (see
    // QuickVideoSupportProbe): held to it, the photo cannot quietly shrink to make room.
    private fun buildImageCapture(
        photo: PhotoBindRequest,
        aspectRatio: AspectRatio,
        isManual: Boolean,
    ): ImageCapture {
        val settings = photo.settings
        val resolution = photo.resolution
        val aspectRatioFallbackRule = when (resolution) {
            null -> AspectRatioStrategy.FALLBACK_RULE_AUTO
            else -> AspectRatioStrategy.FALLBACK_RULE_NONE
        }
        val resolutionSelectorBuilder = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy(aspectRatio, aspectRatioFallbackRule))

        if (resolution != null) {
            resolutionSelectorBuilder.setResolutionStrategy(
                ResolutionStrategy(resolution, ResolutionStrategy.FALLBACK_RULE_NONE),
            )
        }

        if (settings.selectHighestResolution) {
            resolutionSelectorBuilder.setAllowedResolutionMode(
                ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE,
            )
        }

        val imageCaptureBuilder = ImageCapture.Builder()
            .setCaptureMode(cameraXCaptureMode(settings.captureMode, isManual))
            .setTargetRotation(photo.targetRotation)
            .setResolutionSelector(resolutionSelectorBuilder.build())
            .setFlashMode(cameraXConstantsMapper.map(settings.flashMode))
            .setJpegQuality(settings.quality.percent)

        if (photo.ultraHdr) {
            imageCaptureBuilder.setOutputFormat(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR)
        }

        return imageCaptureBuilder.build()
    }

    @OptIn(ExperimentalZeroShutterLag::class)
    private fun cameraXCaptureMode(captureMode: CaptureMode, isManual: Boolean): Int {
        return when (captureMode) {
            CaptureMode.SPEED -> ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
            CaptureMode.QUALITY -> ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
            CaptureMode.ZERO_SHUTTER_LAG if isManual -> ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
            CaptureMode.ZERO_SHUTTER_LAG -> ImageCapture.CAPTURE_MODE_ZERO_SHUTTER_LAG
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun buildPreview(request: CameraBindRequest): Preview {
        val previewBuilder = Preview.Builder()
            .setTargetRotation(request.previewTargetRotation)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(aspectRatioStrategy(request.aspectRatio))
                    .build(),
            )

        // Pixels and potentially other devices enable EIS by default, which reduces the field of
        // view and image quality for image capture if it's not explicitly disabled.
        //
        // setPreviewStabilizationEnabled() is one of the non-groupable setters that SessionConfig
        // rejects outright once a feature group is in use, so it must not be called at all --
        // with either value -- when a feature group is requested below, for stabilization or
        // HDR. On every other path it is explicitly disabled: EIS is not applied off the feature
        // group (see the VideoCapture builder above), and leaving it unset would let a device
        // default preview stabilization cost photo capture its field of view.
        when (request.featureGroup) {
            is FeatureGroupRequest.Requested -> {}
            FeatureGroupRequest.Unused -> previewBuilder.setPreviewStabilizationEnabled(false)
        }

        request.manualCaptureCallback?.let { callback ->
            Camera2Interop.Extender(previewBuilder).setSessionCaptureCallback(callback)
        }

        return previewBuilder.build()
    }

    // The list ordering encodes priority (highest priority first): CameraX walks the subsets
    // of this list in order and binds the first one the camera supports, so trailing features
    // are the ones given up first.
    //
    // The video quality leads because it is an explicit, deliberate choice from a spinner,
    // whereas stabilization is a toggle that defaults to on and that most users never touch;
    // an explicit choice should not lose to a default. HDR is off unless turned on, so it
    // outranks stabilization but not the quality. 60 fps is only requested once it has been
    // checked to fit the quality and HDR (see HighFrameRateSupportResolver), so it comes right after
    // them and still ahead of stabilization. This inverts the CameraX 1.5.x
    // behaviour, where asking for 2160p on a Pixel silently recorded at 1080p because
    // stabilization won. Whatever is given up is now reported by onFeaturesSelected().
    //
    // Both stabilization features are listed because the EIS toggle is offered whenever
    // either kind is supported (see CameraFeatureSupport). They share one feature
    // type, so CameraX never selects both and skips the subsets containing the pair; the
    // effective order is quality+preview-stabilization, quality+video-stabilization, quality
    // alone, then the same three without the quality. Preview stabilization is preferred
    // because it stabilizes the preview and the recording alike, making the framing that is
    // shown the framing that is recorded, while video stabilization only stabilizes the file.
    //
    // If the quality feature is dropped the quality follows Recorder's default quality
    // selector (FHD, HD, SD in that order).
    private fun preferredFeatures(request: CameraBindRequest): List<GroupableFeature> {
        val featureGroup = request.featureGroup
        if (featureGroup !is FeatureGroupRequest.Requested) return emptyList()

        return buildList {
            addAll(featureGroup.chosenFeatures())

            if (featureGroup.stabilization) {
                add(GroupableFeature.PREVIEW_STABILIZATION)
                add(GroupableFeatures.VIDEO_STABILIZATION)
            }
        }
    }

    private companion object {
        val QR_ANALYSIS_SIZE = Size(960, 960)
    }
}
