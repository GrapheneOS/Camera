package app.grapheneos.camera.data.camera.session

import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.SessionConfig
import androidx.camera.core.UseCase
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.VideoCapture
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.MutableLiveData
import app.grapheneos.camera.data.camera.mapper.CameraFlashMapperImpl
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapperImpl
import app.grapheneos.camera.data.camera.model.CameraBindRequest
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.CameraExposure
import app.grapheneos.camera.data.camera.model.CameraSessionPlan
import app.grapheneos.camera.data.camera.model.FeatureGroupRequest
import app.grapheneos.camera.data.camera.model.LensFeatures
import app.grapheneos.camera.data.camera.model.PhotoBindSettings
import app.grapheneos.camera.data.camera.model.PreviewTarget
import app.grapheneos.camera.data.camera.model.QrBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBinding
import app.grapheneos.camera.data.camera.model.QuickVideoProbeKey
import app.grapheneos.camera.data.camera.model.VideoBindSettings
import app.grapheneos.camera.data.camera.model.VideoFeatureGroup
import app.grapheneos.camera.data.camera.repository.CameraProviderSource
import app.grapheneos.camera.data.camera.session.ZoomControl.Restoration
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.JpegQuality
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.core.model.VideoQuality
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyOrder
import io.mockk.verifySequence
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CameraSessionTest {

    private val lifecycleOwner = TestLifecycleOwner()

    private val zoomStates = MutableLiveData<ZoomState>(mockk(relaxed = true))

    private val cameraControl = mockk<CameraControl>(relaxed = true)
    private val focusControl = mockk<FocusControl>(relaxed = true)
    private val zoomControl = mockk<ZoomControl>(relaxed = true)
    private val exposure = MutableStateFlow<CameraExposure?>(
        CameraExposure(
            compensationIndex = 0,
            compensationRange = -12..12,
            compensationStep = 1f / 6f,
            isCompensationSupported = true,
        ),
    )
    private val exposureControl = mockk<ExposureControl>(relaxed = true) {
        every { exposure } returns this@CameraSessionTest.exposure
    }

    private val sceneLightControl = mockk<SceneLightControl>(relaxed = true)
    private val lowLightBoostSupport = mockk<LowLightBoostSupport>(relaxed = true)
    private val torchControl = mockk<TorchControl>(relaxed = true)

    private val cameraInfo = mockk<CameraInfo>(relaxed = true) {
        every { zoomState } returns zoomStates
        every { hasFlashUnit() } returns true
    }

    private val camera = mockk<Camera>(relaxed = true) {
        every { cameraControl } returns this@CameraSessionTest.cameraControl
        every { cameraInfo } returns this@CameraSessionTest.cameraInfo
    }

    private val provider = mockk<ProcessCameraProvider>(relaxed = true) {
        every { hasCamera(any()) } returns true
        every {
            bindToLifecycle(any<LifecycleOwner>(), any<CameraSelector>(), any<SessionConfig>())
        } returns camera
    }

    private val cameraProviderSource = mockk<CameraProviderSource> {
        every { acquireProvider(any()) } answers {
            firstArg<(ProcessCameraProvider?) -> Unit>().invoke(provider)
        }
        every { acquireExtensionsManager(any(), any()) } just runs
    }

    private val cameraFeatureSupport = mockk<CameraFeatureSupport> {
        every { features(any()) } returns LensFeatures()
    }

    private val featureGroupRequestResolver = mockk<FeatureGroupRequestResolver> {
        every {
            resolve(any(), any(), any(), any(), any())
        } returns VideoFeatureGroup(request = FeatureGroupRequest.Unused)
    }

    private val quickVideoSupportProbe = mockk<QuickVideoSupportProbe>(relaxed = true) {
        every { binding(any(), any(), any(), any(), any()) } returns null
    }

    private val cameraSessionPlanFactory = mockk<CameraSessionPlanFactory> {
        every { create(any()) } answers {
            val request = firstArg<CameraBindRequest>()

            CameraSessionPlan(
                videoCapture = when {
                    request.video != null || request.quickVideo != null -> mockk(relaxed = true)
                    else -> null
                },
                imageCapture = request.photo?.let { mockk<ImageCapture>(relaxed = true) },
                preview = mockk(relaxed = true),
                preferredFeatures = emptyList(),
            )
        }
        every { createQrAnalysis() } answers { mockk(relaxed = true) }
    }

    @Test
    fun bind_inQrMode_refocusesTheScanAreaEveryTwoSecondsWhileResumed() {
        runTest {
            boundSession(QR_SETTINGS)

            advanceTimeBy(2.seconds - 1.milliseconds)
            verify(exactly = 0) { cameraControl.startFocusAndMetering(any()) }

            advanceTimeBy(1.milliseconds)
            runCurrent()
            verify(exactly = 1) { cameraControl.startFocusAndMetering(any()) }

            advanceTimeBy(2.seconds)
            runCurrent()
            verify(exactly = 2) { cameraControl.startFocusAndMetering(any()) }
        }
    }

    @Test
    fun bind_inQrMode_stopsRefocusingOnceThePreviewIsNoLongerResumed() {
        runTest {
            boundSession(QR_SETTINGS)

            advanceTimeBy(2.seconds)
            runCurrent()
            lifecycleOwner.registry.currentState = Lifecycle.State.STARTED
            advanceTimeBy(2.seconds)
            runCurrent()
            lifecycleOwner.registry.currentState = Lifecycle.State.RESUMED
            advanceTimeBy(10.seconds)
            runCurrent()

            verify(exactly = 1) { cameraControl.startFocusAndMetering(any()) }
        }
    }

    @Test
    fun bind_again_restartsTheQrRefocusInterval() {
        runTest {
            val session = boundSession(QR_SETTINGS)

            advanceTimeBy(1.5.seconds)
            session.bind(QR_SETTINGS)
            advanceTimeBy(1.seconds)
            runCurrent()
            verify(exactly = 0) { cameraControl.startFocusAndMetering(any()) }

            advanceTimeBy(1.seconds)
            runCurrent()
            verify(exactly = 1) { cameraControl.startFocusAndMetering(any()) }
        }
    }

    @Test
    fun bind_toAPhotoMode_doesNotRefocusTheQrScanArea() {
        runTest {
            boundSession(PHOTO_SETTINGS)

            advanceTimeBy(10.seconds)
            runCurrent()

            verify(exactly = 0) { cameraControl.startFocusAndMetering(any()) }
        }
    }

    @Test
    fun previewGoingAway_stopsTheQrRefocus() {
        runTest {
            val session = boundSession(QR_SETTINGS)

            session.setPreviewTarget(null)
            advanceTimeBy(10.seconds)
            runCurrent()

            verify(exactly = 0) { cameraControl.startFocusAndMetering(any()) }
        }
    }

    @Test
    fun bind_attachesTheControlsToTheBoundCamera() {
        runTest {
            boundSession(PHOTO_SETTINGS)

            verify(exactly = 1) {
                focusControl.attach(control = cameraControl, meteringPointFactory = any())
            }
            verify(exactly = 1) {
                zoomControl.attach(
                    camera = camera,
                    lensFacing = LensFacing.BACK,
                    restoration = Restoration.BEFORE_PREVIEW,
                )
            }
            verify(exactly = 1) { torchControl.attach(camera) }
        }
    }

    @Test
    fun initialize_withTheProviderReady_callsBackAtOnce() {
        runTest {
            val session = boundSession(PHOTO_SETTINGS)
            var isReady = false

            session.initialize(
                extensionMode = null,
                onReady = { isReady = true },
                onUnavailable = {},
            )

            assertTrue(isReady)
            verify(exactly = 1) { cameraProviderSource.acquireProvider(any()) }
        }
    }

    @Test
    fun initialize_withoutAProvider_saysSoInsteadOfCallingBack() {
        runTest {
            every { cameraProviderSource.acquireProvider(any()) } answers {
                firstArg<(ProcessCameraProvider?) -> Unit>().invoke(null)
            }
            var isReady = false
            var isUnavailable = false

            createSession().initialize(
                extensionMode = null,
                onReady = { isReady = true },
                onUnavailable = { isUnavailable = true },
            )

            assertFalse(isReady)
            assertTrue(isUnavailable)
        }
    }

    @Test
    fun isBound_onceAnotherScreenBindsTheCamera_isFalse() {
        runTest {
            stubBoundUseCases()
            val first = boundSession(PHOTO_SETTINGS)
            assertTrue(first.isBound)

            boundSession(PHOTO_SETTINGS)

            assertFalse(first.isBound)
        }
    }

    @Test
    fun unbind_detachesTheControls() {
        runTest {
            val session = boundSession(PHOTO_SETTINGS)
            clearMocks(focusControl, zoomControl, torchControl, answers = false)

            session.unbind()

            verify(exactly = 1) { focusControl.detach() }
            verify(exactly = 1) { zoomControl.detach() }
            verify(exactly = 1) { torchControl.detach() }
        }
    }

    @Test
    fun previewGoingAway_detachesTheControls() {
        runTest {
            val session = boundSession(PHOTO_SETTINGS)
            clearMocks(focusControl, zoomControl, torchControl, answers = false)

            session.setPreviewTarget(null)

            verify(exactly = 1) { focusControl.detach() }
            verify(exactly = 1) { zoomControl.detach() }
            verify(exactly = 1) { torchControl.detach() }
        }
    }

    @Test
    fun photoExposure_keepsTheSelectedFlashMode() {
        runTest {
            val session = boundSession(PHOTO_SETTINGS)
            val imageCapture = mockk<ImageCapture>(relaxed = true)
            session.imageCapture = imageCapture
            session.setFlashMode(flashMode = FlashMode.AUTO, slot = PHOTO_SLOT)

            exposure.value = exposure.value?.copy(compensationIndex = 3)
            runCurrent()
            session.setFlashMode(flashMode = FlashMode.ON, slot = PHOTO_SLOT)
            exposure.value = exposure.value?.copy(compensationIndex = -3)
            runCurrent()
            exposure.value = exposure.value?.copy(compensationIndex = 0)
            runCurrent()

            verifySequence {
                imageCapture.flashMode = ImageCapture.FLASH_MODE_AUTO
                imageCapture.flashMode = ImageCapture.FLASH_MODE_ON
            }
        }
    }

    @Test
    fun lowLightBoost_staysSelectedDuringCompensationUntilTurnedOff() {
        runTest {
            every {
                lowLightBoostSupport.isSupported(cameraInfo = cameraInfo, extensionMode = null)
            } returns true
            val session = boundSession(PHOTO_SETTINGS)
            runCurrent()
            clearMocks(sceneLightControl, answers = false)

            session.setFlashMode(flashMode = FlashMode.LOW_LIGHT_BOOST, slot = PHOTO_SLOT)
            verify { sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST) }

            exposure.value = exposure.value?.copy(compensationIndex = 3)
            runCurrent()

            verify(exactly = 0) { sceneLightControl.setFlashMode(FlashMode.OFF) }

            session.setFlashMode(flashMode = FlashMode.OFF, slot = PHOTO_SLOT)

            verify(exactly = 1) { sceneLightControl.setFlashMode(FlashMode.OFF) }
        }
    }

    @Test
    fun videoLight_staysSelectedDuringCompensation() {
        runTest {
            val session = boundSession(VIDEO_SETTINGS)
            runCurrent()
            clearMocks(sceneLightControl, answers = false)

            session.setFlashMode(flashMode = FlashMode.ON, slot = VIDEO_SLOT)
            exposure.value = exposure.value?.copy(compensationIndex = 3)
            runCurrent()

            verify(atLeast = 1) { sceneLightControl.setFlashMode(FlashMode.ON) }
            verify(exactly = 0) { sceneLightControl.setFlashMode(FlashMode.OFF) }
        }
    }

    @Test
    fun aFlashModeOfAnotherSlot_waitsForItsBind() {
        runTest {
            val session = boundSession(VIDEO_SETTINGS)
            runCurrent()
            clearMocks(sceneLightControl, answers = false)

            session.setFlashMode(flashMode = FlashMode.ON, slot = PHOTO_SLOT)
            verify(exactly = 0) { sceneLightControl.setFlashMode(any()) }

            session.bind(PHOTO_SETTINGS)
            runCurrent()

            verify { sceneLightControl.setFlashMode(FlashMode.ON) }
        }
    }

    @Test
    fun bind_attachesTheSceneLightToTheBoundCamera() {
        runTest {
            val session = boundSession(VIDEO_SETTINGS)

            session.setFlashMode(flashMode = FlashMode.ON, slot = VIDEO_SLOT)

            verifyOrder {
                sceneLightControl.attach(
                    control = cameraControl,
                    boundCamera = match { boundCamera ->
                        boundCamera.mode.category == CameraModeCategory.VIDEO
                    },
                )
                sceneLightControl.setFlashMode(FlashMode.ON)
            }
        }
    }

    @Test
    fun unbind_detachesTheSceneLight() {
        runTest {
            val session = boundSession(VIDEO_SETTINGS)

            session.unbind()

            verifyOrder {
                sceneLightControl.attach(control = cameraControl, boundCamera = any())
                sceneLightControl.detach()
            }
        }
    }

    @Test
    fun rebind_detachesTheSceneLightBeforeAttachingItAgain() {
        runTest {
            val session = boundSession(VIDEO_SETTINGS)

            session.bind(VIDEO_SETTINGS)

            verifyOrder {
                sceneLightControl.attach(control = cameraControl, boundCamera = any())
                sceneLightControl.detach()
                sceneLightControl.attach(control = cameraControl, boundCamera = any())
            }
        }
    }

    @Test
    fun bind_photoWithQuickVideo_bindsBothCaptureUseCases() {
        runTest {
            stubQuickVideoSupport()

            boundSession(PHOTO_WITH_QUICK_VIDEO_SETTINGS)

            verify(exactly = 1) {
                provider.bindToLifecycle(
                    any<LifecycleOwner>(),
                    any<CameraSelector>(),
                    match<SessionConfig> { config ->
                        config.useCases.any { it is ImageCapture } &&
                            config.useCases.any { it is VideoCapture<*> }
                    },
                )
            }
        }
    }

    @Test
    fun bind_quickVideoRejected_retriesWithPhotoOnly() {
        runTest {
            stubQuickVideoSupport()
            var rejectedVideoBind = false
            every {
                provider.bindToLifecycle(
                    any<LifecycleOwner>(),
                    any<CameraSelector>(),
                    match<SessionConfig> { config ->
                        config.useCases.any { it is VideoCapture<*> }
                    },
                )
            } answers {
                assertFalse("The retry still included VideoCapture", rejectedVideoBind)
                rejectedVideoBind = true
                throw IllegalArgumentException("no room for the video")
            }

            val session = boundSession(PHOTO_WITH_QUICK_VIDEO_SETTINGS)

            val requests = mutableListOf<CameraBindRequest>()
            verify(exactly = 2) { cameraSessionPlanFactory.create(capture(requests)) }

            assertNotNull(session.imageCapture)
            assertNull(session.videoCapture)
            assertEquals(QUICK_VIDEO.settings, requests.first().quickVideo)
            assertNull(requests.last().quickVideo)
            verify(exactly = 1) { quickVideoSupportProbe.reject(QUICK_VIDEO) }
        }
    }

    @Test
    fun bind_toAPhotoModeAfterTheVideoMode_forgetsTheVideoCapture() {
        runTest {
            val session = boundSession(VIDEO_SETTINGS)

            session.bind(PHOTO_SETTINGS)

            assertNull(session.videoCapture)
        }
    }

    private fun stubQuickVideoSupport() {
        every {
            quickVideoSupportProbe.binding(
                cameraInfo = any(),
                lensFacing = any(),
                extensionMode = any(),
                settings = match { it.quickVideo != null },
                features = any(),
            )
        } returns QUICK_VIDEO
    }

    private fun TestScope.boundSession(settings: CameraBindSettings): CameraSessionImpl {
        val session = createSession()

        lifecycleOwner.registry.currentState = Lifecycle.State.RESUMED
        session.setPreviewTarget(
            PreviewTarget(
                lifecycleOwner = lifecycleOwner,
                surfaceProvider = mockk(relaxed = true),
                meteringPointFactory = mockk(relaxed = true),
            ),
        )
        session.initialize(
            extensionMode = null,
            onReady = {},
            onUnavailable = {},
        )
        session.bind(settings)

        return session
    }

    private fun TestScope.createSession(): CameraSessionImpl {
        return CameraSessionImpl(
            cameraProviderSource = cameraProviderSource,
            cameraExtensions = mockk(relaxed = true),
            cameraFeatureSupport = cameraFeatureSupport,
            featureGroupRequestResolver = featureGroupRequestResolver,
            snapshotSupportProbe = mockk(relaxed = true),
            quickVideoSupportProbe = quickVideoSupportProbe,
            cameraProbeCache = mockk(relaxed = true),
            cameraSessionPlanFactory = cameraSessionPlanFactory,
            photoResolutionSupport = mockk(relaxed = true),
            videoBitrateSupport = mockk(relaxed = true),
            boundCameraFactory = BoundCameraFactoryImpl(
                lowLightBoostSupport = lowLightBoostSupport,
                videoQualitySupport = mockk(relaxed = true),
            ),
            cameraAdjustmentRepository = mockk(relaxed = true),
            cameraXConstantsMapper = CameraXConstantsMapperImpl(),
            flashMapper = CameraFlashMapperImpl(),
            zoomControl = zoomControl,
            focusControl = focusControl,
            exposureControl = exposureControl,
            sceneLightControl = sceneLightControl,
            torchControl = torchControl,
            mainDispatcher = StandardTestDispatcher(testScheduler),
            qrAnalysisDispatcher = StandardTestDispatcher(testScheduler),
            scope = backgroundScope,
        )
    }

    private fun stubBoundUseCases() {
        var boundUseCases = emptyList<UseCase>()
        every {
            provider.bindToLifecycle(
                any<LifecycleOwner>(),
                any<CameraSelector>(),
                any<SessionConfig>(),
            )
        } answers {
            boundUseCases = thirdArg<SessionConfig>().useCases
            camera
        }
        every { provider.unbindAll() } answers { boundUseCases = emptyList() }
        every { provider.isBound(any<UseCase>()) } answers { firstArg<UseCase>() in boundUseCases }
    }

    private class TestLifecycleOwner : LifecycleOwner {

        val registry = LifecycleRegistry.createUnsafe(this)

        override val lifecycle: Lifecycle
            get() {
                return registry
            }
    }

    private companion object {
        private val QR_SETTINGS = CameraBindSettings(
            mode = CameraMode.QR_SCAN,
            aspectRatio = AspectRatio.RATIO_4_3,
            photo = null,
            video = null,
            quickVideo = null,
            qr = QrBindSettings(
                barcodeFormats = emptySet(),
            ),
        )

        private val PHOTO_SLOT = ModeSlot(mode = CameraMode.PHOTO, lensFacing = LensFacing.BACK)
        private val VIDEO_SLOT = ModeSlot(mode = CameraMode.VIDEO, lensFacing = LensFacing.BACK)

        private val PHOTO_SETTINGS = CameraBindSettings(
            mode = CameraMode.PHOTO,
            aspectRatio = AspectRatio.RATIO_4_3,
            photo = null,
            video = null,
            quickVideo = null,
            qr = null,
        )

        private val QUICK_VIDEO = QuickVideoBinding(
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
                mirrorOnFrontCamera = false,
            ),
            photoResolution = Size(4000, 3000),
        )

        private val PHOTO_WITH_QUICK_VIDEO_SETTINGS = PHOTO_SETTINGS.copy(
            photo = PhotoBindSettings(
                flashMode = FlashMode.OFF,
                quality = JpegQuality(percent = 95),
                captureMode = CaptureMode.SPEED,
                selectHighestResolution = false,
                ultraHdr = false,
            ),
            quickVideo = QUICK_VIDEO.settings,
        )

        private val VIDEO_SETTINGS = PHOTO_SETTINGS.copy(
            mode = CameraMode.VIDEO,
            video = VideoBindSettings(
                quality = VideoQuality.FHD,
                frameRate = VideoFrameRate.FPS_30,
                stabilization = false,
                hdr = false,
                mirrorOnFrontCamera = false,
            ),
        )
    }
}
