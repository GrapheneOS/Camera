package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.net.Uri
import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.RecordingOutcome
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.domain.capture.coordinator.VideoRecorder
import app.grapheneos.camera.domain.capture.model.RecordVideoRequest
import app.grapheneos.camera.domain.capture.model.RecordedVideoEvent
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.testutil.collectEffects
import app.grapheneos.camera.testutil.viewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderRecordingEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class ViewfinderRecordingDelegateTest {

    private val recorderState = MutableStateFlow<VideoRecordingState>(VideoRecordingState.Idle)
    private val recorderEvents = MutableSharedFlow<RecordedVideoEvent>()

    private val videoRecorder = mockk<VideoRecorder>(relaxed = true) {
        every { state } returns recorderState
        every { events } returns recorderEvents
        every { prepare(any()) } answers {
            recorderState.value = VideoRecordingState.Starting()
            true
        }
    }

    private val stateHolder = viewfinderStateHolder(mode = CameraMode.VIDEO)

    @Test
    fun theRecordersState_isWhatTheViewfinderShows() {
        runTest {
            createDelegate()
            val recording = VideoRecordingState.Recording(
                isPaused = true,
                isMuted = true,
                duration = 5.seconds,
            )

            recorderState.value = recording

            assertEquals(ViewfinderRecordingState(operation = recording), recording())
        }
    }

    @Test
    fun prepareRecording_handsTheRecorderWhereToWriteAndStartsAtOnce() {
        runTest {
            val delegate = createDelegate()

            delegate.prepareRecording(
                includeLocation = true,
                outputUri = FOREIGN_URI,
            )

            verify(exactly = 1) {
                videoRecorder.prepare(
                    RecordVideoRequest(
                        foreignUri = FOREIGN_URI,
                        includeLocation = true,
                    ),
                )
            }
            assertEquals(VideoRecordingState.Starting(), recording().operation)
        }
    }

    @Test
    fun prepareRecording_locksTheOrientationItStartsInUntilTheRecorderIsIdle() {
        runTest {
            val delegate = createDelegate()
            stateHolder.update { it.copy(deviceOrientation = DeviceOrientation.DEGREES_270) }

            delegate.prepareRecording(
                includeLocation = false,
                outputUri = null,
            )
            stateHolder.update { it.copy(deviceOrientation = DeviceOrientation.DEGREES_0) }
            assertEquals(DeviceOrientation.DEGREES_270, recording().orientationAtStart)

            recorderState.value = VideoRecordingState.Idle
            assertNull(recording().orientationAtStart)
        }
    }

    @Test
    fun prepareRecording_turnedDownByTheRecorder_keepsTheOrientationOfTheRunningOne() {
        runTest {
            val delegate = createDelegate()
            stateHolder.update { it.copy(deviceOrientation = DeviceOrientation.DEGREES_270) }
            delegate.prepareRecording(
                includeLocation = false,
                outputUri = null,
            )
            every { videoRecorder.prepare(any()) } returns false
            stateHolder.update { it.copy(deviceOrientation = DeviceOrientation.DEGREES_0) }

            delegate.prepareRecording(
                includeLocation = false,
                outputUri = null,
            )

            assertEquals(DeviceOrientation.DEGREES_270, recording().orientationAtStart)
        }
    }

    @Test
    fun requestStop_reachesTheRecorder() {
        runTest {
            val delegate = createDelegate()
            every { videoRecorder.stop() } answers {
                recorderState.value = VideoRecordingState.Idle
            }
            delegate.prepareRecording(
                includeLocation = false,
                outputUri = null,
            )

            delegate.requestStop()

            assertEquals(ViewfinderRecordingState(), recording())
        }
    }

    @Test
    fun retry_isTakenOnlyOnce() {
        runTest {
            val delegate = createDelegate()

            delegate.retryOnceStreaming()

            assertTrue(delegate.takeRetry())
            assertFalse(delegate.takeRetry())
        }
    }

    @Test
    fun startPreparedRecording_requestsTheStartSoundForTheRecording() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            stateHolder.update { it.copy(settings = it.settings.copy(includeAudio = false)) }
            every { videoRecorder.startPaused(includeAudio = false) } returns 12

            delegate.startPreparedRecording()

            verify(exactly = 1) { videoRecorder.startPaused(includeAudio = false) }
            assertEquals(
                listOf(Effect.Recording.PlayStartSound(recordingId = 12, soundEnabled = true)),
                effects,
            )
        }
    }

    @Test
    fun startPreparedRecording_withCameraSoundsOff_startsSilently() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            stateHolder.update { it.copy(settings = CameraSettings(enableCameraSounds = false)) }
            every { videoRecorder.startPaused(includeAudio = any()) } returns 12

            delegate.startPreparedRecording()

            assertEquals(
                listOf(Effect.Recording.PlayStartSound(recordingId = 12, soundEnabled = false)),
                effects,
            )
        }
    }

    @Test
    fun startPreparedRecording_thatDoesNotStart_playsNoSound() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            every { videoRecorder.startPaused(includeAudio = any()) } returns null

            delegate.startPreparedRecording()

            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun setMuted_saysWhetherTheRecordingIsMutedNow() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            recorderState.value = VideoRecordingState.Starting()

            delegate.setMuted(muted = true)
            delegate.setMuted(muted = false)

            verifyOrder {
                videoRecorder.setMuted(true)
                videoRecorder.setMuted(false)
            }
            assertEquals(
                listOf(
                    Effect.ShowMessage(R.string.video_audio_recording_muted),
                    Effect.ShowMessage(R.string.video_audio_recording_unmuted),
                ),
                effects,
            )
        }
    }

    @Test
    fun setMuted_outsideARecording_isIgnored() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)

            delegate.setMuted(muted = true)

            verify(exactly = 0) { videoRecorder.setMuted(any()) }
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun pauseAndTheStartSound_reachTheRecorder() {
        runTest {
            val delegate = createDelegate()

            delegate.setPaused(paused = true)
            delegate.onStartSoundPlayed(recordingId = 12)

            verifyOrder {
                videoRecorder.setPaused(true)
                videoRecorder.onStartSoundPlayed(12)
            }
        }
    }

    @Test
    fun readyToStart_isHandedOn() {
        runTest {
            val events = collectEvents(createDelegate())

            recorderEvents.emit(RecordedVideoEvent.ReadyToStart)

            assertEquals(listOf(ViewfinderRecordingEvent.ReadyToStart), events)
        }
    }

    @Test
    fun anAbandonedRecording_stopsWithoutAWord() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)
            recorderState.value = VideoRecordingState.Starting()

            recorderState.value = VideoRecordingState.Idle

            assertEquals(ViewfinderRecordingState(), recording())
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun aRecordingThatKeepsItsContent_isSavingUntilItIsSaved() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)
            recorderState.value = VideoRecordingState.Recording()

            recorderState.value = VideoRecordingState.Idle
            recorderEvents.emit(RecordedVideoEvent.Finished(outcome = RecordingOutcome.Saved))
            assertEquals(ViewfinderRecordingState(isSaving = true), recording())

            recorderEvents.emit(RecordedVideoEvent.Saved(uri = Uri.EMPTY, item = null))
            assertFalse(recording().isSaving)
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun aRecordingBeingSaved_staysSavingWhileTheNextOneStartsAndStops() {
        runTest {
            createDelegate()
            recorderEvents.emit(RecordedVideoEvent.Finished(outcome = RecordingOutcome.Saved))

            recorderState.value = VideoRecordingState.Starting()
            recorderState.value = VideoRecordingState.Idle

            assertTrue(recording().isSaving)
        }
    }

    @Test
    fun aRecordingTooShortToPlay_isNeverSavingAndSaysSo() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)

            recorderEvents.emit(
                RecordedVideoEvent.Finished(outcome = RecordingOutcome.NothingPlayableWritten),
            )

            assertFalse(recording().isSaving)
            assertTrue(Effect.ShowMessage(R.string.recording_too_short_to_be_saved) in effects)
        }
    }

    @Test
    fun anInterruptedRecording_saysSo() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)

            recorderEvents.emit(
                RecordedVideoEvent.Finished(
                    outcome = RecordingOutcome.Interrupted(errorCode = 7, hasContent = true),
                ),
            )

            assertTrue(Effect.Recording.Interrupted(errorCode = 7) in effects)
        }
    }

    @Test
    fun anUnusableOutput_inACaptureSession_leavesTheStorageLocationAlone() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            stateHolder.update { it.copy(isCaptureSession = true) }

            recorderEvents.emit(RecordedVideoEvent.OutputUnavailable)

            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun anUnusableOutput_isHandedOnAndSaidSo() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            val effects = collectEffects(stateHolder)

            recorderEvents.emit(RecordedVideoEvent.OutputUnavailable)

            assertEquals(listOf(ViewfinderRecordingEvent.OutputUnavailable), events)
            assertEquals(
                listOf(Effect.ShowMessage(R.string.unable_to_access_output_file)),
                effects,
            )
        }
    }

    @Test
    fun aSavedRecording_handsItsItemOnWithoutAReview() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            val effects = collectEffects(stateHolder)

            recorderEvents.emit(RecordedVideoEvent.Saved(uri = Uri.EMPTY, item = ITEM))

            assertEquals(listOf(ViewfinderRecordingEvent.Saved(ITEM)), events)
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun aSavedRecording_inACaptureSession_becomesTheCaptureResult() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            stateHolder.update { state -> state.copy(isCaptureSession = true) }

            recorderEvents.emit(RecordedVideoEvent.Saved(uri = Uri.EMPTY, item = null))

            assertEquals(
                listOf(ViewfinderRecordingEvent.CaptureResultSaved(uri = Uri.EMPTY)),
                events,
            )
        }
    }

    @Test
    fun aSavedRecording_inACaptureSession_isNotShownOverTheNextOne() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            stateHolder.update { state -> state.copy(isCaptureSession = true) }

            recorderState.value = VideoRecordingState.Starting()
            recorderEvents.emit(RecordedVideoEvent.Saved(uri = Uri.EMPTY, item = null))

            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun aRecordingThatCannotBeSaved_isNoLongerSaving() {
        runTest {
            createDelegate()
            recorderEvents.emit(RecordedVideoEvent.Finished(outcome = RecordingOutcome.Saved))

            recorderEvents.emit(RecordedVideoEvent.SaveFailed)

            assertFalse(recording().isSaving)
        }
    }

    @Test
    fun recorderLocationAndSaveFailures_saySo() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)

            recorderEvents.emit(RecordedVideoEvent.LocationUnavailable)
            recorderEvents.emit(RecordedVideoEvent.SaveFailed)

            assertEquals(
                listOf(
                    Effect.ShowMessage(R.string.location_unavailable),
                    Effect.ShowMessage(R.string.unable_to_save_video),
                ),
                effects,
            )
        }
    }

    private fun recording(): ViewfinderRecordingState {
        return stateHolder.state.value.recording
    }

    private fun TestScope.collectEvents(
        delegate: ViewfinderRecordingDelegate,
    ): List<ViewfinderRecordingEvent> {
        val events = mutableListOf<ViewfinderRecordingEvent>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            delegate.recordingEvents.collect { events += it }
        }

        return events
    }

    private fun TestScope.createDelegate(): ViewfinderRecordingDelegate {
        val delegate = ViewfinderRecordingDelegateImpl(videoRecorder = videoRecorder)

        delegate.bind(stateHolder)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            delegate.trackRecorder()
        }

        return delegate
    }

    private companion object {
        val FOREIGN_URI: Uri = Uri.parse("content://com.example.app/videos/1")
        val ITEM = CapturedItem(CapturedItemType.VIDEO, "20260920_120000_000", Uri.EMPTY)
    }
}
