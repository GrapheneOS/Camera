package app.grapheneos.camera.domain.capture.coordinator

import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.camera.core.ImageProxy
import app.grapheneos.camera.data.camera.model.CapturedJpeg
import app.grapheneos.camera.data.camera.session.JpegExtractor
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.domain.capture.mapper.CapturedImageExifMapper
import app.grapheneos.camera.domain.capture.model.CaptureImageRequest
import app.grapheneos.camera.domain.capture.model.CaptureMetadata
import app.grapheneos.camera.domain.capture.model.CapturedImageEvent
import app.grapheneos.camera.domain.capture.model.CapturedImageExif
import app.grapheneos.camera.domain.capture.model.ImageSaverException
import app.grapheneos.camera.domain.capture.model.ImageSaverException.Place
import app.grapheneos.camera.domain.capture.model.StoreCapturedImageResult
import app.grapheneos.camera.domain.capture.model.ThumbnailSize
import app.grapheneos.camera.domain.capture.usecase.StoreCapturedImage
import app.grapheneos.camera.util.ImageResizer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import java.io.IOException
import java.nio.ByteBuffer
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
Based on androidx.camera.core.ImageSaver

Main differences:
- image saving stages are pipelined: JpegExtractor.extract(), saveImage() and generateThumbnail() can
execute concurrently, each processing a different image
- image is written to storage only once, after all the processing is completed. androidx ImageSaver
writes and reads it back from storage multiple times
- generateThumbnail() stage which removes the need to do an expensive ContentResolver call to
open a Uri during the thumbnail generation
- ImageProxy isn't held open for the whole duration of storage IO, it's closed as soon as possible
 */
