package app.grapheneos.camera.domain.capture.coordinator

import android.util.Log
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.domain.capture.model.CaptureImageRequest
import app.grapheneos.camera.domain.capture.model.CapturedImageEvent
import app.grapheneos.camera.domain.capture.model.PictureTakerState
import app.grapheneos.camera.domain.capture.model.TakePictureRequest
import app.grapheneos.camera.domain.capture.model.ThumbnailSize
import app.grapheneos.camera.domain.capture.usecase.CaptureImage
import app.grapheneos.camera.domain.capture.usecase.NotifyPictureSaveFailed
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

interface PictureTaker {

    val state: StateFlow<PictureTakerState>

    val events: Flow<CapturedImageEvent>

    /** The size the screen shows thumbnails at, or null while there is no screen to show them. */
    fun setThumbnailSize(size: ThumbnailSize?)

    fun setScreenStarted(started: Boolean)

    /** Returns false, and takes nothing, while another picture is being taken. */
    fun take(request: TakePictureRequest): Boolean

    fun cancel()
}

internal class PictureTakerImpl @Inject constructor(
    private val captureImage: CaptureImage,
    private val capturedItemRepository: CapturedItemRepository,
    private val playCameraSound: PlayCameraSound,
    private val notifyPictureSaveFailed: NotifyPictureSaveFailed,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
) : PictureTaker {

    private val _state = MutableStateFlow(PictureTakerState())
    override val state: StateFlow<PictureTakerState> = _state.asStateFlow()

    private val _events = Channel<CapturedImageEvent>(capacity = Channel.BUFFERED)
    override val events: Flow<CapturedImageEvent> = _events.receiveAsFlow()

    @Volatile
    private var thumbnailSize: ThumbnailSize? = null

    private var isScreenStarted = false

    private var lastPictureId = 0
    private var lastThumbnailId = 0
    private var pendingPicture: PendingPicture? = null
    private val picturesAwaitingThumbnail = mutableSetOf<Int>()

    override fun setThumbnailSize(size: ThumbnailSize?) {
        thumbnailSize = size
    }

    override fun setScreenStarted(started: Boolean) {
        isScreenStarted = started
    }

    override fun take(request: TakePictureRequest): Boolean {
        if (pendingPicture != null) return false

        val picture = PendingPicture(id = ++lastPictureId)
        pendingPicture = picture
        publishState()

        applicationScope.launch(mainDispatcher) {
            try {
                val storageLocation = capturedItemRepository.storageLocation.first()

                if (!picture.isCancelled) {
                    captureImage(
                        request = CaptureImageRequest(
                            storageLocation = storageLocation,
                            includeLocation = request.includeLocation,
                            saveAsPreviewed = request.saveAsPreviewed,
                            removeExif = request.removeExif,
                        ),
                        thumbnailSize = { thumbnailSize },
                        onEvent = { event -> onCapturedImageEvent(picture, event) },
                    )
                }
            } finally {
                finishTaking(picture)
            }
        }

        return true
    }

    override fun cancel() {
        val picture = pendingPicture ?: return

        picture.isCancelled = true
        finishTaking(picture)
    }

    private fun onCapturedImageEvent(
        picture: PendingPicture,
        event: CapturedImageEvent,
    ) {
        when (event) {
            is CapturedImageEvent.Captured -> onCaptured(picture)
            is CapturedImageEvent.CaptureFailed -> onCaptureFailed(picture, event)
            is CapturedImageEvent.ThumbnailReady -> onThumbnailReady(picture, event)
            is CapturedImageEvent.ThumbnailSkipped -> finishThumbnail(picture)
            is CapturedImageEvent.SaveFailed -> onSaveFailed(picture, event)
            is CapturedImageEvent.Saved -> {
                storeLastCapturedItem(event.item)
                _events.trySend(event)
            }

            is CapturedImageEvent.LocationUnavailable -> _events.trySend(event)
            is CapturedImageEvent.StorageLocationNotFound -> _events.trySend(event)
        }
    }

    private fun onCaptured(picture: PendingPicture) {
        picturesAwaitingThumbnail += picture.id
        finishTaking(picture)

        applicationScope.launch(mainDispatcher) {
            playCameraSound(CameraSound.SHUTTER)
        }

        _events.trySend(CapturedImageEvent.Captured)
    }

    // Cancelling does not stop the request CameraX is already serving, so its failure still
    // arrives and has to be kept quiet.
    private fun onCaptureFailed(
        picture: PendingPicture,
        event: CapturedImageEvent.CaptureFailed,
    ) {
        finishTaking(picture)

        when {
            picture.isCancelled -> Log.w(TAG, "a cancelled picture capture failed", event.cause)
            !isScreenStarted -> Log.e(TAG, "unable to capture a picture", event.cause)
            else -> _events.trySend(event)
        }
    }

    private fun onThumbnailReady(
        picture: PendingPicture,
        event: CapturedImageEvent.ThumbnailReady,
    ) {
        finishThumbnail(picture)

        if (picture.id > lastThumbnailId) {
            lastThumbnailId = picture.id
            _events.trySend(event)
        }
    }

    private fun onSaveFailed(
        picture: PendingPicture,
        event: CapturedImageEvent.SaveFailed,
    ) {
        finishThumbnail(picture)

        when {
            isScreenStarted -> _events.trySend(event)

            else -> {
                Log.e(TAG, "unable to save a picture", event.cause)
                applicationScope.launch(mainDispatcher) {
                    notifyPictureSaveFailed()
                }
            }
        }
    }

    private fun finishTaking(picture: PendingPicture) {
        if (pendingPicture !== picture) return

        pendingPicture = null
        publishState()
    }

    private fun finishThumbnail(picture: PendingPicture) {
        picturesAwaitingThumbnail -= picture.id
        publishState()
    }

    private fun publishState() {
        _state.value = PictureTakerState(
            isTaking = pendingPicture != null,
            isAwaitingThumbnail = picturesAwaitingThumbnail.isNotEmpty(),
        )
    }

    private fun storeLastCapturedItem(item: CapturedItem) {
        applicationScope.launch(mainDispatcher) {
            try {
                capturedItemRepository.saveLastCapturedItem(item)
            } catch (e: IOException) {
                Log.e(TAG, "unable to store the last captured item", e)
            }
        }
    }

    private class PendingPicture(
        val id: Int,
    ) {
        var isCancelled = false
    }

    private companion object {
        private const val TAG = "PictureTaker"
    }
}
