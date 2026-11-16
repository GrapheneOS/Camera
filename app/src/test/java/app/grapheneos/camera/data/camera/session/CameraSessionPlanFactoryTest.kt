package app.grapheneos.camera.data.camera.session

import android.util.Size
import androidx.camera.core.AspectRatio as CameraXAspectRatio
import androidx.camera.core.ImageCapture
import androidx.camera.core.SessionConfig
import androidx.camera.core.UseCase
import androidx.camera.core.featuregroup.GroupableFeature
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.video.GroupableFeatures
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapperImpl
import app.grapheneos.camera.data.camera.model.CameraBindRequest
import app.grapheneos.camera.data.camera.model.CameraSessionPlan
import app.grapheneos.camera.data.camera.model.FeatureGroupRequest
import app.grapheneos.camera.data.camera.model.PhotoBindRequest
import app.grapheneos.camera.data.camera.model.PhotoBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBindSettings
import app.grapheneos.camera.data.camera.model.VideoBindSettings
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.JpegQuality
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.core.model.VideoQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CameraSessionPlanFactoryTest {

    @Test
    fun create_photoMode_buildsAPhotoAndPreviewSession() {
        val plan = buildPlan(request())

        assertNotNull(plan.imageCapture)
        assertNull(plan.videoCapture)
        assertTrue(plan.preferredFeatures.isEmpty())
    }

    @Test
    fun create_videoModeWithoutPhotoCapture_buildsNoImageCapture() {
        val plan = buildPlan(
            request(includesVideoCapture = true, includesImageCapture = false),
        )

        assertNotNull(plan.videoCapture)
        assertNull(plan.imageCapture)
    }

    @Test
    fun create_ultraHdr_reachesTheImageCapture() {
        val plain = buildPlan(request())
        val ultraHdr = buildPlan(request(ultraHdr = true))

        assertEquals(ImageCapture.OUTPUT_FORMAT_JPEG, plain.imageCapture?.outputFormat)
        assertEquals(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR, ultraHdr.imageCapture?.outputFormat)
    }

    @Test
    fun create_eachCaptureMode_reachesTheImageCapture() {
        mapOf(
            CaptureMode.SPEED to ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY,
            CaptureMode.QUALITY to ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY,
            CaptureMode.ZERO_SHUTTER_LAG to ImageCapture.CAPTURE_MODE_ZERO_SHUTTER_LAG,
        ).forEach { (captureMode, cameraXCaptureMode) ->
            val plan = buildPlan(request(captureMode = captureMode))

            assertEquals(cameraXCaptureMode, plan.imageCapture?.captureMode)
        }
    }

    @Test
    fun create_theRequestedFlashAndRotation_reachTheImageCapture() {
        val plan = buildPlan(
            request(flashMode = FlashMode.ON, imageCaptureTargetRotation = 3),
        )

        assertEquals(ImageCapture.FLASH_MODE_ON, plan.imageCapture?.flashMode)
        assertEquals(3, plan.imageCapture?.targetRotation)
    }

    @Test
    fun create_aFeatureGroupSession_leadsWithTheVideoQuality() {
        val plan = buildPlan(featureGroupRequest())

        assertEquals(
            listOf(
                GroupableFeatures.UHD_RECORDING,
                GroupableFeature.PREVIEW_STABILIZATION,
                GroupableFeatures.VIDEO_STABILIZATION,
            ),
            plan.preferredFeatures,
        )
    }

    @Test
    fun create_aFeatureGroupSessionWithoutAMappableQuality_asksOnlyForStabilization() {
        val plan = buildPlan(featureGroupRequest(videoQualityFeature = null))

        assertEquals(
            listOf(
                GroupableFeature.PREVIEW_STABILIZATION,
                GroupableFeatures.VIDEO_STABILIZATION,
            ),
            plan.preferredFeatures,
        )
    }

    @Test
    fun create_aFeatureGroupSessionWithHdr_putsHdrBetweenTheQualityAndStabilization() {
        val plan = buildPlan(featureGroupRequest(hdr = true))

        assertEquals(
            listOf(
                GroupableFeatures.UHD_RECORDING,
                GroupableFeature.HDR_HLG10,
                GroupableFeature.PREVIEW_STABILIZATION,
                GroupableFeatures.VIDEO_STABILIZATION,
            ),
            plan.preferredFeatures,
        )
    }

    @Test
    fun create_aFeatureGroupSessionForHdrAlone_asksForNoStabilization() {
        val plan = buildPlan(featureGroupRequest(stabilization = false, hdr = true))

        assertEquals(
            listOf(GroupableFeatures.UHD_RECORDING, GroupableFeature.HDR_HLG10),
            plan.preferredFeatures,
        )
    }

    @Test
    fun create_aFeatureGroupSessionAtAHighFrameRate_putsItAfterHdrAndBeforeStabilization() {
        val plan = buildPlan(featureGroupRequest(hdr = true, highFrameRate = true))

        assertEquals(
            listOf(
                GroupableFeatures.UHD_RECORDING,
                GroupableFeature.HDR_HLG10,
                GroupableFeature.FPS_60,
                GroupableFeature.PREVIEW_STABILIZATION,
                GroupableFeatures.VIDEO_STABILIZATION,
            ),
            plan.preferredFeatures,
        )
    }

    // CameraX 1.6.0's SessionConfig rejects at construction time any use case that configured a
    // groupable feature through a non-groupable API while a feature group is in use --
    // Recorder.Builder.setQualitySelector() and Preview.Builder.setPreviewStabilizationEnabled()
    // are both such APIs. Constructing the SessionConfig the bind would construct is what proves
    // the plan kept away from them.
    @Test
    fun create_aFeatureGroupSession_constructsASessionConfigWithoutThrowing() {
        val plan = buildPlan(featureGroupRequest())

        val sessionConfig = SessionConfig(
            useCases = plan.useCases(),
            preferredFeatureGroup = plan.preferredFeatures,
        )

        assertEquals(3, sessionConfig.useCases.size)
    }

    @Test
    fun create_aPlainSession_constructsASessionConfigWithoutThrowing() {
        val plan = buildPlan(request(includesVideoCapture = true, includesImageCapture = true))

        val sessionConfig = SessionConfig(useCases = plan.useCases())

        assertEquals(3, sessionConfig.useCases.size)
    }

    @Test
    fun create_aPhotoModeWithAQuickVideo_holdsThePhotoToItsResolutionBesideTheVideo() {
        val plan = buildPlan(
            request(
                quickVideo = QUICK_VIDEO,
                photoResolution = PHOTO_RESOLUTION,
            ),
        )
        val resolutionStrategy = plan.imageCapture?.resolutionSelector?.resolutionStrategy

        assertNotNull(plan.videoCapture)
        assertEquals(PHOTO_RESOLUTION, resolutionStrategy?.boundSize)
        assertEquals(ResolutionStrategy.FALLBACK_RULE_NONE, resolutionStrategy?.fallbackRule)
        assertEquals(3, SessionConfig(useCases = plan.useCases()).useCases.size)
    }

    @Test
    fun create_aQuickVideo_isFramedAsThePhotoIs() {
        val wide = buildPlan(request(quickVideo = QUICK_VIDEO))
        val standard = buildPlan(
            request(
                aspectRatio = AspectRatio.RATIO_4_3,
                quickVideo = QUICK_VIDEO,
            ),
        )

        assertEquals(CameraXAspectRatio.RATIO_16_9, wide.videoCapture?.output?.aspectRatio)
        assertEquals(CameraXAspectRatio.RATIO_4_3, standard.videoCapture?.output?.aspectRatio)
    }

    @Test
    fun createQuickVideoProbeUseCases_holdsThePhotoToItsResolutionBesideTheVideo() {
        val useCases = factory().createQuickVideoProbeUseCases(
            aspectRatio = AspectRatio.RATIO_4_3,
            photo = requireNotNull(request(photoResolution = PHOTO_RESOLUTION).photo),
            videoQuality = VideoQuality.FHD,
        )
        val imageCapture = useCases.filterIsInstance<ImageCapture>().single()

        assertEquals(3, SessionConfig(useCases = useCases).useCases.size)
        assertEquals(
            PHOTO_RESOLUTION,
            imageCapture.resolutionSelector?.resolutionStrategy?.boundSize,
        )
    }

    @Test
    fun createQuickVideoProbeUseCases_withoutAQuality_asksAboutThePhotoAlone() {
        val useCases = factory().createQuickVideoProbeUseCases(
            aspectRatio = AspectRatio.RATIO_4_3,
            photo = requireNotNull(request(photoResolution = PHOTO_RESOLUTION).photo),
            videoQuality = null,
        )

        assertEquals(2, SessionConfig(useCases = useCases).useCases.size)
    }

    private fun factory(): CameraSessionPlanFactory {
        return CameraSessionPlanFactoryImpl(CameraXConstantsMapperImpl())
    }

    private fun buildPlan(request: CameraBindRequest): CameraSessionPlan {
        return factory().create(request)
    }

    private fun CameraSessionPlan.useCases(): List<UseCase> {
        return listOfNotNull(videoCapture, imageCapture, preview)
    }

    private fun featureGroupRequest(
        videoQualityFeature: GroupableFeature? = GroupableFeatures.UHD_RECORDING,
        stabilization: Boolean = true,
        hdr: Boolean = false,
        highFrameRate: Boolean = false,
    ): CameraBindRequest {
        return request(
            includesVideoCapture = true,
            includesImageCapture = true,
            featureGroup = FeatureGroupRequest.Requested(
                videoQualityFeature = videoQualityFeature,
                stabilization = stabilization,
                hdr = hdr,
                highFrameRate = highFrameRate,
            ),
        )
    }

    private fun request(
        aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
        includesVideoCapture: Boolean = false,
        includesImageCapture: Boolean = true,
        flashMode: FlashMode = FlashMode.OFF,
        imageCaptureTargetRotation: Int = 0,
        captureMode: CaptureMode = CaptureMode.SPEED,
        ultraHdr: Boolean = false,
        featureGroup: FeatureGroupRequest = FeatureGroupRequest.Unused,
        quickVideo: QuickVideoBindSettings? = null,
        photoResolution: Size? = null,
    ): CameraBindRequest {
        return CameraBindRequest(
            aspectRatio = aspectRatio,
            previewTargetRotation = 0,
            photo = PhotoBindRequest(
                settings = PhotoBindSettings(
                    flashMode = flashMode,
                    quality = JpegQuality(percent = 90),
                    captureMode = captureMode,
                    selectHighestResolution = false,
                    ultraHdr = ultraHdr,
                ),
                ultraHdr = ultraHdr,
                resolution = photoResolution,
                targetRotation = imageCaptureTargetRotation,
            ).takeIf { includesImageCapture },
            video = VideoBindSettings(
                quality = VideoQuality.UHD,
                frameRate = VideoFrameRate.FPS_30,
                stabilization = false,
                hdr = false,
                mirrorOnFrontCamera = false,
            ).takeIf { includesVideoCapture },
            quickVideo = quickVideo,
            featureGroup = featureGroup,
        )
    }

    private companion object {
        val PHOTO_RESOLUTION = Size(4000, 3000)

        val QUICK_VIDEO = QuickVideoBindSettings(
            quality = VideoQuality.FHD,
            mirrorOnFrontCamera = false,
        )
    }
}
