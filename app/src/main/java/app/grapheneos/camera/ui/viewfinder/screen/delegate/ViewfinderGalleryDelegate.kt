package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.graphics.Bitmap
import app.grapheneos.camera.R
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.domain.capture.model.ThumbnailSize
import app.grapheneos.camera.domain.core.model.CameraEntryPoint
import app.grapheneos.camera.domain.gallery.coordinator.CapturedItemSession
import app.grapheneos.camera.domain.media.usecase.RevertToMediaStoreLocation
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderDialog
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderGalleryState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderThumbnail
import javax.inject.Inject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

interface ViewfinderGalleryDelegate {

    fun bind(
        scope: CoroutineScope,
        stateHolder: ViewfinderStateHolder,
    )

    suspend fun trackLastCapturedItem()

    fun onScreenCreated(host: ViewfinderHost)

    fun onScreenDestroyed()

    fun refreshThumbnail()

    fun showRecordingThumbnail(item: CapturedItem)

    fun showThumbnail(
        thumbnail: Bitmap?,
        item: CapturedItem,
    )

    fun recordCapturedItem(item: CapturedItem)

    fun openGallery()

    fun shareLastCapturedItem()

    fun onStorageLocationNotFound()
}

internal class ViewfinderGalleryDelegateImpl @Inject constructor(
    private val capturedItemSession: CapturedItemSession,
    private val capturedItemRepository: CapturedItemRepository,
    private val entryPoint: CameraEntryPoint,
    private val revertToMediaStoreLocation: RevertToMediaStoreLocation,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewfinderGalleryDelegate {

    private lateinit var scope: CoroutineScope

    private lateinit var stateHolder: ViewfinderStateHolder

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private val prepared = CompletableDeferred<Unit>()

    private var host: ViewfinderHost? = null
    private var thumbnailLoad: Job? = null

    override fun bind(
        scope: CoroutineScope,
        stateHolder: ViewfinderStateHolder,
    ) {
        this.scope = scope
        this.stateHolder = stateHolder
    }

    override suspend fun trackLastCapturedItem() {
        capturedItemSession.prepare()
        prepared.complete(Unit)
        capturedItemSession.trackLastCapturedItem()
    }

    override fun onScreenCreated(host: ViewfinderHost) {
        this.host = host
    }

    override fun onScreenDestroyed() {
        thumbnailLoad?.cancel()
        host = null
    }

    override fun refreshThumbnail() {
        val thumbnailSize = host?.thumbnailSize ?: return

        thumbnailLoad?.cancel()
        thumbnailLoad = scope.launch {
            prepared.await()

            val item = capturedItemSession.lastCapturedItem
            val bitmap = item?.let {
                loadBitmap(
                    item = item,
                    size = thumbnailSize,
                )
            }
            val shownItem = (state.gallery.thumbnail as? ViewfinderThumbnail.Shown)?.item

            // Reloading catches items that became unreadable while the camera was away. Reuse the
            // displayed bitmap for the same item to avoid an unnecessary gallery button update.
            when {
                item == null || bitmap == null -> setThumbnail(ViewfinderThumbnail.Empty)
                item != shownItem -> setThumbnail(
                    ViewfinderThumbnail.Stored(
                        bitmap = bitmap,
                        item = item,
                    ),
                )
            }
        }
    }

    override fun showRecordingThumbnail(item: CapturedItem) {
        val thumbnailSize = host?.thumbnailSize ?: return

        thumbnailLoad?.cancel()
        thumbnailLoad = scope.launch {
            val bitmap = loadBitmap(
                item = item,
                size = thumbnailSize,
            )

            setCapturedThumbnail(
                bitmap = bitmap,
                item = item,
            )
        }
    }

    override fun showThumbnail(
        thumbnail: Bitmap?,
        item: CapturedItem,
    ) {
        if (item != capturedItemSession.lastCapturedItem) return

        thumbnailLoad?.cancel()

        setCapturedThumbnail(
            bitmap = thumbnail,
            item = item,
        )
    }

    override fun recordCapturedItem(item: CapturedItem) {
        capturedItemSession.recordCapturedItem(item)

        if (entryPoint.isSecureSession) {
            updateGallery { gallery ->
                gallery.copy(secureCapturedItems = gallery.secureCapturedItems + item)
            }
        }
    }

    override fun openGallery() {
        val gallery = state.gallery
        val lastCapturedItem = accessibleLastCapturedItem()

        when {
            !entryPoint.isSecureSession -> stateHolder.postNavEvent(
                NavEvent.OpenGallery(lastCapturedItem = lastCapturedItem),
            )

            gallery.secureCapturedItems.isEmpty() -> stateHolder.postEffect(
                Effect.ShowMessage(R.string.no_image),
            )

            else -> stateHolder.postNavEvent(
                NavEvent.OpenSecureGallery(
                    capturedItems = gallery.secureCapturedItems,
                    lastCapturedItem = lastCapturedItem,
                ),
            )
        }
    }

    override fun shareLastCapturedItem() {
        val lastCapturedItem = accessibleLastCapturedItem()

        val effect = when {
            entryPoint.isSecureSession -> {
                Effect.ShowMessage(R.string.sharing_not_allowed)
            }

            lastCapturedItem == null -> {
                Effect.ShowMessage(R.string.please_wait_for_image_to_get_captured_before_sharing)
            }

            else -> {
                Effect.ShareCapturedItem(lastCapturedItem)
            }
        }

        stateHolder.postEffect(effect)
    }

    override fun onStorageLocationNotFound() {
        applicationScope.launch(mainDispatcher) {
            revertToMediaStoreLocation()
            stateHolder.update { it.copy(dialog = ViewfinderDialog.StorageLocationNotFound) }
        }
    }

    // A loaded thumbnail is what proves the last captured item is still accessible.
    private fun accessibleLastCapturedItem(): CapturedItem? {
        return capturedItemSession.lastCapturedItem
            .takeIf { state.gallery.thumbnail is ViewfinderThumbnail.Shown }
    }

    private suspend fun loadBitmap(
        item: CapturedItem,
        size: ThumbnailSize,
    ): Bitmap? {
        return capturedItemRepository.loadThumbnail(
            item = item,
            targetWidth = size.width,
            targetHeight = size.height,
        )
    }

    private fun setCapturedThumbnail(
        bitmap: Bitmap?,
        item: CapturedItem,
    ) {
        setThumbnail(
            when (bitmap) {
                null -> ViewfinderThumbnail.Empty
                else -> ViewfinderThumbnail.Captured(
                    bitmap = bitmap,
                    item = item,
                )
            },
        )
    }

    private fun setThumbnail(thumbnail: ViewfinderThumbnail) {
        updateGallery { gallery -> gallery.copy(thumbnail = thumbnail) }
    }

    private fun updateGallery(transform: (ViewfinderGalleryState) -> ViewfinderGalleryState) {
        stateHolder.update { state ->
            state.copy(gallery = transform(state.gallery))
        }
    }
}
