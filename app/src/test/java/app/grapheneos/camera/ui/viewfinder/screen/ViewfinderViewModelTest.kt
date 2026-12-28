package app.grapheneos.camera.ui.viewfinder.screen

import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.PreviewTarget
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.testutil.cameraEntryPoint
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderInteractionsMapperImpl
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.DialogAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.LifecycleAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderModeStripState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderViewModelTest : ViewfinderViewModelTestBase() {

    @Test
    fun screenResumed_bindsTheCameraAgain() {
        runTest {
            val viewModel = createViewModel()
            viewModel.onAction(LifecycleAction.ScreenResumed)

            verify(exactly = 1) { cameraBinding.start(forced = true) }
        }
    }

    @Test
    fun screenCreated_lendsTheScreenToTheCameraUntilTheScreenIsDestroyed() {
        runTest {
            val viewModel = createViewModel()
            val previewTarget = mockk<PreviewTarget>()
            val host = mockk<ViewfinderHost> {
                every { this@mockk.previewTarget } returns previewTarget
            }

            viewModel.onAction(LifecycleAction.ScreenCreated(host))
            viewModel.onAction(LifecycleAction.ScreenDestroyed)

            verifyOrder {
                cameraBinding.onScreenCreated(previewTarget)
                cameraDelegate.onScreenCreated(host)
                cameraBinding.onScreenDestroyed()
                cameraDelegate.onScreenDestroyed()
                captureDelegate.onScreenDestroyed()
            }
        }
    }

    @Test
    fun cameraBindingClient_asksForTheCurrentModeAndTheLensTheCameraUsedLast() {
        runTest {
            every { cameraDelegate.lensFacing } returns LensFacing.FRONT
            createViewModel()
            stateHolder.update { it.copy(mode = CameraMode.NIGHT) }

            assertEquals(CameraMode.NIGHT.extensionMode, cameraBindingClient.extensionMode)
            assertEquals(LensFacing.FRONT, cameraBindingClient.preferredLensFacing)
        }
    }

    @Test
    fun cameraBindingClient_inTheScanner_prefersTheRearLensEvenIfTheFrontLensWasSelected() {
        runTest {
            every { cameraDelegate.lensFacing } returns LensFacing.FRONT
            createViewModel()
            stateHolder.update { it.copy(mode = CameraMode.QR_SCAN) }

            assertEquals(LensFacing.BACK, cameraBindingClient.preferredLensFacing)
        }
    }

    @Test
    fun cameraUnavailable_saysSo() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)

            cameraBindingClient.onCameraUnavailable()

            assertEquals(
                listOf(ViewfinderScreenEffect.ShowMessage(R.string.camera_provider_init_failure)),
                effects,
            )
        }
    }

    @Test
    fun prepareBind_dropsThePictureInProgressAndBindsTheModeSettings() {
        runTest {
            val settings = mockk<CameraBindSettings>()
            every { cameraBindSettingsMapper.map(any()) } returns settings
            createViewModel()

            assertSame(settings, cameraBindingClient.prepareBind())

            verifyOrder {
                captureDelegate.cancelPictureCapture()
                settingsDelegate.selectModeSlot(any())
                cameraDelegate.applyFlashMode(any())
                cameraBindSettingsMapper.map(any())
            }
        }
    }

    @Test
    fun prepareBind_whileAResultIsShown_keepsTheCameraAway() {
        runTest {
            createViewModel()
            stateHolder.update {
                it.copy(capture = it.capture.copy(result = mockk(relaxed = true)))
            }

            assertNull(cameraBindingClient.prepareBind())

            verify(exactly = 0) { captureDelegate.cancelPictureCapture() }
        }
    }

    @Test
    fun lensSelected_holdsTheCurrentFrameForTheTransitionSilently() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)

            cameraBindingClient.onLensSelected(LensFacing.FRONT)

            verify(exactly = 1) { cameraDelegate.holdPreviewFrame() }
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun lensSelected_inTheScannerWithoutARearLens_saysSo() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update { it.copy(mode = CameraMode.QR_SCAN) }
            val effects = collectEffects(viewModel)

            cameraBindingClient.onLensSelected(LensFacing.FRONT)

            assertEquals(
                listOf(ViewfinderScreenEffect.ShowMessage(R.string.qr_rear_camera_unavailable)),
                effects,
            )
        }
    }

    @Test
    fun bindOutcome_refreshesTheSessionStateBeforeAnnouncingTheBind() {
        runTest {
            createViewModel()

            cameraBindingClient.onBindOutcome(BindOutcome.BOUND)

            verifyOrder {
                cameraDelegate.refreshSessionState()
                cameraDelegate.announceBind()
            }
        }
    }

    @Test
    fun storageLocationNotFound_isHandedToTheGallery() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(CaptureAction.StorageLocationNotFound)

            verify(exactly = 1) { galleryDelegate.onStorageLocationNotFound() }
        }
    }

    @Test
    fun qrResultDismissed_rebindsOnlyOnceTheResultIsDismissed() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(DialogAction.QrResultDismissed)

            verifyOrder {
                cameraDelegate.dismissQrResult()
                cameraBinding.rebind()
            }
        }
    }

    @Test
    fun bindOutcome_extensionUnusable_fallsBackToTheDefaultModeAndMovesTheTabs() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)
            every { modeDelegate.select(any()) } answers {
                val mode = firstArg<CameraMode>()
                stateHolder.update { state -> state.copy(mode = mode) }
                true
            }
            val outcomes = ArrayDeque(listOf(BindOutcome.EXTENSION_UNUSABLE, BindOutcome.BOUND))
            val requestedModes = mutableListOf<CameraMode>()
            every { cameraBinding.rebind() } answers {
                requestedModes.add(stateHolder.state.value.mode)
                cameraBindingClient.onBindOutcome(outcomes.removeFirst())
            }

            viewModel.onAction(CameraAction.ModeSelected(CameraMode.NIGHT))

            assertEquals(listOf(CameraMode.NIGHT, CameraMode.PHOTO), requestedModes)
            assertEquals(CameraMode.PHOTO, stateHolder.state.value.mode)
            assertEquals(
                listOf(ViewfinderScreenEffect.ShowMessage(R.string.extension_mode_unavailable)),
                effects,
            )
            verify(exactly = 2) { modeSwitchDelegate.followCamera() }
        }
    }

    @Test
    fun modeStripSettled_onAnotherMode_switchesTheCameraAndTheStripFollows() {
        runTest {
            val viewModel = createViewModel()
            every { modeDelegate.select(any()) } returns true
            stateHolder.update {
                it.copy(
                    modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.VIDEO),
                    session = it.session.copy(
                        availableModes = setOf(CameraMode.PHOTO, CameraMode.VIDEO),
                    ),
                )
            }

            viewModel.onAction(CameraAction.ModeStrip.Settled(CameraMode.VIDEO))

            verifyOrder {
                modeDelegate.select(CameraMode.VIDEO)
                cameraBinding.rebind()
                modeSwitchDelegate.followCamera()
            }
        }
    }

    @Test
    fun modeGroupSelected_isLeftToTheModeSwitch() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(CameraAction.ModeGroupSelected(ModeGroup.VIDEO))

            verify { modeSwitchDelegate.selectGroup(ModeGroup.VIDEO) }
        }
    }

    @Test
    fun uiState_isMappedWithTheInteractionsOfTheSameState() {
        runTest {
            createViewModel()
            stateHolder.update {
                it.copy(recording = it.recording.copy(operation = VideoRecordingState.Starting()))
            }
            val state = stateHolder.state.value

            verify(exactly = 1) {
                uiStateMapper.map(
                    state = state,
                    interactions = ViewfinderInteractionsMapperImpl().map(state),
                )
            }
        }
    }

    @Test
    fun modeSelected_beforeTheModesAreKnown_selectsTheHostsMode() {
        runTest {
            val viewModel = createViewModel(
                entryPoint = cameraEntryPoint(showsCameraModeTabs = false),
            )

            viewModel.onAction(CameraAction.ModeSelected(CameraMode.QR_SCAN))

            verify(exactly = 1) { modeDelegate.select(CameraMode.QR_SCAN) }
        }
    }

    @Test
    fun modeSelected_whileARecordingStarts_leavesTheMode() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(recording = it.recording.copy(operation = VideoRecordingState.Starting()))
            }

            viewModel.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))

            verify(exactly = 0) { modeDelegate.select(any()) }
        }
    }

    @Test
    fun modeStripSettled_afterARecordingStarted_cancelsTheSwitch() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(
                    modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.PHOTO),
                    session = it.session.copy(
                        availableModes = setOf(CameraMode.PHOTO, CameraMode.VIDEO),
                    ),
                    mode = CameraMode.VIDEO,
                    recording = it.recording.copy(operation = VideoRecordingState.Starting()),
                )
            }

            viewModel.onAction(CameraAction.ModeStrip.Settled(CameraMode.PHOTO))

            verify(exactly = 1) { modeSwitchDelegate.cancelSwitch() }
            verify(exactly = 0) { modeDelegate.select(any()) }
        }
    }

    @Test
    fun modeStripSettled_backOnTheCurrentMode_cancelsTheSwitch() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.PHOTO))
            }

            viewModel.onAction(CameraAction.ModeStrip.Settled(CameraMode.PHOTO))

            verify(exactly = 1) { modeSwitchDelegate.cancelSwitch() }
            verify(exactly = 0) { modeDelegate.select(any()) }
        }
    }

    @Test
    fun modeStripSettled_somewhereTheStripIsNotHeaded_isIgnored() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(CameraAction.ModeStrip.Settled(CameraMode.VIDEO))

            stateHolder.update {
                it.copy(
                    modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.VIDEO),
                    session = it.session.copy(
                        availableModes = setOf(CameraMode.PHOTO, CameraMode.VIDEO),
                    ),
                )
            }

            viewModel.onAction(CameraAction.ModeStrip.Settled(CameraMode.PORTRAIT))

            verify(exactly = 0) { modeDelegate.select(any()) }
            verify(exactly = 0) { modeSwitchDelegate.cancelSwitch() }
        }
    }

    @Test
    fun captureButtonClicked_duringTheStripGlide_switchesToTheModeItIsHeadingFor() {
        assertSwitchesToTheStripTarget(CaptureAction.CaptureButtonClicked)
    }

    @Test
    fun captureKeyPressed_duringTheStripGlide_switchesToTheModeItIsHeadingFor() {
        assertSwitchesToTheStripTarget(CaptureAction.CaptureKeyPressed)
    }

    @Test
    fun screenPaused_duringTheStripGlide_switchesToTheModeItIsHeadingFor() {
        assertSwitchesToTheStripTarget(LifecycleAction.ScreenPaused)
    }

    @Test
    fun modeStripSettled_onAModeThatDisappeared_cancelsTheSwitch() {
        runTest {
            val viewModel = createViewModel()
            stateHolder.update {
                it.copy(
                    modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.VIDEO),
                    session = it.session.copy(availableModes = setOf(CameraMode.PHOTO)),
                )
            }

            viewModel.onAction(CameraAction.ModeStrip.Settled(CameraMode.VIDEO))

            verify(exactly = 1) { modeSwitchDelegate.cancelSwitch() }
            verify(exactly = 0) { modeDelegate.select(any()) }
        }
    }

    @Test
    fun previewStreaming_reachesTheModeStrip() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(LifecycleAction.PreviewStreamingStopped)
            viewModel.onAction(LifecycleAction.PreviewStreamingStarted)

            verifyOrder {
                modeSwitchDelegate.onPreviewStreaming(false)
                modeSwitchDelegate.onPreviewStreaming(true)
            }
        }
    }

    @Test
    fun displayRotationChanged_turnsThePreviewAndTheIcons() {
        runTest {
            val viewModel = createViewModel()

            val rotation = DeviceOrientation.DEGREES_270
            viewModel.onAction(CameraAction.DisplayRotationChanged(rotation = rotation))

            verify(exactly = 1) { cameraBinding.setPreviewRotation(rotation) }
            verify(exactly = 1) { orientationDelegate.setDisplayRotation(rotation) }
        }
    }

    @Test
    fun permissionSettingsClicked_closesTheDialogAndOpensTheSettings() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(DialogAction.Choice.PermissionSettingsClicked)

            verifyOrder {
                dialogDelegate.close()
                permissionDelegate.openSettings()
            }
        }
    }

    @Test
    fun screenResumed_tracksOrientationAndLocationAndKeepsTheScreenAwakeUntilPaused() {
        runTest {
            val tracking = mutableSetOf<String>()
            coEvery { orientationDelegate.trackOrientation() } coAnswers {
                trackUntilCancelled(tracking, name = "orientation")
            }
            coEvery { locationDelegate.trackLocation() } coAnswers {
                trackUntilCancelled(tracking, name = "location")
            }
            coEvery { screenWakeDelegate.keepScreenAwake() } coAnswers {
                trackUntilCancelled(tracking, name = "screen wake")
            }

            val viewModel = createViewModel()
            viewModel.onAction(LifecycleAction.ScreenResumed)
            assertEquals(setOf("orientation", "location", "screen wake"), tracking)

            viewModel.onAction(LifecycleAction.ScreenPaused)
            assertTrue(tracking.isEmpty())
        }
    }

    @Test
    fun screenInteracted_extendsTheScreenWake() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(LifecycleAction.ScreenInteracted)

            verify(exactly = 1) { screenWakeDelegate.onScreenInteracted() }
        }
    }

    @Test
    fun screenResumed_refreshesTheThumbnail() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onAction(LifecycleAction.ScreenResumed)

            verify(exactly = 1) { galleryDelegate.refreshThumbnail() }
        }
    }

    private fun assertSwitchesToTheStripTarget(action: ViewfinderAction) {
        runTest {
            val viewModel = createViewModel()
            every { modeDelegate.select(any()) } returns true
            stateHolder.update {
                it.copy(
                    modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.VIDEO),
                    session = it.session.copy(
                        availableModes = setOf(CameraMode.PHOTO, CameraMode.VIDEO),
                    ),
                )
            }

            viewModel.onAction(action)

            verifyOrder {
                modeDelegate.select(CameraMode.VIDEO)
                cameraBinding.rebind()
            }
        }
    }

    private suspend fun trackUntilCancelled(
        tracking: MutableSet<String>,
        name: String,
    ) {
        tracking += name

        try {
            awaitCancellation()
        } finally {
            tracking -= name
        }
    }
}
