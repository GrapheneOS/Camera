package app.grapheneos.camera.domain.capture.model

import android.graphics.Bitmap
import app.grapheneos.camera.data.media.model.CapturedItem

sealed interface CapturedImageEvent {

    data object Captured : CapturedImageEvent

    data object LocationUnavailable : CapturedImageEvent

    data object StorageLocationNotFound : CapturedImageEvent

    data object ThumbnailSkipped : CapturedImageEvent

    data class CaptureFailed(
        val errorCode: Int,
        val cause: Throwable,
    ) : CapturedImageEvent

    data class Saved(
        val item: CapturedItem,
    ) : CapturedImageEvent

    data class ThumbnailReady(
        val thumbnail: Bitmap?,
        val item: CapturedItem,
    ) : CapturedImageEvent

    data class SaveFailed(
        val cause: ImageSaverException,
        val alreadyReported: Boolean,
    ) : CapturedImageEvent
}
