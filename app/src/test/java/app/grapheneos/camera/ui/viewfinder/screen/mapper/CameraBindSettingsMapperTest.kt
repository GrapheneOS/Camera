package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.PhotoBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBindSettings
import app.grapheneos.camera.data.camera.model.VideoBindSettings
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.JpegQuality
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.core.model.VideoQuality
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.ModeSettings
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderBindTarget
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CameraBindSettingsMapperTest {

    private val mapper: CameraBindSettingsMapper = CameraBindSettingsMapperImpl()

    @Test
    fun photoMode_carriesWhatWasStoredAndWhereTheLensWasTurned() {
        val state = ViewfinderState(
            mode = CameraMode.CAMERA,
            requiresVideoModeOnly = false,
            settings = CameraSettings(
                aspectRatio = AspectRatio.RATIO_16_9,
                photoQuality = PHOTO_QUALITY,
                captureMode = CaptureMode.QUALITY,
                enableEis = true,
                selectHighestResolution = true,
                ultraHdr = true,
                keepSelfiesAsSeen = true,
            ),
            modeSettings = ModeSettings(
                videoQuality = VideoQuality.UHD,
                videoFrameRate = VideoFrameRate.FPS_60,
            ),
            quickVideoQuality = VideoQuality.FHD,
            flashMode = FlashMode.AUTO,
        )

        val settings = mapper.map(
            state = state,
            target = ViewfinderBindTarget(qrLensFacing = null),
        )

        assertEquals(
            CameraBindSettings(
                mode = CameraMode.CAMERA,
                aspectRatio = AspectRatio.RATIO_16_9,
                photo = PhotoBindSettings(
                    flashMode = FlashMode.AUTO,
                    quality = JpegQuality(percent = PHOTO_QUALITY),
                    captureMode = CaptureMode.QUALITY,
                    selectHighestResolution = true,
                    ultraHdr = true,
                ),
                video = null,
                quickVideo = QuickVideoBindSettings(
                    quality = VideoQuality.FHD,
                    mirrorOnFrontCamera = true,
                ),
                qr = null,
            ),
            settings,
        )
    }

    @Test
    fun quickVideo_isOnlyOfferedInThePhotoMode() {
        val photo = ViewfinderState(mode = CameraMode.CAMERA, requiresVideoModeOnly = false)
        val target = ViewfinderBindTarget(qrLensFacing = LensFacing.BACK)

        val quickVideos = listOf(
            photo,
            photo.copy(isCaptureSession = true),
            photo.copy(mode = CameraMode.VIDEO),
            photo.copy(mode = CameraMode.QR_SCAN),
            photo.copy(mode = CameraMode.NIGHT),
        ).map { state -> mapper.map(state = state, target = target).quickVideo }

        assertNotNull(quickVideos[0])
        assertEquals(listOf(null, null, null, null), quickVideos.drop(1))
    }

    @Test
    fun videoMode_bindsTheVideoSettingsAndPlainSnapshots() {
        val state = ViewfinderState(
            mode = CameraMode.VIDEO,
            requiresVideoModeOnly = false,
            settings = CameraSettings(
                enableEis = true,
                hdrVideo = true,
                ultraHdr = true,
                keepSelfiesAsSeen = true,
            ),
            modeSettings = ModeSettings(
                videoQuality = VideoQuality.UHD,
                videoFrameRate = VideoFrameRate.FPS_60,
            ),
        )

        val settings = mapper.map(
            state = state,
            target = ViewfinderBindTarget(qrLensFacing = null),
        )

        assertEquals(
            VideoBindSettings(
                quality = VideoQuality.UHD,
                frameRate = VideoFrameRate.FPS_60,
                stabilization = true,
                hdr = true,
                mirrorOnFrontCamera = true,
            ),
            settings.video,
        )
        assertEquals(false, settings.photo?.ultraHdr)
        assertNull(settings.qr)
    }

    @Test
    fun qrMode_bindsFourByThreeOnTheLensTheTargetChose() {
        val state = ViewfinderState(
            mode = CameraMode.QR_SCAN,
            requiresVideoModeOnly = false,
            settings = CameraSettings(aspectRatio = AspectRatio.RATIO_16_9),
        )

        val settings = mapper.map(
            state = state,
            target = ViewfinderBindTarget(qrLensFacing = LensFacing.FRONT),
        )

        assertEquals(LensFacing.FRONT, settings.qr?.lensFacing)
        assertEquals(AspectRatio.RATIO_4_3, settings.aspectRatio)
        assertNull(settings.photo)
        assertNull(settings.video)
    }

    @Test
    fun videoOnlyEntryPoint_bindsVideoWithoutSnapshots() {
        val state = ViewfinderState(
            mode = CameraMode.VIDEO,
            requiresVideoModeOnly = true,
        )

        val settings = mapper.map(
            state = state,
            target = ViewfinderBindTarget(qrLensFacing = null),
        )

        assertEquals(CameraMode.VIDEO, settings.mode)
        assertNotNull(settings.video)
        assertNull(settings.photo)
        assertNull(settings.qr)
        assertEquals(AspectRatio.RATIO_16_9, settings.aspectRatio)
    }

    private companion object {
        const val PHOTO_QUALITY = 87
    }
}
