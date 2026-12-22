package app.grapheneos.camera.ui.viewfinder.screen

import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.testutil.cameraEntryPoint
import app.grapheneos.camera.ui.viewfinder.screen.mapper.CameraBindSettingsMapperImpl
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderInteractionsMapperImpl
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.DialogAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.LifecycleAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderBindTarget
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderCameraEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderModeStripState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderViewModelTest : ViewfinderViewModelTestBase() {

    @Test
    fun screenResumed_withTheProviderReady_startsTheBindBeforeReturning() {
        runTest {
            every { cameraDelegate.isProviderReady } returns true

            val viewModel = createViewModel()
            viewModel.onAction(LifecycleAction.ScreenResumed)

            verify(exactly = 1) { cameraDelegate.canBeginBind(forced = true) }
            verify(exactly = 0) { cameraDelegate.initialize(forced = any(), extensionMode = any()) }
        }
    }

    @Test
    fun screenResumed_withoutAProvider_asksTheSessionForOne() {
        runTest {
            every { cameraDelegate.isProviderReady } returns false

            val viewModel = createViewModel()
            viewModel.onAction(LifecycleAction.ScreenResumed)

            verify(exactly = 1) {
                cameraDelegate.initialize(
                    forced = true,
                    extensionMode = CameraMode.PHOTO.extensionMode,
                )
            }
            verify(exactly = 0) { cameraDelegate.canBeginBind(forced = any()) }
        }
    }

    @Test
    fun providerReady_startsTheBind() {
        runTest {
            createViewModel()
            cameraEvents.emit(ViewfinderCameraEvent.ProviderReady(forced = true))

            verify(exactly = 1) { cameraDelegate.canBeginBind(forced = true) }
        }
    }

    @Test
    fun screenCreated_lendsTheScreenToTheCameraUntilTheScreenIsDestroyed() {
        runTest {
            val viewModel = createViewModel()
            val host = mockk<ViewfinderHost>()

            viewModel.onAction(LifecycleAction.ScreenCreated(host))
            viewModel.onAction(LifecycleAction.ScreenDestroyed)

            verifyOrder {
                cameraDelegate.onScreenCreated(host)
                cameraDelegate.onScreenDestroyed()
                captureDelegate.onScreenDestroyed()
            }
        }
    }

    @Test
    fun startCamera_forQrWithoutARearLens_saysItScansWithTheFrontOne() {
        runTest {
            val viewModel = createViewModel()
            val effects = collectEffects(viewModel)
            every { cameraDelegate.canBeginBind(forced = any()) } returns true
            every { cameraDelegate.selectLens(isQrMode = any(), extensionMode = any()) } returns
                ViewfinderBindTarget(qrLensFacing = LensFacing.FRONT)
            every { cameraDelegate.bindCamera(any()) } returns BindOutcome.BOUND

            viewModel.onAction(DialogAction.QrResultDismissed)

            assertEquals(
                listOf(ViewfinderScreenEffect.ShowMessage(R.string.qr_rear_camera_unavailable)),
                effects,
            )
            verifyOrder {
                cameraDelegate.bindCamera(any())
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
                cameraDelegate.canBeginBind(forced = true)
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
            every { cameraDelegate.canBeginBind(forced = any()) } returns true
            every { cameraDelegate.selectLens(isQrMode = any(), extensionMode = any()) } returns
                ViewfinderBindTarget(qrLensFacing = null)
            val settingsMapper = CameraBindSettingsMapperImpl()
            every { cameraBindSettingsMapper.map(state = any(), target = any()) } answers {
                settingsMapper.map(state = firstArg(), target = secondArg())
            }
            every {
                cameraDelegate.bindCamera(match { it.mode == CameraMode.NIGHT })
            } returns BindOutcome.EXTENSION_UNUSABLE
            every {
                cameraDelegate.bindCamera(match { it.mode == CameraMode.PHOTO })
            } returns BindOutcome.BOUND

            viewModel.onAction(CameraAction.ModeSelected(CameraMode.NIGHT))

            val requests = mutableListOf<CameraBindSettings>()
            verify(exactly = 2) { cameraDelegate.bindCamera(capture(requests)) }
            assertEquals(listOf(CameraMode.NIGHT, CameraMode.PHOTO), requests.map { it.mode })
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
                cameraDelegate.canBeginBind(forced = true)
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

            verify(exactly = 1) { cameraDelegate.setPreviewRotation(rotation) }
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
                cameraDelegate.canBeginBind(forced = true)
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
