package app.grapheneos.camera.domain.capture.coordinator

import android.net.Uri
import androidx.core.graphics.createBitmap
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.domain.capture.model.CaptureImageRequest
import app.grapheneos.camera.domain.capture.model.CapturedImageEvent
import app.grapheneos.camera.domain.capture.model.ImageSaverException
import app.grapheneos.camera.domain.capture.model.PictureTakerState
import app.grapheneos.camera.domain.capture.model.TakePictureRequest
import app.grapheneos.camera.domain.capture.model.ThumbnailSize
import app.grapheneos.camera.domain.capture.usecase.CaptureImage
import app.grapheneos.camera.domain.capture.usecase.NotifyPictureSaveFailed
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PictureTakerTest {

    private val captureImage = mockk<CaptureImage>()
    private val playCameraSound = mockk<PlayCameraSound>(relaxed = true)
    private val notifyPictureSaveFailed = mockk<NotifyPictureSaveFailed>(relaxed = true)
    private val capturedItemRepository = mockk<CapturedItemRepository>()

    private val onEvents = mutableListOf<(CapturedImageEvent) -> Unit>()
    private val captureFinished = CompletableDeferred<Unit>()

    @Before
    fun setUp() {
        coEvery { captureImage(any(), any(), capture(onEvents)) } coAnswers {
            captureFinished.await()
        }
        every { capturedItemRepository.storageLocation } returns flowOf(STORAGE_LOCATION)
        coEvery { capturedItemRepository.saveLastCapturedItem(any()) } just runs
    }

    @Test
    fun take_handsTheRequestOverWithTheStorageLocation() {
        runTest {
            createTaker().take()

            coVerify(exactly = 1) {
                captureImage(
                    request = CaptureImageRequest(
                        storageLocation = STORAGE_LOCATION,
                        includeLocation = true,
                        saveAsPreviewed = true,
                        removeExif = false,
                    ),
                    thumbnailSize = any(),
                    onEvent = any(),
                )
            }
        }
    }

    @Test
    fun theThumbnailSize_isAskedForWhenTheThumbnailIsMade() {
        runTest {
            val thumbnailSize = slot<() -> ThumbnailSize?>()
            coEvery { captureImage(any(), capture(thumbnailSize), any()) } just runs
            val taker = createTaker()
            taker.setThumbnailSize(ThumbnailSize(width = 2, height = 3))
            taker.take()

            assertEquals(ThumbnailSize(width = 2, height = 3), thumbnailSize.captured())

            taker.setThumbnailSize(null)
            assertNull(thumbnailSize.captured())
        }
    }

    @Test
    fun take_isUnderwayUntilCapturedAndThenAwaitsItsThumbnail() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)

            taker.take()
            assertEquals(PictureTakerState(isTaking = true), taker.state.value)

            emit(CapturedImageEvent.Captured)

            assertEquals(PictureTakerState(isAwaitingThumbnail = true), taker.state.value)
            assertEquals(listOf(CapturedImageEvent.Captured), events)
            coVerify(exactly = 1) { playCameraSound(CameraSound.SHUTTER) }
        }
    }

    @Test
    fun take_whileAPictureIsTaken_isRejectedAtOnce() {
        runTest {
            val taker = createTaker()

            assertTrue(taker.take())
            assertFalse(taker.take())

            coVerify(exactly = 1) { captureImage(any(), any(), any()) }
        }
    }

    @Test
    fun aThumbnail_endsTheWaitAndIsHandedOn() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)
            val thumbnail = CapturedImageEvent.ThumbnailReady(
                thumbnail = createBitmap(1, 1),
                item = ITEM,
            )
            taker.take()
            emit(CapturedImageEvent.Captured)

            emit(thumbnail)

            assertEquals(PictureTakerState(), taker.state.value)
            assertEquals(thumbnail, events.last())
        }
    }

    @Test
    fun aSkippedThumbnail_endsTheWaitQuietly() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)
            taker.take()
            emit(CapturedImageEvent.Captured)

            emit(CapturedImageEvent.ThumbnailSkipped)

            assertEquals(PictureTakerState(), taker.state.value)
            assertEquals(listOf(CapturedImageEvent.Captured), events)
        }
    }

    @Test
    fun aFailedSave_endsTheWaitAndIsHandedOn() {
        runTest {
            val taker = createTaker()
            taker.setScreenStarted(true)
            val events = collectEvents(taker)
            val failure = CapturedImageEvent.SaveFailed(
                cause = ImageSaverException(ImageSaverException.Place.FILE_WRITE),
                alreadyReported = false,
            )
            taker.take()
            emit(CapturedImageEvent.Captured)

            emit(failure)

            assertEquals(PictureTakerState(), taker.state.value)
            assertEquals(failure, events.last())
            coVerify(exactly = 0) { notifyPictureSaveFailed() }
        }
    }

    @Test
    fun aFailedSave_offScreen_isPostedAsANotification() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)
            taker.take()
            emit(CapturedImageEvent.Captured)

            emit(
                CapturedImageEvent.SaveFailed(
                    cause = ImageSaverException(ImageSaverException.Place.FILE_WRITE),
                    alreadyReported = false,
                ),
            )

            assertEquals(listOf(CapturedImageEvent.Captured), events)
            coVerify(exactly = 1) { notifyPictureSaveFailed() }
        }
    }

    @Test
    fun theFirstOfTwoPictures_doesNotEndTheWaitForTheSecond() {
        runTest {
            val taker = createTaker()
            taker.take()
            emit(CapturedImageEvent.Captured, picture = 0)
            taker.take()
            emit(CapturedImageEvent.Captured, picture = 1)

            emit(
                CapturedImageEvent.ThumbnailReady(
                    thumbnail = null,
                    item = ITEM,
                ),
                picture = 0,
            )
            assertEquals(PictureTakerState(isAwaitingThumbnail = true), taker.state.value)

            emit(
                CapturedImageEvent.ThumbnailReady(
                    thumbnail = null,
                    item = ITEM,
                ),
                picture = 1,
            )
            assertEquals(PictureTakerState(), taker.state.value)
        }
    }

    @Test
    fun anOlderPicturesThumbnail_doesNotReplaceANewerOne() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)
            val older = CapturedImageEvent.ThumbnailReady(
                thumbnail = createBitmap(1, 1),
                item = ITEM,
            )
            val newer = CapturedImageEvent.ThumbnailReady(
                thumbnail = createBitmap(2, 2),
                item = ITEM,
            )
            taker.take()
            emit(CapturedImageEvent.Captured, picture = 0)
            taker.take()
            emit(CapturedImageEvent.Captured, picture = 1)

            emit(newer, picture = 1)
            emit(older, picture = 0)

            assertEquals(
                listOf(newer),
                events.filterIsInstance<CapturedImageEvent.ThumbnailReady>(),
            )
        }
    }

    @Test
    fun aSavedPicture_isStoredAsTheLastCaptureWithNobodyListening() {
        runTest {
            val taker = createTaker()
            taker.take()

            emit(CapturedImageEvent.Saved(item = ITEM))

            coVerify(exactly = 1) { capturedItemRepository.saveLastCapturedItem(ITEM) }
        }
    }

    @Test
    fun aFailedCapture_endsTheTakingAndIsHandedOn() {
        runTest {
            val taker = createTaker()
            taker.setScreenStarted(true)
            val events = collectEvents(taker)
            val failure = CapturedImageEvent.CaptureFailed(
                errorCode = 2,
                cause = IOException("no camera"),
            )
            taker.take()

            emit(failure)

            assertEquals(PictureTakerState(), taker.state.value)
            assertEquals(listOf(failure), events)
        }
    }

    @Test
    fun aFailedCapture_offScreen_isKeptQuiet() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)
            taker.take()

            emit(CapturedImageEvent.CaptureFailed(errorCode = 2, cause = IOException("no camera")))

            assertEquals(PictureTakerState(), taker.state.value)
            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun cancel_keepsTheFailureItCausesQuiet() {
        runTest {
            val taker = createTaker()
            val events = collectEvents(taker)
            taker.take()

            taker.cancel()
            assertEquals(PictureTakerState(), taker.state.value)
            emit(CapturedImageEvent.CaptureFailed(errorCode = 1, cause = IOException("cancelled")))

            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun cancel_beforeTheRequestIsMade_takesNoPicture() {
        runTest {
            val storageLocationRead = CompletableDeferred<Unit>()
            every { capturedItemRepository.storageLocation } returns flow {
                storageLocationRead.await()
                emit(STORAGE_LOCATION)
            }
            val taker = createTaker()

            taker.take()
            taker.cancel()
            storageLocationRead.complete(Unit)

            coVerify(exactly = 0) { captureImage(any(), any(), any()) }
            assertEquals(PictureTakerState(), taker.state.value)
        }
    }

    @Test
    fun take_thatEndsWithoutAnyEvent_stillFinishes() {
        runTest {
            val taker = createTaker()
            taker.take()

            captureFinished.complete(Unit)

            assertEquals(PictureTakerState(), taker.state.value)
        }
    }

    private fun PictureTaker.take(): Boolean {
        return take(REQUEST)
    }

    private fun emit(
        event: CapturedImageEvent,
        picture: Int = 0,
    ) {
        onEvents[picture](event)
    }

    private fun TestScope.collectEvents(taker: PictureTaker): List<CapturedImageEvent> {
        val events = mutableListOf<CapturedImageEvent>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            taker.events.collect { events += it }
        }

        return events
    }

    private fun TestScope.createTaker(): PictureTaker {
        return PictureTakerImpl(
            captureImage = captureImage,
            capturedItemRepository = capturedItemRepository,
            playCameraSound = playCameraSound,
            notifyPictureSaveFailed = notifyPictureSaveFailed,
            applicationScope = backgroundScope,
            mainDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val STORAGE_LOCATION = "MediaStore"

        val REQUEST = TakePictureRequest(
            includeLocation = true,
            saveAsPreviewed = true,
            removeExif = false,
        )
        val ITEM = CapturedItem(CapturedItemType.IMAGE, "20260920_120000_000", Uri.EMPTY)
    }
}
