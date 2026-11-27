package app.grapheneos.camera.domain.capture.coordinator

import android.net.Uri
import app.grapheneos.camera.data.camera.model.RecordingEvent
import app.grapheneos.camera.data.camera.model.RecordingOutcome
import app.grapheneos.camera.data.camera.session.VideoRecordingSession
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.domain.capture.model.CaptureLocation
import app.grapheneos.camera.domain.capture.model.RecordVideoRequest
import app.grapheneos.camera.domain.capture.model.RecordedVideoEvent
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.domain.capture.usecase.CreateRecordingOutput
import app.grapheneos.camera.domain.capture.usecase.DiscardRecording
import app.grapheneos.camera.domain.capture.usecase.PublishRecording
import app.grapheneos.camera.domain.capture.usecase.ResolveCaptureLocation
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSound
import app.grapheneos.camera.testutil.recordingOutput
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.excludeRecords
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifySequence
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class VideoRecorderTest {

    private val recordingSession = mockk<VideoRecordingSession>(relaxed = true)
    private val createRecordingOutput = mockk<CreateRecordingOutput>()
    private val publishRecording = mockk<PublishRecording>()
    private val discardRecording = mockk<DiscardRecording>(relaxed = true)
    private val resolveCaptureLocation = mockk<ResolveCaptureLocation>()
    private val playCameraSound = mockk<PlayCameraSound>(relaxed = true)
    private val startSoundEnds = Channel<Unit>(capacity = Channel.UNLIMITED)
    private val playRecordingStartSound = mockk<PlayRecordingStartSound> {
        coEvery { this@mockk.invoke() } coAnswers { startSoundEnds.receive() }
    }
    private val capturedItemRepository = mockk<CapturedItemRepository>(relaxed = true) {
        every { storageLocation } returns flowOf(CapturedItemRepository.MEDIA_STORE_LOCATION)
    }

    private val output = recordingOutput(uri = Uri.EMPTY, dateString = "20260922_120000")

    private val nextOutput = recordingOutput(
        uri = Uri.parse("content://media/external/video/media/2"),
        dateString = "20260922_120100",
    )

    @Before
    fun setUp() {
        coEvery { createRecordingOutput(any(), any()) } returns output
        every { recordingSession.start(any(), any()) } returns true
        coEvery { publishRecording(any()) } returns true
        coEvery { resolveCaptureLocation(includeLocation = any()) } returns
            CaptureLocation.NotRequested
    }

    @Test
    fun prepare_withTheOutputReady_isReadyToStart() {
        runTest {
            val recorder = createRecorder()
            val events = collectEvents(recorder)

            recorder.prepare(REQUEST)

            assertEquals(listOf(RecordedVideoEvent.ReadyToStart), events)
        }
    }

    @Test
    fun prepare_withoutAnOutput_saysSo() {
        runTest {
            coEvery { createRecordingOutput(any(), any()) } returns null

            val recorder = createRecorder()
            val events = collectEvents(recorder)

            recorder.prepare(REQUEST)

            assertEquals(listOf(RecordedVideoEvent.OutputUnavailable), events)
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
        }
    }

    @Test
    fun stop_whileReadingStorageLocation_skipsOutputCreation() {
        runTest {
            val location = CompletableDeferred<String>()
            every { capturedItemRepository.storageLocation } returns flow { emit(location.await()) }
            val recorder = createRecorder()
            val events = collectEvents(recorder)
            recorder.prepare(REQUEST)

            recorder.stop()
            location.complete(CapturedItemRepository.MEDIA_STORE_LOCATION)

            coVerify(exactly = 0) { createRecordingOutput(any(), any()) }
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun stop_whileTheOutputIsCreated_abandonsTheRecording() {
        runTest {
            val outputCreated = CompletableDeferred<Unit>()
            coEvery { createRecordingOutput(any(), any()) } coAnswers {
                outputCreated.await()
                output
            }

            val recorder = createRecorder()
            val events = collectEvents(recorder)
            recorder.prepare(REQUEST)

            recorder.stop()
            assertEquals(VideoRecordingState.Idle, recorder.state.value)

            outputCreated.complete(Unit)

            coVerify(exactly = 1) { discardRecording(output) }
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun stop_whileTheOutputIsCreated_isNotUndoneByTheNextRecording() {
        runTest {
            val outputCreated = CompletableDeferred<Unit>()
            coEvery { createRecordingOutput(any(), any()) } coAnswers {
                outputCreated.await()
                output
            }

            val recorder = createRecorder()
            val events = collectEvents(recorder)
            recorder.prepare(REQUEST)
            recorder.stop()

            coEvery { createRecordingOutput(any(), any()) } returns nextOutput
            recorder.prepare(REQUEST)
            outputCreated.complete(Unit)

            coVerify(exactly = 1) { discardRecording(output) }
            coVerify(exactly = 0) { discardRecording(nextOutput) }
            assertEquals(listOf(RecordedVideoEvent.ReadyToStart), events)
        }
    }

    @Test
    fun cancelledPreparation_doesNotReportALateLocationFailure() {
        runTest {
            val location = CompletableDeferred<CaptureLocation>()
            coEvery { resolveCaptureLocation(true) } coAnswers { location.await() }
            val recorder = createRecorder()
            val events = collectEvents(recorder)
            recorder.prepare(REQUEST.copy(includeLocation = true))

            recorder.stop()
            location.complete(CaptureLocation.Unavailable)

            assertTrue(events.isEmpty())
            coVerify(exactly = 1) { discardRecording(output) }
        }
    }

    @Test
    fun prepare_withoutALocationFix_saysSoAndStillGetsReady() {
        runTest {
            coEvery { resolveCaptureLocation(includeLocation = true) } returns
                CaptureLocation.Unavailable

            val recorder = createRecorder()
            val events = collectEvents(recorder)

            recorder.prepare(REQUEST.copy(includeLocation = true))

            assertEquals(
                listOf(
                    RecordedVideoEvent.LocationUnavailable,
                    RecordedVideoEvent.ReadyToStart,
                ),
                events,
            )
        }
    }

    @Test
    fun start_startsWithRequestedAudioPausedForTheStartSound() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)

            recorder.start(includeAudio = true)

            coVerify(exactly = 1) { playRecordingStartSound() }
            verifySequence {
                recordingSession.start(match { it.includeAudio }, any())
                recordingSession.setPaused(true)
            }
        }
    }

    @Test
    fun startSoundEnding_resumesTheRecording() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)
            recorder.start(includeAudio = false)
            verify(exactly = 0) { recordingSession.setPaused(false) }

            endStartSound()

            verify(exactly = 1) { recordingSession.setPaused(false) }
        }
    }

    @Test
    fun lateStartSound_fromCancelledRecording_cannotResumeNextRecording() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)
            recorder.start(includeAudio = true)
            recorder.stop()

            recorder.prepare(REQUEST)
            recorder.start(includeAudio = true)
            endStartSound()

            verify(exactly = 0) { recordingSession.setPaused(false) }
            verify(exactly = 0) { recordingSession.setMuted(false) }

            endStartSound()

            verify(exactly = 1) { recordingSession.setPaused(false) }
        }
    }

    @Test
    fun startSoundPlayed_appliesThePauseAndMuteChosenDuringTheSound() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)
            recorder.start(includeAudio = true)

            recorder.setPaused(paused = true)
            recorder.setMuted(muted = true)
            verify(exactly = 0) { recordingSession.setMuted(any()) }

            endStartSound()

            verify(exactly = 1) { recordingSession.setMuted(true) }
            verify(exactly = 0) { recordingSession.setPaused(false) }
        }
    }

    @Test
    fun start_withNoCameraToRecordWith_throwsTheOutputAway() {
        runTest {
            every { recordingSession.start(any(), any()) } returns false

            val recorder = createRecorder()
            recorder.prepare(REQUEST)

            recorder.start(includeAudio = false)

            coVerify(exactly = 0) { playRecordingStartSound() }
            coVerify(exactly = 1) { discardRecording(output) }
            verify(exactly = 0) { recordingSession.setMuted(any()) }
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
        }
    }

    @Test
    fun stop_beforeTheRecordingStarted_throwsTheOutputAway() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)

            recorder.stop()

            coVerify(exactly = 1) { discardRecording(output) }
            verify(exactly = 0) { recordingSession.stop() }
            coVerify(exactly = 0) { playCameraSound(CameraSound.RECORDING_STOP) }
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
        }
    }

    @Test
    fun stop_whileHeldForTheStartSound_abandonsTheRecordingAndThrowsItsOutputAway() {
        runTest {
            val onEvent = slot<(RecordingEvent) -> Unit>()
            every { recordingSession.start(any(), capture(onEvent)) } returns true
            val recorder = createRecorder()
            val events = collectEvents(recorder)
            recorder.prepare(REQUEST)
            recorder.start(includeAudio = false)

            recorder.stop()
            verify(exactly = 1) { recordingSession.stop() }
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
            onEvent.captured(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            coVerify(exactly = 1) { discardRecording(output) }
            coVerify(exactly = 0) { publishRecording(any()) }
            coVerify(exactly = 0) { playCameraSound(CameraSound.RECORDING_STOP) }
            assertTrue(events.none { it is RecordedVideoEvent.Finished })
        }
    }

    @Test
    fun finalized_handsBackTheRecordingForTheGallery() {
        runTest {
            val recorder = createRecorder()
            val events = collectEvents(recorder)
            val onEvent = startRecording(recorder)

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            val saved = events.filterIsInstance<RecordedVideoEvent.Saved>().single()
            assertEquals(output.uri, saved.item?.uri)
        }
    }

    @Test
    fun finalized_isIdleOnceAnOutputPublishedWithoutWaitingIsSaved() {
        runTest {
            val recorder = createRecorder()
            val statesWhenSaved = mutableListOf<VideoRecordingState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                recorder.events.collect { event ->
                    if (event is RecordedVideoEvent.Saved) {
                        statesWhenSaved += recorder.state.value
                    }
                }
            }
            val onEvent = startRecording(recorder)

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            assertEquals(listOf(VideoRecordingState.Idle), statesWhenSaved)
        }
    }

    @Test
    fun finalized_storesTheRecordingAsTheLastCaptureWithNobodyListening() {
        runTest {
            val recorder = createRecorder()
            val onEvent = startRecording(recorder)

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            val stored = slot<CapturedItem>()
            coVerify(exactly = 1) { capturedItemRepository.saveLastCapturedItem(capture(stored)) }
            assertEquals(output.uri, stored.captured.uri)
        }
    }

    @Test
    fun finalized_playsTheStopSoundWithNobodyListening() {
        runTest {
            val recorder = createRecorder()
            val onEvent = startRecording(recorder)

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.NothingPlayableWritten))

            coVerify(exactly = 1) { playCameraSound(CameraSound.RECORDING_STOP) }
        }
    }

    @Test
    fun finalized_thatCannotPublish_saysSoAndDoesNotHandItOver() {
        runTest {
            coEvery { publishRecording(any()) } returns false

            val recorder = createRecorder()
            val events = collectEvents(recorder)
            val onEvent = startRecording(recorder)

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            assertTrue(RecordedVideoEvent.SaveFailed in events)
            assertFalse(events.any { it is RecordedVideoEvent.Saved })
            coVerify(exactly = 0) { capturedItemRepository.saveLastCapturedItem(any()) }
            coVerify(exactly = 0) { discardRecording(any()) }
        }
    }

    @Test
    fun finalized_withNothingPlayable_throwsTheOutputAway() {
        runTest {
            val recorder = createRecorder()
            val onEvent = startRecording(recorder)

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.NothingPlayableWritten))

            coVerify(exactly = 1) { discardRecording(output) }
            coVerify(exactly = 0) { publishRecording(any()) }
        }
    }

    @Test
    fun finalized_afterAnInterruption_keepsWhatWasWritten() {
        runTest {
            val recorder = createRecorder()
            val onEvent = startRecording(recorder)

            onEvent(
                RecordingEvent.Finalized(
                    outcome = RecordingOutcome.Interrupted(errorCode = 7, hasContent = true),
                ),
            )

            coVerify(exactly = 1) { publishRecording(output) }
        }
    }

    @Test
    fun finalized_afterAnInterruptionBeforeAnythingWasWritten_throwsTheOutputAway() {
        runTest {
            val recorder = createRecorder()
            val onEvent = startRecording(recorder)

            onEvent(
                RecordingEvent.Finalized(
                    outcome = RecordingOutcome.Interrupted(errorCode = 7, hasContent = false),
                ),
            )

            coVerify(exactly = 1) { discardRecording(output) }
        }
    }

    @Test
    fun aStoppedRecording_holdsTheNextOneBackUntilItIsFinalized() {
        runTest {
            coEvery { createRecordingOutput(any(), any()) } returnsMany listOf(output, nextOutput)

            val recorder = createRecorder()
            val events = collectEvents(recorder)
            val onEvent = startRecording(recorder)
            recorder.stop()

            assertFalse(recorder.prepare(REQUEST))

            onEvent(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            assertTrue(RecordedVideoEvent.Finished(outcome = RecordingOutcome.Saved) in events)
            assertTrue(recorder.prepare(REQUEST))
            coVerify(exactly = 1) { publishRecording(output) }
            coVerify(exactly = 0) { publishRecording(nextOutput) }
        }
    }

    @Test
    fun twoRecordingsInARow_staySavingUntilBothArePublished() {
        runTest {
            val firstPublished = CompletableDeferred<Boolean>()
            val secondPublished = CompletableDeferred<Boolean>()
            coEvery { createRecordingOutput(any(), any()) } returnsMany listOf(output, nextOutput)
            coEvery { publishRecording(output) } coAnswers { firstPublished.await() }
            coEvery { publishRecording(nextOutput) } coAnswers { secondPublished.await() }
            val recorder = createRecorder()

            startRecording(recorder)(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))
            assertTrue(recorder.isSaving.value)
            startRecording(recorder)(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))

            firstPublished.complete(true)
            assertTrue(recorder.isSaving.value)

            secondPublished.complete(false)
            assertFalse(recorder.isSaving.value)
        }
    }

    @Test
    fun aRecordingWithNothingToKeep_isNeverSaving() {
        runTest {
            val recorder = createRecorder()

            startRecording(recorder)(
                RecordingEvent.Finalized(outcome = RecordingOutcome.NothingPlayableWritten),
            )

            assertFalse(recorder.isSaving.value)
        }
    }

    @Test
    fun prepare_whileAnotherRecordingStarts_isRejectedAtOnce() {
        runTest {
            val outputCreated = CompletableDeferred<Unit>()
            coEvery { createRecordingOutput(any(), any()) } coAnswers {
                outputCreated.await()
                output
            }
            val recorder = createRecorder()

            assertTrue(recorder.prepare(REQUEST))
            assertFalse(recorder.prepare(REQUEST))
            outputCreated.complete(Unit)

            coVerify(exactly = 1) { createRecordingOutput(any(), any()) }
        }
    }

    @Test
    fun state_followsARecordingFromItsPreparationToItsFinalization() {
        runTest {
            val onEvent = slot<(RecordingEvent) -> Unit>()
            every { recordingSession.start(any(), capture(onEvent)) } returns true
            val recorder = createRecorder()
            assertEquals(VideoRecordingState.Idle, recorder.state.value)

            recorder.prepare(REQUEST)
            recorder.setPaused(paused = true)
            recorder.setMuted(muted = true)
            assertEquals(
                VideoRecordingState.Starting(
                    isPaused = true,
                    audio = RecordingAudio.MUTED,
                ),
                recorder.state.value,
            )

            recorder.start(includeAudio = true)
            onEvent.captured(RecordingEvent.Started)
            onEvent.captured(RecordingEvent.Progressed(recordedDurationNanos = FIVE_SECONDS_NANOS))
            assertEquals(
                VideoRecordingState.Recording(
                    isPaused = true,
                    audio = RecordingAudio.MUTED,
                    duration = 5.seconds,
                ),
                recorder.state.value,
            )

            onEvent.captured(RecordingEvent.Finalized(outcome = RecordingOutcome.Saved))
            assertEquals(VideoRecordingState.Idle, recorder.state.value)
        }
    }

    @Test
    fun aRecordingStartedWithoutAudio_hasNoAudioToMute() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)
            recorder.setMuted(muted = true)

            recorder.start(includeAudio = false)
            recorder.setMuted(muted = false)

            assertEquals(
                VideoRecordingState.Starting(audio = RecordingAudio.NONE),
                recorder.state.value,
            )
        }
    }

    @Test
    fun aNewRecording_doesNotInheritThePreviousPauseOrMute() {
        runTest {
            val recorder = createRecorder()
            recorder.prepare(REQUEST)
            recorder.setPaused(paused = true)
            recorder.setMuted(muted = true)
            recorder.stop()

            recorder.prepare(REQUEST)

            assertEquals(VideoRecordingState.Starting(), recorder.state.value)
        }
    }

    @Test
    fun pauseAndMute_withoutARecording_areIgnored() {
        runTest {
            val recorder = createRecorder()

            recorder.setPaused(paused = true)
            recorder.setMuted(muted = true)

            assertEquals(VideoRecordingState.Idle, recorder.state.value)
            verify(exactly = 0) { recordingSession.setPaused(any()) }
            verify(exactly = 0) { recordingSession.setMuted(any()) }
        }
    }

    private fun startRecording(recorder: VideoRecorder): (RecordingEvent) -> Unit {
        val onEvent = slot<(RecordingEvent) -> Unit>()
        every { recordingSession.start(any(), capture(onEvent)) } returns true

        recorder.prepare(REQUEST)
        recorder.start(includeAudio = false)
        endStartSound()

        return onEvent.captured
    }

    private fun endStartSound() {
        startSoundEnds.trySend(Unit)
    }

    private fun TestScope.collectEvents(recorder: VideoRecorder): MutableList<RecordedVideoEvent> {
        val events = mutableListOf<RecordedVideoEvent>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            recorder.events.collect { events += it }
        }

        return events
    }

    private fun TestScope.createRecorder(): VideoRecorder {
        excludeRecords { recordingSession.isLightEnabled }

        return VideoRecorderImpl(
            recordingSession = recordingSession,
            createRecordingOutput = createRecordingOutput,
            publishRecording = publishRecording,
            discardRecording = discardRecording,
            resolveCaptureLocation = resolveCaptureLocation,
            playCameraSound = playCameraSound,
            playRecordingStartSound = playRecordingStartSound,
            capturedItemRepository = capturedItemRepository,
            applicationScope = backgroundScope,
            mainDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val FIVE_SECONDS_NANOS = 5_000_000_000L

        val REQUEST = RecordVideoRequest(
            foreignUri = null,
            includeLocation = false,
        )
    }
}
