package app.grapheneos.camera.ui.viewfinder.screen

import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.testutil.cameraEntryPoint
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.LifecycleAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeDirection
import app.grapheneos.camera.ui.viewfinder.screen.model.input.VolumeKey
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoInput
import io.mockk.every
import io.mockk.verify
import io.mockk.verifyOrder
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderViewModelInputTest : ViewfinderViewModelTestBase() {

    @Test
    fun volumeKeyReleased_withTheShutterSetting_actsAsTheCaptureKey() {
        runTest {
            every { cameraDelegate.canRecord } returns true

            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(
                    mode = CameraMode.VIDEO,
                    settings = CameraSettings(volumeKeyAction = VolumeKeyAction.SHUTTER),
                )
            }

            viewModel.onAction(CaptureAction.VolumeKeyEvent.Pressed(VolumeKey.UP))
            verify(exactly = 0) {
                recordingDelegate.prepareRecording(includeLocation = any(), outputUri = any())
            }

            viewModel.onAction(CaptureAction.VolumeKeyEvent.Released(VolumeKey.UP))
            verify(exactly = 1) {
                recordingDelegate.prepareRecording(includeLocation = any(), outputUri = any())
            }
        }
    }

    @Test
    fun volumeKey_withAnotherSetting_doesNothingInTheViewfinder() {
        runTest {
            every { cameraDelegate.canRecord } returns true

            val viewModel = createViewModel()
            val actions = listOf(
                VolumeKeyAction.ZOOM,
                VolumeKeyAction.OFF,
                VolumeKeyAction.VOLUME,
            )

            actions.forEach { action ->
                stateHolder.update {
                    it.copy(
                        mode = CameraMode.VIDEO,
                        settings = CameraSettings(volumeKeyAction = action),
                    )
                }
                viewModel.onAction(CaptureAction.VolumeKeyEvent.Pressed(VolumeKey.DOWN))
                viewModel.onAction(CaptureAction.VolumeKeyEvent.Released(VolumeKey.DOWN))
            }

            verify(exactly = 0) {
                recordingDelegate.prepareRecording(includeLocation = any(), outputUri = any())
            }
            verify(exactly = 0) { captureDelegate.takePicture() }
        }
    }

    @Test
    fun volumeKeyHeld_withTheShutterSetting_recordsAQuickVideoUntilReleased() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(settings = CameraSettings(volumeKeyAction = VolumeKeyAction.SHUTTER))
            }

            viewModel.onAction(CaptureAction.VolumeKeyEvent.Pressed(VolumeKey.UP))
            viewModel.onAction(CaptureAction.VolumeKeyEvent.LongPressed(VolumeKey.UP))
            verify(exactly = 1) { recordingDelegate.holdVolumeKey(VolumeKey.UP) }

            stateHolder.update {
                it.copy(recording = it.recording.copy(heldVolumeKey = VolumeKey.UP))
            }
            viewModel.onAction(CaptureAction.VolumeKeyEvent.Released(VolumeKey.UP))

            verify(exactly = 1) { recordingDelegate.releaseVolumeKey(VolumeKey.UP) }
            verify(exactly = 0) { captureDelegate.takePicture() }
        }
    }

    @Test
    fun volumeKeyCanceled_takesNoPicture() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(settings = CameraSettings(volumeKeyAction = VolumeKeyAction.SHUTTER))
            }

            viewModel.onAction(CaptureAction.VolumeKeyEvent.Pressed(VolumeKey.UP))
            viewModel.onAction(CaptureAction.VolumeKeyEvent.Canceled(VolumeKey.UP))

            verify(exactly = 1) { recordingDelegate.releaseVolumeKey(VolumeKey.UP) }
            verify(exactly = 0) { captureDelegate.takePicture() }
        }
    }

    @Test
    fun volumeKeyHeld_withTheZoomSetting_recordsNothing() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(settings = CameraSettings(volumeKeyAction = VolumeKeyAction.ZOOM))
            }

            viewModel.onAction(CaptureAction.VolumeKeyEvent.LongPressed(VolumeKey.UP))

            verify(exactly = 0) { recordingDelegate.holdVolumeKey(any()) }
        }
    }

    @Test
    fun shutterHold_startsLocksAndReleasesTheQuickVideo() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(CaptureAction.ShutterHold.Started)
            viewModel.onAction(CaptureAction.ShutterHold.Locked)
            viewModel.onAction(CaptureAction.ShutterHold.Released)

            verifyOrder {
                recordingDelegate.startQuickVideo(QuickVideoInput.SHUTTER)
                recordingDelegate.lockQuickVideo()
                recordingDelegate.releaseQuickVideo(QuickVideoInput.SHUTTER)
            }
        }
    }

    @Test
    fun captureKey_inQrMode_leavesTheTorchAlone() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update { it.copy(mode = CameraMode.QR_SCAN) }

            viewModel.onAction(CaptureAction.CaptureKeyPressed)

            verify(exactly = 0) { cameraDelegate.toggleTorch() }
        }
    }

    @Test
    fun captureButtonClicked_inQrMode_togglesTheTorch() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update { it.copy(mode = CameraMode.QR_SCAN) }

            viewModel.onAction(CaptureAction.CaptureButtonClicked)

            verify(exactly = 1) { cameraDelegate.toggleTorch() }
        }
    }

    @Test
    fun captureButtonClicked_inVideoMode_startsAndStopsTheRecording() {
        runTest {
            every { cameraDelegate.canRecord } returns true

            val viewModel = createViewModel()
            stateHolder.update { it.copy(mode = CameraMode.VIDEO) }

            viewModel.onAction(CaptureAction.CaptureButtonClicked)
            verify(exactly = 1) {
                recordingDelegate.prepareRecording(includeLocation = any(), outputUri = any())
            }

            stateHolder.update {
                it.copy(recording = it.recording.copy(operation = VideoRecordingState.Recording()))
            }
            viewModel.onAction(CaptureAction.CaptureKeyPressed)
            verify(exactly = 1) { recordingDelegate.requestStop() }
        }
    }

    @Test
    fun captureButtonClicked_withoutASelfTimer_takesThePicture() {
        runTest {
            every { cameraDelegate.isCameraReady } returns true

            val viewModel = createViewModel()
            stateHolder.update { it.copy(session = it.session.copy(canTakePicture = true)) }

            viewModel.onAction(CaptureAction.CaptureButtonClicked)

            verify(exactly = 1) { captureDelegate.takePicture() }
        }
    }

    @Test
    fun captureButtonClicked_withASelfTimer_startsAndCancelsTheCountdown() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update { it.copy(settings = CameraSettings(selfTimerDuration = 3.seconds)) }

            viewModel.onAction(CaptureAction.CaptureButtonClicked)
            stateHolder.update {
                it.copy(capture = it.capture.copy(selfTimer = COUNTDOWN))
            }
            viewModel.onAction(CaptureAction.CaptureButtonClicked)

            verify(exactly = 0) { captureDelegate.takePicture() }
            verifyOrder {
                captureDelegate.startSelfTimer()
                captureDelegate.cancelSelfTimer()
            }
        }
    }

    @Test
    fun heldShutter_blocksPhotoInputsUntilReleased() {
        runTest {
            every { cameraDelegate.isCameraReady } returns true
            val viewModel = createViewModel(entryPoint = cameraEntryPoint(isCaptureSession = true))
            stateHolder.update {
                it.copy(
                    session = it.session.copy(canTakePicture = true),
                    capture = it.capture.copy(isShutterHeld = true),
                )
            }

            viewModel.onAction(CaptureAction.CaptureButtonClicked)
            viewModel.onAction(CaptureAction.CaptureKeyPressed)
            viewModel.onAction(CaptureAction.ShutterClicked)

            verify(exactly = 0) { captureDelegate.takePreviewPicture() }
            verify(exactly = 0) { captureDelegate.takePicture() }

            stateHolder.update { it.copy(capture = it.capture.copy(isShutterHeld = false)) }
            viewModel.onAction(CaptureAction.CaptureKeyPressed)

            verify(exactly = 1) { captureDelegate.takePreviewPicture() }
        }
    }

    @Test
    fun heldShutter_blocksStartingTheCountdown() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(
                    settings = CameraSettings(selfTimerDuration = 3.seconds),
                    capture = it.capture.copy(isShutterHeld = true),
                )
            }

            viewModel.onAction(CaptureAction.CaptureButtonClicked)
            viewModel.onAction(CaptureAction.CaptureKeyPressed)

            verify(exactly = 0) { captureDelegate.startSelfTimer() }

            stateHolder.update { it.copy(capture = it.capture.copy(isShutterHeld = false)) }
            viewModel.onAction(CaptureAction.CaptureButtonClicked)

            verify(exactly = 1) { captureDelegate.startSelfTimer() }
        }
    }

    @Test
    fun lensSwitchClicked_towardsAnUnavailableLens_saysWhichLensIsMissing() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)
            every { cameraDelegate.lensFacing } returns LensFacing.BACK
            every { cameraBinding.switchLens() } returns false

            viewModel.onAction(CameraAction.LensSwitchClicked)

            assertEquals(
                listOf(ViewfinderScreenEffect.ShowMessage(R.string.front_camera_unavailable)),
                effects,
            )
        }
    }

    @Test
    fun lensSwitchClicked_towardsAnAvailableLens_saysNothing() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)
            every { cameraBinding.switchLens() } returns true

            viewModel.onAction(CameraAction.LensSwitchClicked)

            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun lensSwitchClicked_inQrMode_leavesTheLens() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update { state -> state.copy(mode = CameraMode.QR_SCAN) }

            viewModel.onAction(CameraAction.LensSwitchClicked)

            verify(exactly = 0) { cameraBinding.switchLens() }
        }
    }

    @Test
    fun scanAllCodesToggled_setsScanningAllCodes() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(SettingsAction.ScanAllCodesToggled(enabled = true))

            verify(exactly = 1) { settingsDelegate.setScanAllCodes(enabled = true) }
        }
    }

    @Test
    fun lensSwitchClicked_fromTheStartOfARecording_leavesTheLens() {
        runTest {
            val viewModel = createViewModel()

            ACTIVE_RECORDINGS.forEach { operation ->
                stateHolder.update { state ->
                    state.copy(recording = state.recording.copy(operation = operation))
                }
                viewModel.onAction(CameraAction.LensSwitchClicked)
            }

            verify(exactly = 0) { cameraBinding.switchLens() }
        }
    }

    @Test
    fun gallery_fromTheStartOfARecording_staysShut() {
        runTest {
            val viewModel = createViewModel()

            ACTIVE_RECORDINGS.forEach { operation ->
                stateHolder.update { state ->
                    state.copy(recording = state.recording.copy(operation = operation))
                }
                viewModel.onAction(CaptureAction.GalleryClicked)
                viewModel.onAction(CaptureAction.GalleryLongClicked)
            }

            verify(exactly = 0) { galleryDelegate.openGallery() }
            verify(exactly = 0) { galleryDelegate.shareLastCapturedItem() }
        }
    }

    @Test
    fun gallery_outsideARecording_opensTheGalleryOrSharesTheLatestItem() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(CaptureAction.GalleryClicked)
            viewModel.onAction(CaptureAction.GalleryLongClicked)

            verifyOrder {
                galleryDelegate.openGallery()
                galleryDelegate.shareLastCapturedItem()
            }
        }
    }

    @Test
    fun previewPressed_withTheSettingsPanelOpen_onlyClosesIt() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update { it.copy(isSettingsPanelOpen = true) }

            viewModel.onAction(CameraAction.Preview.Tapped)

            verify(exactly = 1) { settingsDelegate.closeSettingsPanel() }
        }
    }

    @Test
    fun settingsPanel_followsTheStatusBarTheButtonAndTheHost() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(SettingsAction.StatusBarClicked(QuickSetting.SELF_TIMER))
            viewModel.onAction(SettingsAction.QuickSettingsButtonClicked)
            viewModel.onAction(SettingsAction.SettingsPanelVisibilityChanged(visible = true))

            verifyOrder {
                settingsDelegate.openSettingsPanel(QuickSetting.SELF_TIMER)
                settingsDelegate.openSettingsPanel()
                settingsDelegate.onSettingsPanelVisibilityChanged(true)
            }
        }
    }

    @Test
    fun previewSwipes_reachTheModeStripAndTheBarcodeFormats() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)

            viewModel.onAction(CameraAction.Preview.Swiped(SwipeDirection.LEFT))
            stateHolder.update { state -> state.copy(mode = CameraMode.QR_SCAN) }
            viewModel.onAction(CameraAction.Preview.Swiped(SwipeDirection.UP))

            verify(exactly = 1) { modeSwitchDelegate.selectAdjacentMode(offset = 1) }
            assertEquals(listOf(ViewfinderScreenEffect.ShowQrFormats), effects)
        }
    }

    @Test
    fun swipeDown_switchesTheLens() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(CameraAction.Preview.Swiped(SwipeDirection.DOWN))

            verify(exactly = 1) { cameraBinding.switchLens() }
        }
    }

    @Test
    fun screenPaused_cancelsTheSelfTimer() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(LifecycleAction.ScreenPaused)

            verify(exactly = 1) { captureDelegate.cancelSelfTimer() }
        }
    }

    @Test
    fun screenPaused_cancelsAPictureCaptureOutsideQrMode() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(LifecycleAction.ScreenPaused)
            stateHolder.update { state -> state.copy(mode = CameraMode.QR_SCAN) }
            viewModel.onAction(LifecycleAction.ScreenPaused)

            verify(exactly = 1) { captureDelegate.cancelPictureCapture() }
        }
    }

    @Test
    fun gallery_inACaptureSession_staysShut() {
        runTest {
            val viewModel = createViewModel(
                entryPoint = cameraEntryPoint(isCaptureSession = true),
            )
            viewModel.onAction(CaptureAction.GalleryClicked)
            viewModel.onAction(CaptureAction.GalleryLongClicked)

            verify(exactly = 0) { galleryDelegate.openGallery() }
            verify(exactly = 0) { galleryDelegate.shareLastCapturedItem() }
        }
    }

    private companion object {
        val COUNTDOWN = SelfTimerState.Running(remaining = 3.seconds, total = 3.seconds)

        val ACTIVE_RECORDINGS = listOf(
            VideoRecordingState.Starting(),
            VideoRecordingState.Recording(),
        )
    }
}
