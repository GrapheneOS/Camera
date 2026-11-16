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

    private val cameraInfo = mockk<CameraInfo>()

    private val photoResolutionSupport = mockk<PhotoResolutionSupport> {
        every { outputResolutions(any(), any(), any(), any()) } returns listOf(LARGE, SMALL)
    }

    private val videoQualitySupport = mockk<VideoQualitySupport> {
        every { supported(any()) } returns listOf(
            VideoQuality.UHD,
            VideoQuality.FHD,
            VideoQuality.HD,
        )
    }

    private var asked: Pair<Size?, VideoQuality?>? = null

    private val cameraSessionPlanFactory = mockk<CameraSessionPlanFactory> {
        every { createQuickVideoProbeUseCases(any(), any(), any()) } answers {
            asked = arg<PhotoBindRequest>(1).resolution to arg<VideoQuality?>(2)
            listOf(Preview.Builder().build())
        }
    }

    @Test
    fun aVideoThatFits_isBoundBesideTheLargestPhoto() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)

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
                photoResolution = LARGE,
            ),
            createProbe().binding(settings = settings(asked = VideoQuality.UHD)),
        )
    }

    @Test
    fun aResolutionCameraXDoesNotBindAlone_isNotTheOneKept() {
        cameraBinds(SMALL to null, SMALL to VideoQuality.FHD)

        val binding = createProbe().binding(settings = settings(asked = VideoQuality.FHD))

        assertEquals(SMALL, binding?.photoResolution)
    }

    @Test
    fun noRoomForTheVideoBesideTheWholePhoto_offersNoVideo() {
        cameraBinds(LARGE to null, SMALL to VideoQuality.FHD)

        assertNull(createProbe().binding(settings = settings(asked = VideoQuality.FHD)))
    }

    @Test
    fun noPhotoResolutionOfTheAspectRatio_offersNoVideo() {
        every { photoResolutionSupport.outputResolutions(any(), any(), any(), any()) } returns
            emptyList()

        assertNull(createProbe().binding(settings = settings(asked = VideoQuality.FHD)))
    }

    @Test
    fun aLowerAskedQuality_isKept() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.HD)

        val binding = createProbe().binding(settings = settings(asked = VideoQuality.HD))

        assertEquals(VideoQuality.HD, binding?.settings?.quality)
    }

    @Test
    fun aQualityTheCameraDoesNotRecordAt_stepsDownToTheNextOne() {
        every { videoQualitySupport.supported(any()) } returns listOf(VideoQuality.HD)
        cameraBinds(LARGE to null, LARGE to VideoQuality.HD)

        val binding = createProbe().binding(settings = settings(asked = VideoQuality.FHD))

        assertEquals(VideoQuality.HD, binding?.settings?.quality)
    }

    @Test
    fun noQualityAtOrBelowTheAskedOne_offersNoVideo() {
        every { videoQualitySupport.supported(any()) } returns listOf(VideoQuality.UHD)
        cameraBinds(LARGE to null, LARGE to VideoQuality.UHD)

        assertNull(createProbe().binding(settings = settings(asked = VideoQuality.FHD)))
    }

    @Test
    fun zeroShutterLag_offersNoVideoWithoutAsking() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)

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
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)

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
    fun ultraHdrAndTheHighResolutions_chooseAmongTheirOwnResolutions() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)

        createProbe().binding(
            settings = settings(
                asked = VideoQuality.FHD,
                selectHighestResolution = true,
                ultraHdr = true,
            ),
            features = LensFeatures(isUltraHdrSupported = true),
        )

        verify(exactly = 1) {
            photoResolutionSupport.outputResolutions(
                cameraInfo = cameraInfo,
                aspectRatio = AspectRatio.RATIO_4_3,
                ultraHdr = true,
                highResolution = true,
            )
        }
    }

    @Test
    fun theVideo_isAskedAboutWithThePhotoHeldToItsResolution() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)
        val settings = settings(asked = VideoQuality.FHD)

        createProbe().binding(settings = settings)

        verify(exactly = 1) {
            cameraSessionPlanFactory.createQuickVideoProbeUseCases(
                aspectRatio = AspectRatio.RATIO_4_3,
                photo = PhotoBindRequest(
                    settings = requireNotNull(settings.photo),
                    ultraHdr = false,
                    resolution = LARGE,
                    targetRotation = Surface.ROTATION_0,
                ),
                videoQuality = VideoQuality.FHD,
            )
        }
    }

    @Test
    fun theAnswer_isAskedOnce() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)
        val probe = createProbe()
        val settings = settings(asked = VideoQuality.FHD)

        probe.binding(settings = settings)
        probe.binding(settings = settings)

        verify(exactly = 2) { cameraInfo.isSessionConfigSupported(any()) }
    }

    @Test
    fun aRejectedBinding_isNotOfferedAgain() {
        cameraBinds(LARGE to null, LARGE to VideoQuality.FHD)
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

    private fun cameraBinds(vararg combinations: Pair<Size, VideoQuality?>) {
        every { cameraInfo.isSessionConfigSupported(any()) } answers { asked in combinations }
    }

    private fun QuickVideoSupportProbe.binding(
        settings: CameraBindSettings,
        features: LensFeatures = LensFeatures(),
    ): QuickVideoBinding? {
        return binding(
            cameraInfo = cameraInfo,
            lensFacing = LensFacing.BACK,
            extensionMode = null,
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
            photoResolutionSupport = photoResolutionSupport,
            videoQualitySupport = videoQualitySupport,
            cameraSessionPlanFactory = cameraSessionPlanFactory,
            cameraProbeCache = CameraProbeCacheImpl(),
        )
    }

    private companion object {
        val LARGE = Size(4000, 3000)
        val SMALL = Size(2000, 1500)
    }
}
