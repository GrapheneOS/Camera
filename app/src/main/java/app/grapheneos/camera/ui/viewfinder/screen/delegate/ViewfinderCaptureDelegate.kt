package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.graphics.scale
import app.grapheneos.camera.BuildConfig
import app.grapheneos.camera.R
import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.DefaultDispatcher
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.domain.capture.coordinator.PictureTaker
import app.grapheneos.camera.domain.capture.coordinator.SelfTimer
import app.grapheneos.camera.domain.capture.model.CapturePreviewResult
import app.grapheneos.camera.domain.capture.model.CapturedImageEvent
import app.grapheneos.camera.domain.capture.model.TakePictureRequest
import app.grapheneos.camera.domain.capture.usecase.CapturePreviewImage
import app.grapheneos.camera.domain.capture.usecase.NotifyPictureSaveFailed
import app.grapheneos.camera.domain.capture.usecase.StoreCapturedPreview
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.PictureFailureCause
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderDialog
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderCaptureEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.util.printStackTraceToString
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

interface ViewfinderCaptureDelegate {

    val captureEvents: Flow<ViewfinderCaptureEvent>

    fun bind(
        scope: CoroutineScope,
        stateHolder: ViewfinderStateHolder,
    )

    suspend fun trackCapture()

    fun onScreenCreated(host: ViewfinderHost)
    fun onScreenStarted()
    fun onScreenStopped()
    fun onScreenDestroyed()

    fun holdShutter()

    fun takePicture()
    fun takePreviewPicture()
    fun cancelPictureCapture()

    fun showResult(result: ViewfinderCaptureResult)
    fun confirmResult(outputUri: Uri?)
    fun cancelSession()
    fun playResult()
    fun discardResult()

    fun startSelfTimer()
    fun cancelSelfTimer()
}

