package app.grapheneos.camera.data.camera.session

import android.util.Size
import android.view.Surface
import androidx.camera.core.CameraInfo
import androidx.camera.core.Preview
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.LensFeatures
import app.grapheneos.camera.data.camera.model.PhotoBindRequest
import app.grapheneos.camera.data.camera.model.PhotoBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBinding
import app.grapheneos.camera.data.camera.model.QuickVideoProbeKey
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.JpegQuality
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.VideoQuality
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QuickVideoSupportProbeTest {

    private val cameraInfo = mockk<CameraInfo> {
        every { isSessionConfigSupported(any()) } returns false
    }

    private val featureCombinationSupport = mockk<FeatureCombinationSupport> {
        every { canVerify(any()) } returns true
        every { guaranteesFullPhotoBesideVideo(any()) } returns true
    }

    private val photoResolutionSupport = mockk<PhotoResolutionSupport> {
        every { largestOutputResolution(any(), any(), any(), any()) } returns PHOTO_RESOLUTION
    }

    private val videoQualitySupport = mockk<VideoQualitySupport> {
        every { supported(any()) } returns listOf(
            VideoQuality.UHD,
            VideoQuality.FHD,
            VideoQuality.HD,
        )
    }

    private val cameraSessionPlanFactory = mockk<CameraSessionPlanFactory> {
        every { createQuickVideoProbeUseCases(any(), any(), any()) } answers {
            listOf(Preview.Builder().build())
        }
    }

    @Test
    fun aGuaranteedCamera_bindsAFullHdVideoBesideTheLargestPhotoWithoutAsking() {
        val binding = createProbe().binding(settings = settings(asked = VideoQuality.UHD))

        assertEquals(
            QuickVideoBinding(
                probeKey = QuickVideoProbeKey(
                    lensFacing = LensFacing.BACK,
                    extensionMode = null,
                    videoQuality = VideoQuality.FHD,
                    aspectRatio = AspectRatio.RATIO_4_3,
                    captureMode = CaptureMode.SPEED,
                    selectHighestResolution = false,
                    ultraHdr = false,
                ),
                settings = QuickVideoBindSettings(
                    quality = VideoQuality.FHD,
                    mirrorOnFrontCamera = true,
                ),
                photoResolution = PHOTO_RESOLUTION,
            ),
            binding,
        )
        verify(exactly = 0) { cameraInfo.isSessionConfigSupported(any()) }
    }

    @Test
    fun aLowerAskedQuality_isKept() {
        val binding = createProbe().binding(settings = settings(asked = VideoQuality.HD))

        assertEquals(VideoQuality.HD, binding?.settings?.quality)
    }

    @Test
    fun aQualityTheCameraDoesNotRecordAt_stepsDownToTheNextOne() {
        every { videoQualitySupport.supported(any()) } returns listOf(VideoQuality.HD)

        val binding = createProbe().binding(settings = settings(asked = VideoQuality.FHD))

        assertEquals(VideoQuality.HD, binding?.settings?.quality)
    }

    @Test
    fun noQualityAtOrBelowTheAskedOne_offersNoVideo() {
        every { videoQualitySupport.supported(any()) } returns listOf(VideoQuality.UHD)

        assertNull(createProbe().binding(settings = settings(asked = VideoQuality.FHD)))
    }

    @Test
    fun noPhotoResolutionOfTheAspectRatio_offersNoVideo() {
        every {
            photoResolutionSupport.largestOutputResolution(any(), any(), any(), any())
        } returns null

        assertNull(createProbe().binding(settings = settings(asked = VideoQuality.FHD)))
    }

    @Test
    fun zeroShutterLag_offersNoVideoWithoutAsking() {
        val binding = createProbe().binding(
            settings = settings(
                asked = VideoQuality.FHD,
                captureMode = CaptureMode.ZERO_SHUTTER_LAG,
            ),
            features = LensFeatures(isZslSupported = true),
        )

        assertNull(binding)
        verify(exactly = 0) { cameraInfo.isSessionConfigSupported(any()) }
    }

    @Test
    fun zeroShutterLagTheCameraCannotDo_costsThePhotoNothing() {
        val binding = createProbe().binding(
            settings = settings(
                asked = VideoQuality.FHD,
                captureMode = CaptureMode.ZERO_SHUTTER_LAG,
            ),
            features = LensFeatures(isZslSupported = false),
        )

        assertEquals(VideoQuality.FHD, binding?.settings?.quality)
    }

    @Test
    fun aCameraWithoutTheGuarantee_isAskedOnce() {
        every { featureCombinationSupport.guaranteesFullPhotoBesideVideo(any()) } returns false
        every { cameraInfo.isSessionConfigSupported(any()) } returns true

        val probe = createProbe()
        val settings = settings(asked = VideoQuality.FHD)
        probe.binding(settings = settings)

        val binding = probe.binding(settings = settings)
        assertEquals(VideoQuality.FHD, binding?.settings?.quality)
        verify(exactly = 1) { cameraInfo.isSessionConfigSupported(any()) }
        verify(exactly = 1) {
            cameraSessionPlanFactory.createQuickVideoProbeUseCases(
                aspectRatio = AspectRatio.RATIO_4_3,
                photo = PhotoBindRequest(
                    settings = requireNotNull(settings.photo),
                    ultraHdr = false,
                    resolution = PHOTO_RESOLUTION,
                    targetRotation = Surface.ROTATION_0,
                ),
                videoQuality = VideoQuality.FHD,
            )
        }
    }

    @Test
    fun aCameraWithoutTheGuaranteeThatSaysNo_offersNoVideo() {
        every { featureCombinationSupport.guaranteesFullPhotoBesideVideo(any()) } returns false

        assertNull(createProbe().binding(settings = settings(asked = VideoQuality.FHD)))
    }

    @Test
    fun aCameraThatCannotAnswer_isNotAskedAndOffersNoVideo() {
        every { featureCombinationSupport.canVerify(any()) } returns false
        every { featureCombinationSupport.guaranteesFullPhotoBesideVideo(any()) } returns false
        every { cameraInfo.isSessionConfigSupported(any()) } returns true

        val binding = createProbe().binding(settings = settings(asked = VideoQuality.FHD))

        assertNull(binding)
        verify(exactly = 0) { cameraInfo.isSessionConfigSupported(any()) }
    }

    @Test
    fun ultraHdr_theHighResolutionsAndExtensions_areAskedAboutDespiteTheGuarantee() {
        every { cameraInfo.isSessionConfigSupported(any()) } returns true
        val probe = createProbe()

        probe.binding(
            settings = settings(asked = VideoQuality.FHD, ultraHdr = true),
            features = LensFeatures(isUltraHdrSupported = true),
        )
        probe.binding(settings = settings(asked = VideoQuality.FHD, selectHighestResolution = true))
        probe.binding(
            settings = settings(asked = VideoQuality.FHD),
            extensionMode = ExtensionMode.NIGHT,
        )

        verify(exactly = 3) { cameraInfo.isSessionConfigSupported(any()) }
    }

    @Test
    fun aRejectedBinding_isNotOfferedAgain() {
        val probe = createProbe()
        val settings = settings(asked = VideoQuality.FHD)

        probe.reject(requireNotNull(probe.binding(settings = settings)))

        assertNull(probe.binding(settings = settings))
    }

    @Test
    fun aModeWithoutAQuickVideo_isNotAskedAbout() {
        val settings = settings(asked = VideoQuality.FHD).copy(quickVideo = null)

        assertNull(createProbe().binding(settings = settings))
    }

    private fun QuickVideoSupportProbe.binding(
        settings: CameraBindSettings,
        features: LensFeatures = LensFeatures(),
        extensionMode: ExtensionMode? = null,
    ): QuickVideoBinding? {
        return binding(
            cameraInfo = cameraInfo,
            lensFacing = LensFacing.BACK,
            extensionMode = extensionMode,
            settings = settings,
            features = features,
        )
    }

    private fun settings(
        asked: VideoQuality,
        captureMode: CaptureMode = CaptureMode.SPEED,
        selectHighestResolution: Boolean = false,
        ultraHdr: Boolean = false,
    ): CameraBindSettings {
        return CameraBindSettings(
            mode = CameraMode.CAMERA,
            aspectRatio = AspectRatio.RATIO_4_3,
            photo = PhotoBindSettings(
                flashMode = FlashMode.OFF,
                quality = JpegQuality(percent = 90),
                captureMode = captureMode,
                selectHighestResolution = selectHighestResolution,
                ultraHdr = ultraHdr,
            ),
            video = null,
            quickVideo = QuickVideoBindSettings(
                quality = asked,
                mirrorOnFrontCamera = true,
            ),
            qr = null,
        )
    }

    private fun createProbe(): QuickVideoSupportProbe {
        return QuickVideoSupportProbeImpl(
            featureCombinationSupport = featureCombinationSupport,
            photoResolutionSupport = photoResolutionSupport,
            videoQualitySupport = videoQualitySupport,
            cameraSessionPlanFactory = cameraSessionPlanFactory,
            cameraProbeCache = CameraProbeCacheImpl(),
        )
    }

    private companion object {
        val PHOTO_RESOLUTION = Size(4000, 3000)
    }
}
