package app.grapheneos.camera.domain.capture.coordinator

import android.location.Location
import android.util.Log
import app.grapheneos.camera.data.camera.model.RecordingEvent
import app.grapheneos.camera.data.camera.model.RecordingOutcome
import app.grapheneos.camera.data.camera.model.RecordingRequest
import app.grapheneos.camera.data.camera.session.VideoRecordingSession
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.domain.capture.model.CaptureLocation
import app.grapheneos.camera.domain.capture.model.RecordVideoRequest
import app.grapheneos.camera.domain.capture.model.RecordedVideoEvent
import app.grapheneos.camera.domain.capture.model.RecordingAudio
import app.grapheneos.camera.domain.capture.model.RecordingOutput
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.domain.capture.usecase.CreateRecordingOutput
import app.grapheneos.camera.domain.capture.usecase.DiscardRecording
import app.grapheneos.camera.domain.capture.usecase.PublishRecording
import app.grapheneos.camera.domain.capture.usecase.ResolveCaptureLocation
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface VideoRecorder {

    val state: StateFlow<VideoRecordingState>

    /** True while a finished recording is still being published, whatever the next one is doing. */
    val isSaving: StateFlow<Boolean>

    /** A light switched on for the recording under way; it goes out with the recording. */
    val isLightEnabled: StateFlow<Boolean>

    val events: Flow<RecordedVideoEvent>

    /** Returns false, and prepares nothing, while another recording is underway. */
    fun prepare(request: RecordVideoRequest): Boolean

    /** Returns the recording ID to pass to [onStartSoundPlayed], or null if it did not start. */
    fun startPaused(includeAudio: Boolean): Int?

    fun onStartSoundPlayed(recordingId: Int)

    fun setPaused(paused: Boolean)

    fun setMuted(muted: Boolean)

    fun stop()
}

