package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.net.Uri
import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.RecordingOutcome
import app.grapheneos.camera.domain.capture.coordinator.VideoRecorder
import app.grapheneos.camera.domain.capture.model.RecordVideoRequest
import app.grapheneos.camera.domain.capture.model.RecordedVideoEvent
import app.grapheneos.camera.domain.capture.model.VideoRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderRecordingEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.input.VolumeKey
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoInput
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoPhase
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderRecordingState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

interface ViewfinderRecordingDelegate {

    val recordingEvents: Flow<ViewfinderRecordingEvent>

    fun bind(stateHolder: ViewfinderStateHolder)

    suspend fun trackRecorder()

    fun onScreenDestroyed()

    fun prepareRecording(
        includeLocation: Boolean,
        outputUri: Uri?,
    )
    fun startPreparedRecording()

    fun startQuickVideo(input: QuickVideoInput)
    fun releaseQuickVideo(input: QuickVideoInput)
    fun lockQuickVideo()

    fun holdVolumeKey(key: VolumeKey)
    fun releaseVolumeKey(key: VolumeKey)

    fun onStartSoundPlayed(recordingId: Int)

    fun setPaused(paused: Boolean)
    fun setMuted(muted: Boolean)

    fun requestStop()

    fun retryOnceStreaming()
    fun takeRetry(): Boolean
}