internal class ImageSaver @AssistedInject constructor(
    @Assisted private val request: CaptureImageRequest,
    @Assisted private val metadata: CaptureMetadata,
    @Assisted private val jpegQuality: Int,
    @Assisted private val thumbnailSize: () -> ThumbnailSize?,
    @Assisted private val onEvent: (CapturedImageEvent) -> Unit,
    private val storeCapturedImage: StoreCapturedImage,
    private val exifMapper: CapturedImageExifMapper,
    private val jpegExtractor: JpegExtractor,
    private val pipeline: CapturedImagePipeline,
    @ApplicationScope private val scope: CoroutineScope,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
) {

    private val captureTime: ZonedDateTime = ZonedDateTime.now()

    private var capturedJpeg: CapturedJpeg? = null

    private var isStorageLocationReported = false

    fun onCaptureSuccess(image: ImageProxy) {
        onEvent(CapturedImageEvent.Captured)

        pipeline.enqueueExtraction {
            extractJpeg(image)
        }
    }

    private fun extractJpeg(image: ImageProxy) {
        capturedJpeg = try {
            jpegExtractor.extract(image, jpegQuality)
        } catch (e: Exception) {
            handleError(ImageSaverException(Place.IMAGE_EXTRACTION, e))
            return
        }

        pipeline.enqueueWrite(this::saveImage)
    }

    private suspend fun saveImage() {
        try {
            val processedJpegBytes = processJpeg()
            val item = storeJpeg(processedJpegBytes)

            enqueueThumbnail(
                processedJpegBytes = processedJpegBytes,
                item = item,
            )
        } catch (e: ImageSaverException) {
            handleError(e)
        }
    }

    private fun processJpeg(): ByteArray {
        val jpeg = requireNotNull(capturedJpeg)
        val jpegBytes = when (jpeg.cropRect) {
            null -> jpeg.jpegBytes

            else -> try {
                jpegExtractor.crop(jpeg, jpegQuality)
            } catch (e: Exception) {
                throw ImageSaverException(Place.IMAGE_CROPPING, e)
            }
        }

        return processExif(jpeg, jpegBytes)
    }

    private suspend fun storeJpeg(processedJpegBytes: ByteArray): CapturedItem {
        val startOfWriting = timestamp()

        val result = storeCapturedImage(
            jpegBytes = processedJpegBytes,
            storageLocation = request.storageLocation,
            fileName = fileName(),
            mimeType = mimeType(),
        )

        val uri = storedUri(result)
        logDuration(startOfWriting) {
            "image writing (saveToMediaStore: ${saveToMediaStore()})"
        }

        val capturedItem = CapturedItem(CapturedItemType.IMAGE, dateString(), uri)
        emitOnMainThread(CapturedImageEvent.Saved(item = capturedItem))

        return capturedItem
    }

    private fun processExif(
        jpeg: CapturedJpeg,
        jpegBytes: ByteArray,
    ): ByteArray {
        val startOfExifProcessing = timestamp()

        val processed = try {
            exifMapper.map(
                CapturedImageExif(
                    jpegBytes = jpegBytes,
                    uncroppedJpegBytes = jpeg.jpegBytes,
                    isCropped = jpeg.cropRect != null,
                    orientationDegrees = jpeg.orientationDegrees,
                    shouldUseExifOrientation = jpeg.shouldUseExifOrientation,
                    metadata = metadata,
                    removeExif = request.removeExif,
                    isUltraHdr = jpeg.isUltraHdr,
                    captureTime = captureTime,
                ),
            )
        } catch (e: Exception) {
            throw ImageSaverException(Place.EXIF_PARSING, e)
        }

        // let GC collect this large buffer
        capturedJpeg = null

        logDuration(startOfExifProcessing) { "exif processing" }

        return processed
    }

    private fun storedUri(result: StoreCapturedImageResult): Uri {
        return when (result) {
            is StoreCapturedImageResult.Stored -> result.uri

            is StoreCapturedImageResult.StorageLocationNotFound -> {
                emitOnMainThread(CapturedImageEvent.StorageLocationNotFound)
                isStorageLocationReported = true
                throw ImageSaverException(Place.FILE_CREATION, result.cause)
            }

            is StoreCapturedImageResult.Failed -> {
                throw ImageSaverException(placeOf(result.stage), result.cause)
            }
        }
    }

    private fun enqueueThumbnail(
        processedJpegBytes: ByteArray,
        item: CapturedItem,
    ) {
        when (val size = thumbnailSize()) {
            null -> emitOnMainThread(CapturedImageEvent.ThumbnailSkipped)
            else -> pipeline.enqueueThumbnail {
                generateThumbnail(
                    processedJpegBytes = processedJpegBytes,
                    item = item,
                    size = size,
                )
            }
        }
    }

    private fun generateThumbnail(
        processedJpegBytes: ByteArray,
        item: CapturedItem,
        size: ThumbnailSize,
    ) {
        val source = ImageDecoder.createSource(ByteBuffer.wrap(processedJpegBytes))
        val bitmap = try {
            ImageDecoder.decodeBitmap(
                source,
                ImageResizer(size.width, size.height),
            )
        } catch (e: IOException) {
            // Some HALs produce JPEGs that end early. The image is already saved by now, so it is
            // kept and goes without a thumbnail, like any other item that can't be decoded
            Log.w(TAG, "unable to generate a thumbnail", e)
            null
        }
        emitOnMainThread(
            CapturedImageEvent.ThumbnailReady(
                thumbnail = bitmap,
                item = item,
            ),
        )
    }

    private fun handleError(exception: ImageSaverException) {
        emitOnMainThread(
            CapturedImageEvent.SaveFailed(
                cause = exception,
                alreadyReported = isStorageLocationReported,
            ),
        )
    }

    private fun emitOnMainThread(event: CapturedImageEvent) {
        scope.launch(mainDispatcher) {
            onEvent(event)
        }
    }

    private fun fileName(): String {
        return CapturedItemType.IMAGE.namePrefix + dateString() + IMAGE_FILE_FORMAT
    }

    private fun dateString(): String {
        return DATE_FORMATTER.format(captureTime)
    }

    private fun mimeType(): String {
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(IMAGE_FILE_FORMAT) ?: "image/*"
    }

    private fun placeOf(stage: StoreCapturedImageResult.Stage): Place {
        return when (stage) {
            StoreCapturedImageResult.Stage.FILE_CREATION -> Place.FILE_CREATION
            StoreCapturedImageResult.Stage.FILE_WRITE -> Place.FILE_WRITE
            StoreCapturedImageResult.Stage.FILE_WRITE_COMPLETION -> Place.FILE_WRITE_COMPLETION
        }
    }

    private fun saveToMediaStore(): Boolean {
        return request.storageLocation == CapturedItemRepository.MEDIA_STORE_LOCATION
    }

    private fun timestamp(): Long {
        return when {
            LOG_DURATION -> System.nanoTime()
            else -> 0
        }
    }

    private fun logDuration(start: Long, lazyMessage: () -> String) {
        if (LOG_DURATION) {
            val now = timestamp()
            val us = (now - start) / 1000
            val durationStr = if (us < 10_000) "$us us" else "${us / 1000} ms"
            Log.d(TAG, "${lazyMessage()}: $durationStr")
        }
    }

    @AssistedFactory
    interface Factory {

        fun create(
            request: CaptureImageRequest,
            metadata: CaptureMetadata,
            jpegQuality: Int,
            thumbnailSize: () -> ThumbnailSize?,
            onEvent: (CapturedImageEvent) -> Unit,
        ): ImageSaver
    }

    private companion object {
        private const val TAG = "ImageSaver"
        private const val LOG_DURATION = false
        private const val IMAGE_FILE_FORMAT = ".jpg"

        // it's important to include milliseconds (SSS), otherwise new image may overwrite the
        // previous one
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS", Locale.US)
    }
}
