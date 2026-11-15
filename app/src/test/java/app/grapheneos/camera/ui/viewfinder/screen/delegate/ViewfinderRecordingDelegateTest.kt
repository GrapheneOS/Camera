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
import app.grapheneos.camera.testutil.collectEffects
import app.grapheneos.camera.testutil.viewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderRecordingEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.state.RecordingPhase
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewfinderRecordingDelegateTest {

    private val videoRecorder = mockk<VideoRecorder>(relaxed = true)

    private val recorderEvents = MutableSharedFlow<RecordedVideoEvent>()

    private val stateHolder = viewfinderStateHolder(mode = CameraMode.VIDEO)

    @Test
    fun aPauseBeforeTheRecordingStarts_survivesTheStart() {
        runTest {
            val delegate = createDelegate()

            delegate.requestRecording()
            delegate.setPaused(paused = true)
            recorderEvents.emit(RecordedVideoEvent.Started)

            assertEquals(
                ViewfinderRecordingState(
                    phase = RecordingPhase.RECORDING,
                    isPaused = true,
                ),
                recording(),
            )
        }
    }

    @Test
    fun recording_goesFromRequestedToStartedToStopped() {
        runTest {
            val delegate = createDelegate()

            delegate.requestRecording()
            assertEquals(RecordingPhase.STARTING, recording().phase)

            recorderEvents.emit(RecordedVideoEvent.Started)
            assertEquals(RecordingPhase.RECORDING, recording().phase)

            delegate.markStopped()
            assertEquals(RecordingPhase.IDLE, recording().phase)
        }
    }

    @Test
    fun markStopped_beforeTheRecordingStarted_returnsToIdle() {
        runTest {
            val delegate = createDelegate()

            delegate.requestRecording()
            delegate.markStopped()

            assertEquals(RecordingPhase.IDLE, recording().phase)
        }
    }

    @Test
    fun requestRecording_doesNotCarryOverThePreviousPauseOrMute() {
        runTest {
            val delegate = createDelegate()

            delegate.requestRecording()
            delegate.setPaused(paused = true)
            delegate.setMuted(muted = true)
            delegate.markStopped()
            delegate.requestRecording()

            assertFalse(recording().isPaused)
            assertFalse(recording().isMuted)
        }
    }

    @Test
    fun markStopped_forgetsEverythingTheRecordingHeld() {
        runTest {
            val delegate = createDelegate()

            recorderEvents.emit(RecordedVideoEvent.Started)
            delegate.setPaused(paused = true)
            delegate.setMuted(muted = true)
            recorderEvents.emit(RecordedVideoEvent.Progressed(duration = 42.seconds))
            delegate.markStopped()

            assertEquals(ViewfinderRecordingState(), recording())
        }
    }

    @Test
    fun prepareRecording_handsTheRecorderWhereToWriteAndWhetherItIsStillWanted() {
        runTest {
            val isStillWanted = slot<() -> Boolean>()
            val delegate = createDelegate()
            delegate.requestRecording()
            delegate.prepareRecording(
                includeLocation = true,
                outputUri = FOREIGN_URI,
            )

            coVerify(exactly = 1) {
                videoRecorder.prepare(
                    request = RecordVideoRequest(
                        foreignUri = FOREIGN_URI,
                        includeLocation = true,
                    ),
                    isStillWanted = capture(isStillWanted),
                )
            }
            assertTrue(isStillWanted.captured())

            delegate.markStopped()
            assertFalse(isStillWanted.captured())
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

            delegate.requestRecording()
            stateHolder.update { it.copy(settings = it.settings.copy(includeAudio = false)) }
            delegate.setMuted(muted = true)
            every { videoRecorder.startPaused(includeAudio = false) } returns 12
            delegate.startPreparedRecording()

            verify(exactly = 1) { videoRecorder.startPaused(includeAudio = false) }
            assertEquals(
                Effect.Recording.PlayStartSound(recordingId = 12, soundEnabled = true),
                effects.last(),
            )
        }
    }

    @Test
    fun startSoundPlayed_appliesThePauseAndMuteForThatRecording() {
        runTest {
            val delegate = createDelegate()

            delegate.requestRecording()
            delegate.setPaused(paused = true)
            delegate.setMuted(muted = true)
            delegate.onStartSoundPlayed(recordingId = 12)

            verify(exactly = 1) {
                videoRecorder.onStartSoundPlayed(
                    recordingId = 12,
                    paused = true,
                    muted = true,
                )
            }
        }
    }

    @Test
    fun requestRecording_locksTheOrientationItStartsIn() {
        runTest {
            val delegate = createDelegate()
            stateHolder.update { it.copy(deviceOrientation = DeviceOrientation.DEGREES_270) }

            delegate.requestRecording()
            stateHolder.update { it.copy(deviceOrientation = DeviceOrientation.DEGREES_0) }

            assertEquals(DeviceOrientation.DEGREES_270, recording().orientationAtStart)
        }
    }

    @Test
    fun setMuted_saysWhetherTheRecordingIsMutedNow() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.requestRecording()

            delegate.setMuted(muted = true)
            delegate.setMuted(muted = false)

            assertFalse(recording().isMuted)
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
    fun recorderEvents_reportTheReadyRecordingAndTrackTheDuration() {
        runTest {
            val events = collectEvents(createDelegate())

            recorderEvents.emit(RecordedVideoEvent.ReadyToStart)
            recorderEvents.emit(RecordedVideoEvent.Started)
            recorderEvents.emit(RecordedVideoEvent.Progressed(duration = 5.seconds))

            assertEquals(RecordingPhase.RECORDING, recording().phase)
            assertEquals(5.seconds, recording().duration)
            assertEquals(listOf(ViewfinderRecordingEvent.ReadyToStart), events)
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
                Effect.Recording.PlayStartSound(recordingId = 12, soundEnabled = false),
                effects.last(),
            )
        }
    }

    @Test
    fun anAbandonedRecording_stopsWithoutTheStopSound() {
        runTest {
            val delegate = createDelegate()
            val effects = collectEffects(stateHolder)
            delegate.requestRecording()

            recorderEvents.emit(RecordedVideoEvent.Abandoned)

            assertEquals(RecordingPhase.IDLE, recording().phase)
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun aRecordingThatKeepsItsContent_isSavingUntilItIsSaved() {
        runTest {
            createDelegate()
            val effects = collectEffects(stateHolder)
            recorderEvents.emit(RecordedVideoEvent.Started)

            recorderEvents.emit(RecordedVideoEvent.Finished(outcome = RecordingOutcome.Saved))
            assertEquals(RecordingPhase.IDLE, recording().phase)
            assertTrue(recording().isSaving)

            recorderEvents.emit(RecordedVideoEvent.Saved(uri = Uri.EMPTY, item = null))
            assertFalse(recording().isSaving)
            assertTrue(effects.isEmpty())
        }
    }

    @Test
    fun aRecordingBeingSaved_staysSavingWhileTheNextOneStartsAndStops() {
        runTest {
            val delegate = createDelegate()
            recorderEvents.emit(RecordedVideoEvent.Finished(outcome = RecordingOutcome.Saved))

            delegate.requestRecording()
            delegate.markStopped()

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
    fun pause_outsideARecording_isIgnored() {
        runTest {
            val delegate = createDelegate()

            delegate.setPaused(paused = true)

            assertFalse(recording().isPaused)
            verify(exactly = 0) { videoRecorder.setPaused(any()) }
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
    fun anUnusableOutput_isHandedOnAndStops() {
        runTest {
            val delegate = createDelegate()
            val events = collectEvents(delegate)
            val effects = collectEffects(stateHolder)
            delegate.requestRecording()

            recorderEvents.emit(RecordedVideoEvent.OutputUnavailable)

            assertEquals(RecordingPhase.IDLE, recording().phase)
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

            delegate.requestRecording()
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
        every { videoRecorder.events } returns recorderEvents

        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val delegate = ViewfinderRecordingDelegateImpl(
            videoRecorder = videoRecorder,
            applicationScope = backgroundScope,
            mainDispatcher = dispatcher,
        )

        delegate.bind(stateHolder)
        backgroundScope.launch(dispatcher) {
            delegate.trackRecorder()
        }

        return delegate
    }

    private companion object {
        val FOREIGN_URI: Uri = Uri.parse("content://com.example.app/videos/1")
        val ITEM = CapturedItem(CapturedItemType.VIDEO, "20260920_120000_000", Uri.EMPTY)
    }
}