internal class ViewfinderRecordingDelegateImpl @Inject constructor(
    private val videoRecorder: VideoRecorder,
) : ViewfinderRecordingDelegate {

    private lateinit var stateHolder: ViewfinderStateHolder

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private val interactions: ViewfinderInteractions
        get() = stateHolder.interactions.value

    private val operation: VideoRecordingState
        get() = videoRecorder.state.value

    private val _recordingEvents = Channel<ViewfinderRecordingEvent>(capacity = Channel.BUFFERED)
    override val recordingEvents: Flow<ViewfinderRecordingEvent> = _recordingEvents.receiveAsFlow()

    override fun bind(stateHolder: ViewfinderStateHolder) {
        this.stateHolder = stateHolder
    }

    override suspend fun trackRecorder() {
        coroutineScope {
            launch {
                videoRecorder.state.collect { syncWithRecorder() }
            }
            launch {
                videoRecorder.isSaving.collect { syncWithRecorder() }
            }
            launch {
                videoRecorder.isLightEnabled.collect { syncWithRecorder() }
            }

            videoRecorder.events.collect { event ->
                onRecordedVideoEvent(event)
            }
        }
    }

    override fun onScreenDestroyed() {
        update { ViewfinderRecordingState() }
        syncWithRecorder()
    }

    override fun prepareRecording(
        includeLocation: Boolean,
        outputUri: Uri?,
    ) {
        prepare(
            includeLocation = includeLocation,
            outputUri = outputUri,
            quickVideo = null,
        )
    }

    // Without the microphone a recording is made silent rather than asked about: only one that
    // starts from a tap waits for the permission before it is prepared.
    override fun startPreparedRecording() {
        val recordingId = videoRecorder.startPaused(includeAudio = state.includesAudio())

        syncWithRecorder()

        if (recordingId != null) {
            postEffect(
                Effect.Recording.PlayStartSound(
                    recordingId = recordingId,
                    soundEnabled = state.settings.enableCameraSounds,
                ),
            )
        }
    }

    override fun startQuickVideo(input: QuickVideoInput) {
        if (!interactions.canStartQuickVideo) return

        prepare(
            includeLocation = state.includesLocation(),
            outputUri = null,
            quickVideo = QuickVideoPhase.Held(input),
        )
    }

    override fun releaseQuickVideo(input: QuickVideoInput) {
        if (state.recording.quickVideo == QuickVideoPhase.Held(input)) {
            requestStop()
        }
    }

    override fun lockQuickVideo() {
        if (state.recording.isHeldOnShutter()) {
            update { it.copy(quickVideo = QuickVideoPhase.Locked) }
        }
    }

    override fun holdVolumeKey(key: VolumeKey) {
        if (state.recording.heldVolumeKey != null) return

        startQuickVideo(QuickVideoInput.VOLUME_KEY)

        if (state.recording.quickVideo == QuickVideoPhase.Held(QuickVideoInput.VOLUME_KEY)) {
            update { it.copy(heldVolumeKey = key) }
        }
    }

    override fun releaseVolumeKey(key: VolumeKey) {
        if (state.recording.heldVolumeKey != key) return

        update { it.copy(heldVolumeKey = null) }
        releaseQuickVideo(QuickVideoInput.VOLUME_KEY)
    }

    override fun onStartSoundPlayed(recordingId: Int) {
        videoRecorder.onStartSoundPlayed(recordingId)
    }

    override fun setPaused(paused: Boolean) {
        videoRecorder.setPaused(paused)
        syncWithRecorder()
    }

    override fun setMuted(muted: Boolean) {
        videoRecorder.setMuted(muted)
        syncWithRecorder()
    }

    override fun requestStop() {
        update { it.copy(quickVideo = it.quickVideo?.let { QuickVideoPhase.Released }) }
        videoRecorder.stop()
        syncWithRecorder()
    }

    override fun retryOnceStreaming() {
        update { it.copy(retriesOnceStreaming = true) }
    }

    override fun takeRetry(): Boolean {
        val retries = state.recording.retriesOnceStreaming

        update { it.copy(retriesOnceStreaming = false) }

        return retries
    }

    private fun onRecordedVideoEvent(event: RecordedVideoEvent) {
        syncWithRecorder()

        when (event) {
            is RecordedVideoEvent.OutputUnavailable -> onOutputUnavailable()
            is RecordedVideoEvent.Finished -> onRecordingFinished(event.outcome)
            is RecordedVideoEvent.Saved -> onRecordingSaved(event)

            is RecordedVideoEvent.ReadyToStart -> {
                _recordingEvents.trySend(ViewfinderRecordingEvent.ReadyToStart)
            }

            is RecordedVideoEvent.LocationUnavailable -> {
                postEffect(Effect.ShowMessage(R.string.location_unavailable))
            }

            is RecordedVideoEvent.SaveFailed -> {
                postEffect(Effect.ShowMessage(R.string.unable_to_save_video))
            }
        }
    }

    private fun onOutputUnavailable() {
        if (!state.isCaptureSession) {
            _recordingEvents.trySend(ViewfinderRecordingEvent.OutputUnavailable)
        }

        postEffect(Effect.ShowMessage(R.string.unable_to_access_output_file))
    }

    private fun onRecordingFinished(outcome: RecordingOutcome) {
        when (outcome) {
            is RecordingOutcome.Saved -> Unit

            is RecordingOutcome.NothingPlayableWritten -> {
                postEffect(Effect.ShowMessage(R.string.recording_too_short_to_be_saved))
            }

            is RecordingOutcome.Failed -> {
                postEffect(Effect.Recording.SaveFailed(errorCode = outcome.errorCode))
            }

            is RecordingOutcome.Interrupted -> {
                postEffect(Effect.Recording.Interrupted(errorCode = outcome.errorCode))
            }
        }
    }

    private fun onRecordingSaved(event: RecordedVideoEvent.Saved) {
        event.item?.let { item ->
            _recordingEvents.trySend(ViewfinderRecordingEvent.Saved(item))
        }

        if (state.isCaptureSession && !state.recording.isActive()) {
            _recordingEvents.trySend(ViewfinderRecordingEvent.CaptureResultSaved(uri = event.uri))
        }
    }

    private fun prepare(
        includeLocation: Boolean,
        outputUri: Uri?,
        quickVideo: QuickVideoPhase?,
    ) {
        val orientation = state.deviceOrientation
        val request = RecordVideoRequest(
            foreignUri = outputUri,
            includeLocation = includeLocation,
        )

        if (videoRecorder.prepare(request)) {
            update {
                it.copy(
                    orientationAtStart = orientation,
                    quickVideo = quickVideo,
                )
            }
            syncWithRecorder()
        }
    }

    private fun syncWithRecorder() {
        val isActive = operation is VideoRecordingState.Active

        update { recording ->
            recording.copy(
                operation = operation,
                isSaving = videoRecorder.isSaving.value,
                orientationAtStart = recording.orientationAtStart.takeIf { isActive },
                quickVideo = recording.quickVideo.takeIf { isActive },
                isLightEnabled = videoRecorder.isLightEnabled.value,
            )
        }
    }

    private fun postEffect(effect: Effect) {
        stateHolder.postEffect(effect)
    }

    private fun update(transform: (ViewfinderRecordingState) -> ViewfinderRecordingState) {
        stateHolder.update { it.copy(recording = transform(it.recording)) }
    }
}
