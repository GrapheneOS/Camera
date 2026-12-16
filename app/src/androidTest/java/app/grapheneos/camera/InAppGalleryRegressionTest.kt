package app.grapheneos.camera

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.appcompat.widget.PopupMenu
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.grapheneos.camera.ui.activities.InAppGallery
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InAppGalleryRegressionTest {

    /** Launching an activity into a dozing, locked device gives it no visible window. */
    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @get:Rule
    val captures = TestCaptures()

    private val app = InstrumentationRegistry.getInstrumentation()
        .targetContext.applicationContext as Application
    private val stall = StalledMediaScan()

    @After
    fun releaseScan() {
        stall.gate.countDown()
        app.unregisterActivityLifecycleCallbacks(stall)
    }

    @Test
    fun secureGallery_listsSessionFilesButNotTheirNamesakes() {
        val presentDate = "20991231_235958"
        val deletedDate = "20991231_235959"
        captures.insertImage(presentDate, folder = "DCIM/")
        captures.insertImage(deletedDate, folder = "DCIM/")
        val present = captures.insertImage(presentDate)
        val deleted = captures.insertImage(deletedDate)
        captures.delete(deleted)

        val intent = Intent(app, InAppGallery::class.java)
            .putExtra(InAppGallery.INTENT_KEY_SECURE_MODE, true)
            .putParcelableArrayListExtra(
                InAppGallery.INTENT_KEY_LIST_OF_SECURE_MODE_CAPTURED_ITEMS,
                arrayListOf(present, deleted),
            )
        ActivityScenario.launch<InAppGallery>(intent).use { scenario ->
            waitUntil(scenario, "the secure gallery loads its files") {
                it.gallerySliderAdapter != null
            }
            scenario.onActivity { activity ->
                // The scan uses a MediaStore Files URI, not the Images URI returned by insert.
                val shown = activity.gallerySliderAdapter!!.items.map { CapturedItems.fileKey(it.uri) }
                assertEquals(listOf(CapturedItems.fileKey(present.uri)), shown)
            }
        }
    }

    @Test
    fun secureGallery_doesNotPreloadAnItemOutsideTheSession() {
        app.registerActivityLifecycleCallbacks(stall)
        val prior = captures.insertImage("20991231_235959")
        val intent = Intent(app, InAppGallery::class.java)
            .putExtra(InAppGallery.INTENT_KEY_SECURE_MODE, true)
            .putExtra(InAppGallery.INTENT_KEY_LAST_CAPTURED_ITEM, prior)
        ActivityScenario.launch<InAppGallery>(intent).use { scenario ->
            scenario.onActivity { assertNull(it.gallerySliderAdapter) }
        }
    }

    /**
     * Regression test for the production crash: tapping a media action while the media scan
     * was still running dereferenced the null adapter (NPE in getCurrentItem).
     */
    @Test
    fun mediaActions_beforeMediaScanCompletes_doNotCrash() {
        app.registerActivityLifecycleCallbacks(stall)
        ActivityScenario.launch(InAppGallery::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNull(activity.gallerySliderAdapter)

                val menu = PopupMenu(activity, activity.window.decorView).menu
                activity.onCreateOptionsMenu(menu)
                for (id in intArrayOf(
                    R.id.delete_icon,
                    R.id.share_icon,
                    R.id.info,
                    R.id.edit_icon
                )) {
                    activity.onOptionsItemSelected(menu.findItem(id))
                }

                assertFalse(activity.isFinishing)
            }
        }
    }

    /**
     *  The media actions must not be offered before there is media to act on.
     */
    @Test
    fun mediaActionsMenu_hiddenUntilMediaScanCompletes() {
        app.registerActivityLifecycleCallbacks(stall)
        ActivityScenario.launch(InAppGallery::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val menu = PopupMenu(activity, activity.window.decorView).menu
                activity.onCreateOptionsMenu(menu)

                activity.onPrepareOptionsMenu(menu)
                assertFalse(menu.findItem(R.id.delete_icon).isVisible)
                assertFalse(menu.findItem(R.id.share_icon).isVisible)

                val item = CapturedItem(
                    ITEM_TYPE_IMAGE,
                    "20260724_000000",
                    Uri.parse("content://media/external/images/media/0"),
                )
                activity.gallerySliderAdapter = GallerySliderAdapter(activity, arrayListOf(item))
                activity.onPrepareOptionsMenu(menu)
                assertTrue(menu.findItem(R.id.delete_icon).isVisible)
            }
        }
    }
}
