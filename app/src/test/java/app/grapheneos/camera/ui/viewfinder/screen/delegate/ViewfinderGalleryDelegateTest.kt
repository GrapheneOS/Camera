package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.createBitmap
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.domain.capture.model.ThumbnailSize
import app.grapheneos.camera.domain.core.model.CameraEntryPoint
import app.grapheneos.camera.domain.gallery.coordinator.CapturedItemSession
import app.grapheneos.camera.domain.media.usecase.RevertToMediaStoreLocation
import app.grapheneos.camera.testutil.cameraEntryPoint
import app.grapheneos.camera.testutil.collectEffects
import app.grapheneos.camera.testutil.collectNavEvents
import app.grapheneos.camera.testutil.immediateScope
import app.grapheneos.camera.testutil.viewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderDialog
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderGalleryState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderThumbnail
import io.mockk.CapturingSlot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewfinderGalleryDelegateTest {

    private val capturedItemSession = mockk<CapturedItemSession>(relaxed = true) {
        every { lastCapturedItem } returns ITEM
    }

    private val capturedItemRepository = mockk<CapturedItemRepository>()

    private val reverted = CompletableDeferred<Unit>()

    private var isRevertFinished = false

    private val revertToMediaStoreLocation = mockk<RevertToMediaStoreLocation> {
        coEvery { this@mockk.invoke() } coAnswers {
            reverted.await()
            isRevertFinished = true
        }
    }

    private val loadedItem: CapturingSlot<CapturedItem> = slot()

    private val stateHolder = viewfinderStateHolder(mode = CameraMode.PHOTO)

    @Test
    fun refreshThumbnail_loadsTheLastCapturedItemOnceTheSessionIsPrepared() {
        runTest {
            val prepared = CompletableDeferred<Unit>()
            coEvery { capturedItemSession.prepare() } coAnswers { prepared.await() }
            every { capturedItemSession.lastCapturedItem } returns ITEM
            val delegate = createDelegate()

            delegate.refreshThumbnail()
            assertNull(thumbnail())

            prepared.complete(Unit)

            assertSame(THUMBNAIL, thumbnail())
            assertSame(ITEM, loadedItem.captured)
            coVerifyOrder {
                capturedItemSession.prepare()
                capturedItemRepository.loadThumbnail(
                    item = ITEM,
                    targetWidth = THUMBNAIL_SIZE.width,
                    targetHeight = THUMBNAIL_SIZE.height,
                )
            }
        }
    }

    @Test
    fun refreshThumbnail_ofTheItemAlreadyShown_keepsItsBitmap() {
        runTest {
            every { capturedItemSession.lastCapturedItem } returns ITEM
            val delegate = createDelegate(
                loadedThumbnail = loadingInTurn(THUMBNAIL, createBitmap(1, 1)),
            )

            delegate.refreshThumbnail()
            delegate.refreshThumbnail()

            assertSame(THUMBNAIL, thumbnail())
        }
    }

    @Test
    fun refreshThumbnail_ofANewItem_replacesTheBitmap() {
        runTest {
            val reloaded = createBitmap(1, 1)
            every { capturedItemSession.lastCapturedItem } returnsMany listOf(ITEM, NEXT_ITEM)
            val delegate = createDelegate(
                loadedThumbnail = loadingInTurn(THUMBNAIL, reloaded),
            )

            delegate.refreshThumbnail()
            delegate.refreshThumbnail()

            assertSame(reloaded, thumbnail())
        }
    }

    @Test
    fun refreshThumbnail_showsTheLastItemAsStored() {
        runTest {
            every { capturedItemSession.lastCapturedItem } returns ITEM
            val delegate = createDelegate()

            delegate.refreshThumbnail()

            assertEquals(
                ViewfinderThumbnail.Stored(
                    bitmap = THUMBNAIL,
                    item = ITEM,
                ),
                gallery().thumbnail,
            )
        }
    }

    @Test
    fun showRecordingThumbnail_showsTheSavedVideoAsCaptured() {
        runTest {
            val delegate = createDelegate()

            delegate.showRecordingThumbnail(ITEM)

            assertEquals(
                ViewfinderThumbnail.Captured(
                    bitmap = THUMBNAIL,
                    item = ITEM,
                ),
                gallery().thumbnail,
            )
        }
    }

    @Test
    fun showRecordingThumbnail_thatFailsToLoad_clearsThePreviousOne() {
        runTest {
            val delegate = createDelegate(loadedThumbnail = { null })
            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )

            delegate.showRecordingThumbnail(NEXT_ITEM)

            assertEquals(ViewfinderThumbnail.Empty, gallery().thumbnail)
        }
    }

    @Test
    fun showThumbnail_ofACapture_showsItAsCaptured() {
        runTest {
            val delegate = createDelegate()

            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )

            assertTrue(gallery().thumbnail is ViewfinderThumbnail.Captured)
        }
    }

    @Test
    fun showThumbnail_ofAPhotoCapturedBeforeTheLastItem_isDropped() {
        runTest {
            every { capturedItemSession.lastCapturedItem } returns NEXT_ITEM
            val delegate = createDelegate()

            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )

            assertEquals(ViewfinderThumbnail.Loading, gallery().thumbnail)
        }
    }

    @Test
    fun beforeTheFirstLoad_theThumbnailIsLoading() {
        runTest {
            createDelegate()

            assertEquals(ViewfinderThumbnail.Loading, gallery().thumbnail)
        }
    }

    @Test
    fun bind_followsTheStoredLastCapturedItem() {
        runTest {
            createDelegate()

            coVerify(exactly = 1) { capturedItemSession.trackLastCapturedItem() }
        }
    }

    @Test
    fun refreshThumbnail_withNothingCaptured_clearsIt() {
        runTest {
            val delegate = createDelegate()
            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )
            every { capturedItemSession.lastCapturedItem } returns null

            delegate.refreshThumbnail()

            assertNull(thumbnail())
        }
    }

    @Test
    fun showThumbnail_withoutOne_clearsTheThumbnailOfThePreviousCapture() {
        runTest {
            val delegate = createDelegate()
            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )

            delegate.showThumbnail(
                thumbnail = null,
                item = ITEM,
            )

            assertNull(thumbnail())
        }
    }

    @Test
    fun showThumbnail_winsOverALoadStillUnderway() {
        runTest {
            val loaded = CompletableDeferred<Bitmap?>()
            every { capturedItemSession.lastCapturedItem } returns ITEM
            val delegate = createDelegate(loadedThumbnail = { loaded.await() })
            val captured = createBitmap(2, 2)

            delegate.refreshThumbnail()
            delegate.showThumbnail(
                thumbnail = captured,
                item = ITEM,
            )
            loaded.complete(THUMBNAIL)

            assertSame(captured, thumbnail())
        }
    }

    @Test
    fun openGallery_handsOverTheLastItemOnlyOnceItsThumbnailLoaded() {
        runTest {
            every { capturedItemSession.lastCapturedItem } returns ITEM
            val events = collectNavEvents(stateHolder)
            val delegate = createDelegate()

            delegate.openGallery()
            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )
            delegate.openGallery()

            assertEquals(
                listOf(
                    NavEvent.OpenGallery(lastCapturedItem = null),
                    NavEvent.OpenGallery(lastCapturedItem = ITEM),
                ),
                events,
            )
        }
    }

    @Test
    fun openGallery_inASecureSession_showsOnlyWhatThisSessionCaptured() {
        runTest {
            val effects = collectEffects(stateHolder)
            val events = collectNavEvents(stateHolder)
            val delegate = createDelegate(entryPoint = cameraEntryPoint(isSecureSession = true))

            delegate.openGallery()
            assertEquals(listOf(Effect.ShowMessage(R.string.no_image)), effects)
            assertTrue(events.isEmpty())

            delegate.recordCapturedItem(ITEM)
            delegate.openGallery()

            verify(exactly = 1) { capturedItemSession.recordCapturedItem(ITEM) }
            assertEquals(
                listOf(
                    NavEvent.OpenSecureGallery(
                        capturedItems = listOf(ITEM),
                        lastCapturedItem = null,
                    ),
                ),
                events,
            )
            assertEquals(listOf(Effect.ShowMessage(R.string.no_image)), effects)
        }
    }

    @Test
    fun recordCapturedItem_outsideASecureSession_keepsNoList() {
        runTest {
            val delegate = createDelegate()

            delegate.recordCapturedItem(ITEM)

            verify(exactly = 1) { capturedItemSession.recordCapturedItem(ITEM) }
            assertEquals(
                emptyList<CapturedItem>(),
                stateHolder.state.value.gallery.secureCapturedItems,
            )
        }
    }

    @Test
    fun shareLastCapturedItem_sharesItOrSaysWhyNot() {
        runTest {
            val effects = collectEffects(stateHolder)
            val delegate = createDelegate()

            delegate.shareLastCapturedItem()
            delegate.showThumbnail(
                thumbnail = THUMBNAIL,
                item = ITEM,
            )
            delegate.shareLastCapturedItem()

            assertEquals(
                listOf(
                    Effect.ShowMessage(
                        R.string.please_wait_for_image_to_get_captured_before_sharing,
                    ),
                    Effect.ShareCapturedItem(ITEM),
                ),
                effects,
            )
        }
    }

    @Test
    fun shareLastCapturedItem_inASecureSession_isNotAllowed() {
        runTest {
            every { capturedItemSession.lastCapturedItem } returns ITEM
            val effects = collectEffects(stateHolder)
            val delegate = createDelegate(entryPoint = cameraEntryPoint(isSecureSession = true))

            delegate.shareLastCapturedItem()

            assertEquals(listOf(Effect.ShowMessage(R.string.sharing_not_allowed)), effects)
        }
    }

    @Test
    fun storageLocationNotFound_showsTheDialogOnlyOnceTheLocationIsReverted() {
        runTest {
            val delegate = createDelegate()

            delegate.onStorageLocationNotFound()
            assertNull(stateHolder.state.value.dialog)

            reverted.complete(Unit)

            assertEquals(ViewfinderDialog.StorageLocationNotFound, stateHolder.state.value.dialog)
            coVerify(exactly = 1) { revertToMediaStoreLocation() }
        }
    }

    @Test
    fun storageLocationNotFound_finishesTheRevertEvenWhenTheScreenGoesAway() {
        runTest {
            val screenScope = CoroutineScope(immediateScope().coroutineContext + Job())
            val delegate = createDelegate(scope = screenScope)

            delegate.onStorageLocationNotFound()
            screenScope.cancel()
            reverted.complete(Unit)

            assertTrue(isRevertFinished)
        }
    }

    private fun thumbnail(): Bitmap? {
        return (gallery().thumbnail as? ViewfinderThumbnail.Shown)?.bitmap
    }

    private fun gallery(): ViewfinderGalleryState {
        return stateHolder.state.value.gallery
    }

    private fun TestScope.createDelegate(
        entryPoint: CameraEntryPoint = cameraEntryPoint(),
        scope: CoroutineScope = immediateScope(),
        loadedThumbnail: suspend () -> Bitmap? = { THUMBNAIL },
    ): ViewfinderGalleryDelegate {
        coEvery {
            capturedItemRepository.loadThumbnail(
                item = capture(loadedItem),
                targetWidth = any(),
                targetHeight = any(),
            )
        } coAnswers { loadedThumbnail() }

        val delegate = ViewfinderGalleryDelegateImpl(
            capturedItemSession = capturedItemSession,
            capturedItemRepository = capturedItemRepository,
            entryPoint = entryPoint,
            revertToMediaStoreLocation = revertToMediaStoreLocation,
            applicationScope = backgroundScope,
            mainDispatcher = UnconfinedTestDispatcher(testScheduler),
        )

        delegate.bind(
            scope = scope,
            stateHolder = stateHolder,
        )
        scope.launch {
            delegate.trackLastCapturedItem()
        }
        delegate.onScreenCreated(
            ViewfinderHost(
                previewTarget = mockk(relaxed = true),
                previewFrames = mockk(relaxed = true),
                thumbnailSize = THUMBNAIL_SIZE,
            ),
        )

        return delegate
    }

    private fun loadingInTurn(vararg thumbnails: Bitmap): suspend () -> Bitmap? {
        val remaining = ArrayDeque(thumbnails.toList())

        return { remaining.removeFirst() }
    }

    private companion object {
        val THUMBNAIL: Bitmap = createBitmap(1, 1)
        val THUMBNAIL_SIZE = ThumbnailSize(width = 64, height = 64)

        val ITEM = CapturedItem(
            type = CapturedItemType.IMAGE,
            dateString = "20260920_120000_000",
            uri = Uri.EMPTY,
        )
        val NEXT_ITEM = CapturedItem(
            type = CapturedItemType.IMAGE,
            dateString = "20260920_120001_000",
            uri = Uri.EMPTY,
        )
    }
}