internal class ViewfinderCaptureDelegateImpl @Inject constructor(
    private val pictureTaker: PictureTaker,
    private val selfTimer: SelfTimer,
    private val capturePreviewImage: CapturePreviewImage,
    private val storeCapturedPreview: StoreCapturedPreview,
    private val notifyPictureSaveFailed: NotifyPictureSaveFailed,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewfinderCaptureDelegate {

    private lateinit var scope: CoroutineScope

    private lateinit var stateHolder: ViewfinderStateHolder

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private val interactions: ViewfinderInteractions
        get() = stateHolder.interactions.value

    private val _captureEvents = Channel<ViewfinderCaptureEvent>(capacity = Channel.BUFFERED)
    override val captureEvents: Flow<ViewfinderCaptureEvent> = _captureEvents.receiveAsFlow()

    private var host: ViewfinderHost? = null
    private var isScreenStarted = false

    override fun bind(
        scope: CoroutineScope,
        stateHolder: ViewfinderStateHolder,
    ) {
        this.scope = scope
        this.stateHolder = stateHolder
    }

    override suspend fun trackCapture() {
        coroutineScope {
            launch {
                pictureTaker.state.collect { syncPicture() }
            }
            launch {
                selfTimer.state.collect { syncSelfTimer() }
            }

            pictureTaker.events.collect { event ->
                onCapturedImageEvent(event)
            }
        }
    }

    override fun onScreenCreated(host: ViewfinderHost) {
        this.host = host
        pictureTaker.setThumbnailSize(host.thumbnailSize)
    }

    override fun onScreenStarted() {
        isScreenStarted = true
    }

    override fun onScreenStopped() {
        isScreenStarted = false
    }

    override fun onScreenDestroyed() {
        host = null
        pictureTaker.setThumbnailSize(null)
        cancelSelfTimer()
    }

    override fun holdShutter() {
        updateCapture { it.copy(isShutterHeld = true) }

        scope.launch {
            delay(SHUTTER_HOLD)
            updateCapture { it.copy(isShutterHeld = false) }
        }
    }

    override fun takePicture() {
        val settings = state.settings

        pictureTaker.take(
            TakePictureRequest(
                includeLocation = state.includesLocation(),
                saveAsPreviewed = settings.keepSelfiesAsSeen,
                removeExif = settings.removeExifAfterCapture,
            ),
        )
        syncPicture()
    }

    override fun takePreviewPicture() {
        applicationScope.launch(mainDispatcher) {
            when (val result = capturePreviewImage()) {
                is CapturePreviewResult.Unavailable -> Unit
                is CapturePreviewResult.Failed -> onPreviewFailed()
                is CapturePreviewResult.Captured -> onPreviewCaptured(result.bitmap)
            }
        }
    }

    override fun cancelPictureCapture() {
        pictureTaker.cancel()
        syncPicture()
    }

    override fun showResult(result: ViewfinderCaptureResult) {
        updateCapture { it.copy(result = result) }
    }

    override fun confirmResult(outputUri: Uri?) {
        when (val result = state.capture.result) {
            null -> Unit

            is ViewfinderCaptureResult.Photo -> {
                returnPhoto(photo = result.image, outputUri = outputUri)
            }

            is ViewfinderCaptureResult.Video -> {
                postEffect(Effect.CaptureResult.VideoReturned(uri = result.uri))
            }
        }
    }

    override fun cancelSession() {
        if (!interactions.canCancelCaptureSession) return

        postEffect(Effect.CaptureResult.Cancelled)
    }

    override fun playResult() {
        val video = state.capture.result as? ViewfinderCaptureResult.Video

        video?.let { stateHolder.postNavEvent(NavEvent.OpenVideo(uri = it.uri)) }
    }

    override fun discardResult() {
        updateCapture { it.copy(result = null) }
    }

    override fun startSelfTimer() {
        if (state.capture.isShutterHeld) return

        val settings = state.settings

        selfTimer.start(
            scope = scope,
            duration = settings.selfTimerDuration,
            blinksLight = settings.timerLight,
            onFinished = {
                syncSelfTimer()
                _captureEvents.trySend(ViewfinderCaptureEvent.SelfTimerFinished)
            },
        )
        syncSelfTimer()
    }

    override fun cancelSelfTimer() {
        selfTimer.cancel()
        syncSelfTimer()
    }

    private fun onCapturedImageEvent(event: CapturedImageEvent) {
        syncPicture()

        when (event) {
            is CapturedImageEvent.ThumbnailSkipped -> Unit
            is CapturedImageEvent.CaptureFailed -> onPictureCaptureFailed(event)
            is CapturedImageEvent.SaveFailed -> onPictureSaveFailed(event)

            is CapturedImageEvent.Captured -> {
                postEffect(Effect.FlashPreview(state.selfIlluminates()))
            }

            is CapturedImageEvent.ThumbnailReady -> {
                _captureEvents.trySend(ViewfinderCaptureEvent.ThumbnailReady(event.thumbnail))
            }

            is CapturedImageEvent.StorageLocationNotFound -> {
                _captureEvents.trySend(ViewfinderCaptureEvent.StorageLocationNotFound)
            }

            is CapturedImageEvent.Saved -> {
                _captureEvents.trySend(ViewfinderCaptureEvent.Saved(event.item))
            }

            is CapturedImageEvent.LocationUnavailable -> {
                postEffect(Effect.ShowMessage(R.string.location_unavailable))
            }
        }
    }

    private fun onPictureCaptureFailed(event: CapturedImageEvent.CaptureFailed) {
        Log.e(TAG, "unable to capture a picture", event.cause)

        if (!isScreenStarted) return

        showDialog(
            ViewfinderDialog.PictureFailure(
                cause = PictureFailureCause.Capture(errorCode = event.errorCode),
                details = failureDetails(event.cause),
            ),
        )
    }

    private fun onPictureSaveFailed(event: CapturedImageEvent.SaveFailed) {
        Log.e(TAG, "unable to save a picture", event.cause)

        when {
            !isScreenStarted -> {
                applicationScope.launch(mainDispatcher) {
                    notifyPictureSaveFailed()
                }
            }

            event.alreadyReported -> {
                postEffect(Effect.ShowMessage(R.string.unable_to_save_image))
            }

            else -> {
                showDialog(
                    ViewfinderDialog.PictureFailure(
                        cause = PictureFailureCause.Save(stage = event.cause.place.name),
                        details = failureDetails(event.cause),
                    ),
                )
            }
        }
    }

    private fun onPreviewFailed() {
        postEffect(Effect.CaptureResult.PhotoFailed)
    }

    private fun onPreviewCaptured(bitmap: Bitmap) {
        _captureEvents.trySend(ViewfinderCaptureEvent.PhotoCaptured(photo = bitmap))
        postEffect(Effect.ShowMessage(R.string.image_captured_successfully))
    }

    private fun returnPhoto(
        photo: Bitmap,
        outputUri: Uri?,
    ) {
        applicationScope.launch(mainDispatcher) {
            val effect = when {
                outputUri == null -> {
                    Effect.CaptureResult.PhotoReturned(bitmap = inlineResult(photo))
                }

                storeCapturedPreview(uri = outputUri, bitmap = photo) -> {
                    Effect.CaptureResult.PhotoStored
                }

                else -> Effect.CaptureResult.PhotoStoreFailed
            }

            postEffect(effect)
        }
    }

    // The photo goes back inside the result intent, and a binder transaction has no room for a
    // full-size bitmap.
    private suspend fun inlineResult(photo: Bitmap): Bitmap {
        if (photo.byteCount <= MAX_INLINE_RESULT_BYTES) return photo

        return withContext(defaultDispatcher) {
            photo.scale(
                photo.width / INLINE_RESULT_DOWNSCALE,
                photo.height / INLINE_RESULT_DOWNSCALE,
                false,
            )
        }
    }

    private fun syncPicture() {
        updateCapture { it.copy(picture = pictureTaker.state.value) }
    }

    private fun syncSelfTimer() {
        updateCapture { it.copy(selfTimer = selfTimer.state.value) }
    }

    private fun failureDetails(cause: Throwable): String {
        return "osVersion: ${Build.FINGERPRINT}" +
            "\npackage: ${BuildConfig.APPLICATION_ID}:${BuildConfig.VERSION_CODE}" +
            "\n\n${cause.printStackTraceToString()}"
    }

    private fun showDialog(dialog: ViewfinderDialog) {
        stateHolder.update { it.copy(dialog = dialog) }
    }

    private fun postEffect(effect: Effect) {
        stateHolder.postEffect(effect)
    }

    private fun updateCapture(transform: (ViewfinderCaptureState) -> ViewfinderCaptureState) {
        stateHolder.update { it.copy(capture = transform(it.capture)) }
    }

    private companion object {
        private const val TAG = "ViewfinderCapture"

        private const val MAX_INLINE_RESULT_BYTES = 1_000_000
        private const val INLINE_RESULT_DOWNSCALE = 10

        private val SHUTTER_HOLD = 1.seconds
    }
}
