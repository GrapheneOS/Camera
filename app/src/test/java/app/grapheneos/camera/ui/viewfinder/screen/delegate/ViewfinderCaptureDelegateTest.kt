package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.net.Uri
import android.os.Build
import androidx.core.graphics.createBitmap
import app.grapheneos.camera.BuildConfig
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.domain.capture.coordinator.PictureTaker
import app.grapheneos.camera.domain.capture.coordinator.SelfTimer
import app.grapheneos.camera.domain.capture.model.CapturePreviewResult
import app.grapheneos.camera.domain.capture.model.CapturedImageEvent
import app.grapheneos.camera.domain.capture.model.ImageSaverException
import app.grapheneos.camera.domain.capture.model.PictureTakerState
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.capture.model.TakePictureRequest
import app.grapheneos.camera.domain.capture.model.ThumbnailSize
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.domain.capture.usecase.CapturePreviewImage
import app.grapheneos.camera.domain.capture.usecase.NotifyPictureSaveFailed
import app.grapheneos.camera.domain.capture.usecase.StoreCapturedPreview
import app.grapheneos.camera.testutil.collectEffects
import app.grapheneos.camera.testutil.collectNavEvents
import app.grapheneos.camera.testutil.immediateScope
import app.grapheneos.camera.testutil.viewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.model.PictureFailureCause
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderDialog
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderCaptureEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import app.grapheneos.camera.util.printStackTraceToString
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewfinderCaptureDelegateTest {

    private val pictureState = MutableStateFlow(PictureTakerState())
    private val pictureEvents = MutableSharedFlow<CapturedImageEvent>()
    private val pictureTaker = mockk<PictureTaker>(relaxed = true) {
        every { state } returns pictureState
        every { events } returns pictureEvents
        every { take(any()) } answers {
            pictureState.value = PictureTakerState(isTaking = true)
            true
        }
    }

    private val timerState = MutableStateFlow<SelfTimerState>(SelfTimerState.Inactive)
    private val timerDuration = slot<Duration>()
    private val onTimerFinished = slot<() -> Unit>()
    private val selfTimer = mockk<SelfTimer>(relaxed = true) {
        every { state } returns timerState
        every { start(any(), capture(timerDuration), any(), capture(onTimerFinished)) } answers {
            timerState.value = SelfTimerState.Running(
                remaining = timerDuration.captured,
                total = timerDuration.captured,
            )
        }
        every { cancel() } answers { timerState.value = SelfTimerState.Inactive }
    }

    private val capturePreviewImage = mockk<CapturePreviewImage>()
    private val storeCapturedPreview = mockk<StoreCapturedPreview>()
    private val notifyPictureSaveFailed = mockk<NotifyPictureSaveFailed>(relaxed = true)

    private val stateHolder = viewfinderStateHolder(mode = CameraMode.VIDEO)

    @Test
    fun result_isShownUntilDiscarded() {
        runTest {
            val result = ViewfinderCaptureResult.Photo(image = createBitmap(1, 1))
            val delegate = createDelegate()

            delegate.showResult(result)
            assertEquals(result, capture().result)

            delegate.discardResult()
            assertNull(capture().result)
        }
    }

    @Test
    fun onScreenDestroyed_keepsTheResultAndTheHeldShutterButDropsTheCountdown() {
        runTest {
            val result = ViewfinderCaptureResult.Photo(image = createBitmap(1, 1))
            val delegate = createDelegate()

            delegate.showResult(result)
            delegate.startSelfTimer()
            delegate.holdShutter()
            delegate.onScreenDestroyed()

            assertEquals(
                ViewfinderCaptureState(result = result, isShutterHeld = true),
                capture(),
            )
            verify(exactly = 1) { selfTimer.cancel() }
        }
    }

    @Test
    fun holdShutter_releasesItAfterASecond() {
        runTest {
            val delegate = createDelegate()

            delegate.holdShutter()
            assertTrue(capture().isShutterHeld)

            advanceTimeBy(999.milliseconds)
            runCurrent()
            assertTrue(capture().isShutterHeld)

            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertFalse(capture().isShutterHeld)
        }
    }

    @Test
    fun takePreviewPicture_handsThePhotoOverWithoutSavingIt() {
        runTest {
            val bitmap = createBitmap(1, 1)
            coEvery { capturePreviewImage() } returns CapturePreviewResult.Captured(bitmap)
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            val events = collectEvents(delegate)

            delegate.takePreviewPicture()

            assertEquals(listOf(ViewfinderCaptureEvent.PhotoCaptured(bitmap)), events)
            assertEquals(listOf(Effect.ShowMessage(R.string.image_captured_successfully)), effects)
        }
    }

    @Test
    fun takePreviewPicture_thatFails_reportsIt() {
        runTest {
            coEvery { capturePreviewImage() } returns CapturePreviewResult.Failed
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)

            delegate.takePreviewPicture()

            assertEquals(listOf(Effect.CaptureResult.PhotoFailed), effects)
        }
    }

    @Test
    fun takePreviewPicture_withoutABoundCamera_saysNothing() {
        runTest {
            coEvery { capturePreviewImage() } returns CapturePreviewResult.Unavailable
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)

            delegate.takePreviewPicture()

            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun confirmResult_withAFileToWriteInto_storesThePhotoThere() {
        runTest {
            val bitmap = createBitmap(1, 1)
            coEvery { storeCapturedPreview(uri = FOREIGN_URI, bitmap = bitmap) } returns true
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Photo(image = bitmap))

            delegate.confirmResult(outputUri = FOREIGN_URI)

            assertEquals(listOf(Effect.CaptureResult.PhotoStored), effects)
        }
    }

    @Test
    fun confirmResult_thatCannotBeStored_saysSo() {
        runTest {
            val bitmap = createBitmap(1, 1)
            coEvery { storeCapturedPreview(uri = FOREIGN_URI, bitmap = bitmap) } returns false
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Photo(image = bitmap))

            delegate.confirmResult(outputUri = FOREIGN_URI)

            assertEquals(listOf(Effect.CaptureResult.PhotoStoreFailed), effects)
        }
    }

    @Test
    fun confirmResult_withoutAFile_handsThePhotoBackInline() {
        runTest {
            val bitmap = createBitmap(1, 1)
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Photo(image = bitmap))

            delegate.confirmResult(outputUri = null)

            assertEquals(listOf(Effect.CaptureResult.PhotoReturned(bitmap = bitmap)), effects)
            coVerify(exactly = 0) { storeCapturedPreview(uri = any(), bitmap = any()) }
        }
    }

    @Test
    fun confirmResult_ofALargePhoto_scalesItDownForTheIntent() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Photo(image = createBitmap(1000, 1000)))

            delegate.confirmResult(outputUri = null)

            val returned = (effects.single() as Effect.CaptureResult.PhotoReturned).bitmap
            assertEquals(100, returned.width)
            assertEquals(100, returned.height)
        }
    }

    @Test
    fun confirmResult_ofARecording_handsItsUriBack() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Video(uri = FOREIGN_URI, image = null))

            delegate.confirmResult(outputUri = FOREIGN_URI)

            assertEquals(listOf(Effect.CaptureResult.VideoReturned(uri = FOREIGN_URI)), effects)
        }
    }

    @Test
    fun confirmResult_withoutAResult_doesNothing() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)

            delegate.confirmResult(outputUri = null)

            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun cancelSession_closesACaptureSession() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            stateHolder.update { it.copy(isCaptureSession = true) }

            delegate.cancelSession()

            assertEquals(listOf(Effect.CaptureResult.Cancelled), effects)
        }
    }

    @Test
    fun cancelSession_outsideACaptureSession_doesNothing() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)

            delegate.cancelSession()

            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun cancelSession_whileRecording_doesNothing() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            stateHolder.update {
                it.copy(
                    isCaptureSession = true,
                    recording = ViewfinderRecordingState(
                        operation = VideoRecordingState.Recording(),
                    ),
                )
            }

            delegate.cancelSession()

            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun playResult_opensTheRecordingInThePlayer() {
        runTest {
            val delegate = createDelegate()
            val events = collectNavEvents(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Video(uri = FOREIGN_URI, image = null))

            delegate.playResult()

            assertEquals(listOf(NavEvent.OpenVideo(uri = FOREIGN_URI)), events)
        }
    }

    @Test
    fun playResult_ofAPhoto_doesNothing() {
        runTest {
            val delegate = createDelegate()
            val events = collectNavEvents(stateHolder)
            delegate.showResult(ViewfinderCaptureResult.Photo(image = createBitmap(1, 1)))

            delegate.playResult()

            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun takePicture_handsTheTakerWhatTheScreenAsksFor() {
        runTest {
            val delegate = createDelegate()
            stateHolder.update {
                it.copy(
                    settings = CameraSettings(
                        keepSelfiesAsSeen = true,
                        removeExifAfterCapture = true,
                    ),
                )
            }

            delegate.takePicture()

            verify(exactly = 1) {
                pictureTaker.take(
                    TakePictureRequest(
                        includeLocation = false,
                        saveAsPreviewed = true,
                        removeExif = true,
                    ),
                )
            }
            assertEquals(PictureTakerState(isTaking = true), capture().picture)
        }
    }

    @Test
    fun thumbnails_areMadeOnlyForAScreenAtItsSize() {
        runTest {
            val delegate = createDelegate()
            verify(exactly = 1) {
                pictureTaker.setThumbnailSize(ThumbnailSize(width = 1, height = 2))
            }

            delegate.onScreenDestroyed()

            verify(exactly = 1) { pictureTaker.setThumbnailSize(null) }
        }
    }

    @Test
    fun theTakersState_isWhatTheViewfinderShows() {
        runTest {
            createDelegate()

            pictureState.value = PictureTakerState(isAwaitingThumbnail = true)

            assertEquals(PictureTakerState(isAwaitingThumbnail = true), capture().picture)
        }
    }

    @Test
    fun cancelPictureCapture_reachesTheTaker() {
        runTest {
            val delegate = createDelegate()

            delegate.cancelPictureCapture()

            verify(exactly = 1) { pictureTaker.cancel() }
        }
    }

    @Test
    fun captured_flashesThePreview() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)

            pictureEvents.emit(CapturedImageEvent.Captured)

            assertEquals(listOf(Effect.FlashPreview(selfIlluminate = false)), effects)
        }
    }

    @Test
    fun thumbnails_areHandedOnEvenWithoutAnImage() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            val thumbnail = createBitmap(1, 1)

            pictureEvents.emit(CapturedImageEvent.ThumbnailReady(thumbnail = thumbnail))
            pictureEvents.emit(CapturedImageEvent.ThumbnailReady(thumbnail = null))

            assertEquals(
                listOf(
                    ViewfinderCaptureEvent.ThumbnailReady(thumbnail),
                    ViewfinderCaptureEvent.ThumbnailReady(thumbnail = null),
                ),
                events,
            )
        }
    }

    @Test
    fun savedAndStorageLocationNotFound_areHandedOn() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)

            pictureEvents.emit(CapturedImageEvent.StorageLocationNotFound)
            pictureEvents.emit(CapturedImageEvent.Saved(item = ITEM))

            assertEquals(
                listOf(
                    ViewfinderCaptureEvent.StorageLocationNotFound,
                    ViewfinderCaptureEvent.Saved(ITEM),
                ),
                events,
            )
        }
    }

    @Test
    fun locationUnavailable_saysSo() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)

            pictureEvents.emit(CapturedImageEvent.LocationUnavailable)

            assertEquals(listOf(Effect.ShowMessage(R.string.location_unavailable)), effects)
        }
    }

    @Test
    fun captureFailed_onScreen_reportsTheFailure() {
        runTest {
            val delegate = createDelegate()
            val cause = IOException("no camera")
            delegate.onScreenStarted()

            pictureEvents.emit(
                CapturedImageEvent.CaptureFailed(errorCode = CAPTURE_ERROR_CODE, cause = cause),
            )

            assertEquals(
                ViewfinderDialog.PictureFailure(
                    cause = PictureFailureCause.Capture(errorCode = CAPTURE_ERROR_CODE),
                    details = "osVersion: ${Build.FINGERPRINT}" +
                        "\npackage: ${BuildConfig.APPLICATION_ID}:${BuildConfig.VERSION_CODE}" +
                        "\n\n${cause.printStackTraceToString()}",
                ),
                stateHolder.state.value.dialog,
            )
        }
    }

    @Test
    fun captureFailed_offScreen_isNotReported() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.onScreenStarted()
            delegate.onScreenStopped()

            pictureEvents.emit(
                CapturedImageEvent.CaptureFailed(
                    errorCode = CAPTURE_ERROR_CODE,
                    cause = IOException("no camera"),
                ),
            )

            assertTrue(effects.isEmpty())
            assertNull(stateHolder.state.value.dialog)
        }
    }

    @Test
    fun saveFailed_onScreen_reportsTheStageThatFailed() {
        runTest {
            val delegate = createDelegate()
            delegate.onScreenStarted()

            pictureEvents.emit(saveFailure(alreadyReported = false))

            val failure = stateHolder.state.value.dialog as ViewfinderDialog.PictureFailure
            assertEquals(PictureFailureCause.Save(stage = SAVE_FAILURE_STAGE), failure.cause)
            coVerify(exactly = 0) { notifyPictureSaveFailed() }
        }
    }

    @Test
    fun saveFailed_alreadyReported_isOnlyMentioned() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.onScreenStarted()

            pictureEvents.emit(saveFailure(alreadyReported = true))

            assertEquals(listOf(Effect.ShowMessage(R.string.unable_to_save_image)), effects)
            assertNull(stateHolder.state.value.dialog)
        }
    }

    @Test
    fun saveFailed_offScreen_postsANotificationInstead() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)

            pictureEvents.emit(saveFailure(alreadyReported = false))

            coVerify(exactly = 1) { notifyPictureSaveFailed() }
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun startSelfTimer_countsTheSetDurationDownAndSaysWhenItEnds() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            stateHolder.update {
                it.copy(
                    settings = CameraSettings(
                        selfTimerDuration = SELF_TIMER,
                        timerLight = true,
                    ),
                )
            }

            delegate.startSelfTimer()

            verify(exactly = 1) {
                selfTimer.start(
                    scope = any(),
                    duration = SELF_TIMER,
                    blinksLight = true,
                    onFinished = any(),
                )
            }
            assertEquals(
                SelfTimerState.Running(remaining = SELF_TIMER, total = SELF_TIMER),
                capture().selfTimer,
            )

            timerState.value = SelfTimerState.Inactive
            onTimerFinished.captured()

            assertEquals(SelfTimerState.Inactive, capture().selfTimer)
            assertEquals(listOf(ViewfinderCaptureEvent.SelfTimerFinished), events)
        }
    }

    @Test
    fun heldShutter_blocksDirectTimerStartsUntilReleased() {
        runTest {
            val delegate = createDelegate()
            stateHolder.update {
                it.copy(settings = CameraSettings(selfTimerDuration = SELF_TIMER))
            }
            delegate.holdShutter()

            delegate.startSelfTimer()
            assertFalse(capture().isSelfTimerRunning())

            advanceTimeBy(1.seconds)
            runCurrent()
            delegate.startSelfTimer()

            assertTrue(capture().isSelfTimerRunning())
        }
    }

    @Test
    fun cancelSelfTimer_stopsTheCountdownAtOnce() {
        runTest {
            val delegate = createDelegate()
            stateHolder.update {
                it.copy(settings = CameraSettings(selfTimerDuration = SELF_TIMER))
            }
            delegate.startSelfTimer()

            delegate.cancelSelfTimer()

            assertEquals(SelfTimerState.Inactive, capture().selfTimer)
        }
    }

    @Test
    fun selfTimerCancelled_withoutACountdown_putsNothingBack() {
        runTest {
            val delegate = createDelegate()
            val states = mutableListOf<ViewfinderCaptureState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                stateHolder.state.collect { state -> states += state.capture }
            }

            delegate.cancelSelfTimer()

            assertEquals(listOf(ViewfinderCaptureState()), states)
        }
    }

    private fun saveFailure(alreadyReported: Boolean): CapturedImageEvent {
        return CapturedImageEvent.SaveFailed(
            cause = ImageSaverException(ImageSaverException.Place.FILE_WRITE),
            alreadyReported = alreadyReported,
        )
    }

    private fun TestScope.collectEvents(
        delegate: ViewfinderCaptureDelegate,
    ): List<ViewfinderCaptureEvent> {
        val events = mutableListOf<ViewfinderCaptureEvent>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            delegate.captureEvents.collect { events += it }
        }

        return events
    }

    private fun capture(): ViewfinderCaptureState {
        return stateHolder.state.value.capture
    }

    private fun TestScope.createDelegate(): ViewfinderCaptureDelegate {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val delegate = ViewfinderCaptureDelegateImpl(
            pictureTaker = pictureTaker,
            selfTimer = selfTimer,
            capturePreviewImage = capturePreviewImage,
            storeCapturedPreview = storeCapturedPreview,
            notifyPictureSaveFailed = notifyPictureSaveFailed,
            applicationScope = backgroundScope,
            mainDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        delegate.bind(
            scope = immediateScope(),
            stateHolder = stateHolder,
        )
        backgroundScope.launch(dispatcher) {
            delegate.trackCapture()
        }
        delegate.onScreenCreated(
            ViewfinderHost(
                previewTarget = mockk(relaxed = true),
                previewFrames = mockk(relaxed = true),
                thumbnailSize = ThumbnailSize(width = 1, height = 2),
            ),
        )

        return delegate
    }

    private companion object {
        const val CAPTURE_ERROR_CODE = 2
        const val SAVE_FAILURE_STAGE = "FILE_WRITE"

        val FOREIGN_URI: Uri = Uri.parse("content://com.example.app/images/1")
        val ITEM = CapturedItem(CapturedItemType.IMAGE, "20260920_120000_000", Uri.EMPTY)
        val SELF_TIMER = 3.seconds
    }
}