internal class VideoRecorderImpl @Inject constructor(
    private val recordingSession: VideoRecordingSession,
    private val createRecordingOutput: CreateRecordingOutput,
    private val publishRecording: PublishRecording,
    private val discardRecording: DiscardRecording,
    private val resolveCaptureLocation: ResolveCaptureLocation,
    private val playCameraSound: PlayCameraSound,
    private val capturedItemRepository: CapturedItemRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
) : VideoRecorder {

    private val _state = MutableStateFlow<VideoRecordingState>(VideoRecordingState.Idle)
    override val state: StateFlow<VideoRecordingState> = _state.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    override val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    override val isLightEnabled: StateFlow<Boolean> = recordingSession.isLightEnabled

    private val _events = Channel<RecordedVideoEvent>(capacity = Channel.BUFFERED)
    override val events: Flow<RecordedVideoEvent> = _events.receiveAsFlow()

    private var savingRecordings = 0
    private var lastRecordingId = 0
    private var preparingRecordingId: Int? = null
    private var pendingRecording: PendingRecording? = null

    override fun prepare(request: RecordVideoRequest): Boolean {
        if (_state.value != VideoRecordingState.Idle) return false

        val recordingId = ++lastRecordingId
        preparingRecordingId = recordingId
        _state.value = VideoRecordingState.Starting()

        applicationScope.launch(mainDispatcher) {
            prepareOutput(
                recordingId = recordingId,
                request = request,
            )
        }

        return true
    }

    private suspend fun prepareOutput(
        recordingId: Int,
        request: RecordVideoRequest,
    ) {
        val storageLocation = capturedItemRepository.storageLocation.first()
        if (recordingId != preparingRecordingId) return

        val output = createRecordingOutput(
            storageLocation = storageLocation,
            foreignUri = request.foreignUri,
        )
        val location = output?.let { resolveCaptureLocation(request.includeLocation) }
        val isCurrent = recordingId == preparingRecordingId

        if (isCurrent) {
            preparingRecordingId = null
        }

        when {
            !isCurrent -> output?.let { discard(it) }

            output == null -> {
                _state.value = VideoRecordingState.Idle
                _events.trySend(RecordedVideoEvent.OutputUnavailable)
            }

            else -> {
                if (location == CaptureLocation.Unavailable) {
                    _events.trySend(RecordedVideoEvent.LocationUnavailable)
                }
                pendingRecording = PendingRecording(
                    id = recordingId,
                    output = output,
                    location = (location as? CaptureLocation.Found)?.location,
                )
                _events.trySend(RecordedVideoEvent.ReadyToStart)
            }
        }
    }

    override fun startPaused(includeAudio: Boolean): Int? {
        val pending = pendingRecording?.takeIf { it.phase == Phase.PREPARED } ?: return null

        if (!includeAudio) {
            markWithoutAudio()
        }

        val isSessionStarted = recordingSession.start(
            request = RecordingRequest(
                fileDescriptor = pending.output.fileDescriptor,
                location = pending.location,
                includeAudio = includeAudio,
            ),
            onEvent = { event ->
                onRecordingEvent(
                    recording = pending,
                    event = event,
                )
            },
        )

        return when {
            isSessionStarted -> {
                pending.phase = Phase.WAITING_FOR_SOUND
                recordingSession.setPaused(true)
                // CameraX duplicates the output descriptor when the recording starts.
                closeOutput(pending.output)
                pending.id
            }

            else -> {
                abandon(pending)
                null
            }
        }
    }

    override fun onStartSoundPlayed(recordingId: Int) {
        val pending = pendingRecording?.takeIf { pending ->
            pending.id == recordingId && pending.phase == Phase.WAITING_FOR_SOUND
        }
        val active = _state.value as? VideoRecordingState.Active

        if (pending == null || active == null) return

        pending.phase = Phase.STARTED
        recordingSession.setMuted(active.audio == RecordingAudio.MUTED)

        if (!active.isPaused) {
            recordingSession.setPaused(false)
        }
    }

    override fun setPaused(paused: Boolean) {
        _state.update { state ->
            when (state) {
                is VideoRecordingState.Idle -> state
                is VideoRecordingState.Starting -> state.copy(isPaused = paused)
                is VideoRecordingState.Recording -> state.copy(isPaused = paused)
            }
        }

        if (pendingRecording?.phase == Phase.STARTED) {
            recordingSession.setPaused(paused)
        }
    }

    override fun setMuted(muted: Boolean) {
        _state.update { state ->
            when (state) {
                is VideoRecordingState.Idle -> state
                is VideoRecordingState.Starting -> state.copy(audio = state.audio.withMuted(muted))
                is VideoRecordingState.Recording -> state.copy(audio = state.audio.withMuted(muted))
            }
        }

        if (pendingRecording?.phase == Phase.STARTED) {
            recordingSession.setMuted(muted)
        }
    }

    override fun stop() {
        val pending = pendingRecording

        when {
            pending == null -> abandonPreparation()
            pending.phase == Phase.PREPARED -> abandon(pending)
            pending.phase == Phase.WAITING_FOR_SOUND -> cancelBeforeStartSoundEnds(pending)
            else -> recordingSession.stop()
        }
    }

    private fun cancelBeforeStartSoundEnds(pending: PendingRecording) {
        pending.phase = Phase.CANCELLED
        pendingRecording = null
        recordingSession.stop()
        _state.value = VideoRecordingState.Idle
    }

    private fun abandon(pending: PendingRecording) {
        pendingRecording = null
        discard(pending.output)
        _state.value = VideoRecordingState.Idle
    }

    private fun onRecordingEvent(
        recording: PendingRecording,
        event: RecordingEvent,
    ) {
        val isCurrent = recording === pendingRecording

        when (event) {
            is RecordingEvent.Started -> if (isCurrent) {
                markStarted()
            }

            is RecordingEvent.Progressed -> if (isCurrent) {
                setDuration(event.recordedDurationNanos.nanoseconds)
            }

            is RecordingEvent.Finalized -> finish(
                recording = recording,
                outcome = event.outcome,
            )
        }
    }

    private fun markWithoutAudio() {
        _state.update { state ->
            when (state) {
                is VideoRecordingState.Starting -> state.copy(audio = RecordingAudio.NONE)
                else -> state
            }
        }
    }

    private fun markStarted() {
        _state.update { state ->
            when (state) {
                is VideoRecordingState.Starting -> VideoRecordingState.Recording(
                    isPaused = state.isPaused,
                    audio = state.audio,
                )

                else -> state
            }
        }
    }

    private fun setDuration(duration: Duration) {
        _state.update { state ->
            when (state) {
                is VideoRecordingState.Recording -> state.copy(duration = duration)
                else -> state
            }
        }
    }

    private fun finish(
        recording: PendingRecording,
        outcome: RecordingOutcome,
    ) {
        when {
            recording.phase == Phase.CANCELLED -> {
                discardOutput(recording.output)
            }

            outcome.keepsContent() -> {
                playStopSound()
                save(recording.output)
            }

            else -> {
                playStopSound()
                discardOutput(recording.output)
            }
        }

        if (recording === pendingRecording) {
            pendingRecording = null
            _state.value = VideoRecordingState.Idle
            _events.trySend(RecordedVideoEvent.Finished(outcome = outcome))
        }
    }

    private fun playStopSound() {
        applicationScope.launch(mainDispatcher) {
            playCameraSound(CameraSound.RECORDING_STOP)
        }
    }

    private fun abandonPreparation() {
        if (preparingRecordingId == null) return

        preparingRecordingId = null
        _state.value = VideoRecordingState.Idle
    }

    private fun save(output: RecordingOutput) {
        updateSaving(change = 1)

        applicationScope.launch(mainDispatcher) {
            val isPublished = try {
                publishRecording(output)
            } finally {
                updateSaving(change = -1)
            }

            if (!isPublished) {
                _events.trySend(RecordedVideoEvent.SaveFailed)
                return@launch
            }

            val item = capturedItem(output)

            _events.trySend(
                RecordedVideoEvent.Saved(
                    uri = output.uri,
                    item = item,
                ),
            )

            item?.let { storeLastCapturedItem(it) }
        }
    }

    private suspend fun storeLastCapturedItem(item: CapturedItem) {
        try {
            capturedItemRepository.saveLastCapturedItem(item)
        } catch (e: IOException) {
            Log.e(TAG, "unable to store the last captured item", e)
        }
    }

    private fun capturedItem(output: RecordingOutput): CapturedItem? {
        if (!output.isOwnFile) return null

        return CapturedItem(
            type = CapturedItemType.VIDEO,
            dateString = output.dateString,
            uri = output.uri,
        )
    }

    private fun updateSaving(change: Int) {
        savingRecordings += change
        _isSaving.value = savingRecordings > 0
    }

    private fun discardOutput(output: RecordingOutput) {
        applicationScope.launch(mainDispatcher) {
            discardRecording(output)
        }
    }

    private fun discard(output: RecordingOutput) {
        closeOutput(output)
        discardOutput(output)
    }

    private fun closeOutput(output: RecordingOutput) {
        try {
            output.fileDescriptor.close()
        } catch (e: IOException) {
            Log.w(TAG, "unable to close the recording output", e)
        }
    }

    private enum class Phase {
        PREPARED,
        WAITING_FOR_SOUND,
        STARTED,
        CANCELLED,
    }

    private class PendingRecording(
        val id: Int,
        val output: RecordingOutput,
        val location: Location?,
    ) {
        var phase = Phase.PREPARED
    }

    private companion object {
        private const val TAG = "VideoRecorder"
    }
}
