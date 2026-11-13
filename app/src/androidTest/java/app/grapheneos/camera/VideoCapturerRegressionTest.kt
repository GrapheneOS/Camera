package app.grapheneos.camera

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import android.util.StateSet
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CaptureOutputRepositoryImpl
import app.grapheneos.camera.data.media.store.videoCollectionUri
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.activities.VideoCaptureActivity
import app.grapheneos.camera.ui.activities.VideoOnlyActivity
import app.grapheneos.camera.ui.common.TunePlayer
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.just
import io.mockk.mockk
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoCapturerRegressionTest {

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
    )

    /** Recording only starts once the preview window is visible and producing frames. */
    @get:Rule
    val screenAwake = ScreenAwakeRule()

    /** Reports the sound played twice, like a MediaPlayer error followed by normal completion. */
    private fun doubleFiringTunePlayer(activity: MainActivity): TunePlayer {
        return mockk(relaxed = true) {
            coEvery { playRecordingStartSound(soundEnabled = any()) } coAnswers {
                activity.viewfinder.onAction(
                    RecordingAction.StartSoundPlayed(recordingId = FIRST_RECORDING_ID),
                )
            }
        }
    }

    /** Returns at once, skipping the sound. */
    private fun immediateTunePlayer(): TunePlayer {
        return mockk(relaxed = true) {
            coEvery { playRecordingStartSound(soundEnabled = any()) } just Runs
        }
    }

    /** Holds the sound until the test releases it. */
    private fun manualTunePlayer(startSound: HeldStartSound): TunePlayer {
        return mockk(relaxed = true) {
            coEvery { playRecordingStartSound(soundEnabled = any()) } coAnswers {
                startSound.await()
            }
        }
    }

    private fun <A : MainActivity> waitForStartSound(
        scenario: ActivityScenario<A>,
        startSound: HeldStartSound,
    ) {
        waitUntil(scenario, "the start sound is requested") { startSound.isRequested }
    }

    /**
     * Regression test for the production crash: a duplicated start-sound callback must not
     * reach PendingRecording.start twice ("A recording is already in progress").
     */
    @Test
    fun startRecording_toleratesDuplicateStartSoundCallback() {
        recordingTest { scenario ->
            scenario.onActivity { activity ->
                activity.tunePlayer = doubleFiringTunePlayer(activity)
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }

            waitUntil(scenario, "recording has started") { hasRecordingStarted(it) }

            scenario.onActivity { stopRecording(it) }
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }
        }
    }

    /**
     * Stopping while the recording is still held behind the start sound must abandon it: no
     * recording, no leftover output entry, and the recorder stays usable.
     */
    @Test
    fun stopRecording_duringDeferredStart_cancelsTheStart() {
        recordingTest { scenario ->
            val pendingBefore = pendingVideoCount()

            val startSound = HeldStartSound()
            scenario.onActivity { activity ->
                activity.tunePlayer = manualTunePlayer(startSound)
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
                assertTrue(isRecording(activity))
            }
            waitForStartSound(scenario, startSound)

            scenario.onActivity { activity ->
                stopRecording(activity)
                startSound.release()
                assertFalse(isRecording(activity))
            }

            waitUntil(scenario, "the abandoned output is deleted") {
                pendingVideoCount() == pendingBefore
            }

            // A fresh recording must still work after the abandoned one.
            scenario.onActivity { activity ->
                activity.tunePlayer = immediateTunePlayer()
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }
            waitUntil(scenario, "recording has started") { hasRecordingStarted(it) }
            scenario.onActivity { stopRecording(it) }
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }
        }
    }

    /** A pause requested while the start sound plays must hold once the sound ends. */
    @Test
    fun pauseDuringDeferredStart_appliesWhenRecordingStarts() {
        recordingTest { scenario ->
            val startSound = HeldStartSound()
            scenario.onActivity { activity ->
                activity.tunePlayer = manualTunePlayer(startSound)
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }
            waitForStartSound(scenario, startSound)
            scenario.onActivity { activity ->
                setPaused(activity, paused = true)
                startSound.release()
            }

            // A fixed dwell, not a waitUntil: the assertion below is that the timer does *not*
            // tick, and an absence cannot be polled for. Three seconds spans several tick periods.
            Thread.sleep(3000)

            scenario.onActivity { activity ->
                assertTrue(isRecording(activity))
                assertEquals(
                    activity.getString(R.string.start_value_timer),
                    activity.timerView.text.toString(),
                )
                setPaused(activity, paused = false)
                stopRecording(activity)
            }
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }
        }
    }

    /**
     * A recording that finalizes without usable output must not leave an orphaned pending
     * entry. Paused from the start, it produces no frames, so ERROR_NO_VALID_DATA is
     * deterministic.
     */
    @Test
    fun failedRecording_doesNotLeaveOrphanedOutputEntry() {
        recordingTest { scenario ->
            val pendingBefore = pendingVideoCount()

            val startSound = HeldStartSound()
            scenario.onActivity { activity ->
                activity.tunePlayer = manualTunePlayer(startSound)
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }
            waitForStartSound(scenario, startSound)
            scenario.onActivity { activity ->
                setPaused(activity, paused = true)
                startSound.release()
            }
            // Let the recorder reach paused-recording, so that stopping it finalizes with
            // ERROR_NO_VALID_DATA rather than racing the start
            Thread.sleep(300)
            scenario.onActivity { stopRecording(it) }
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }

            waitUntil(scenario, "the abandoned output is deleted") {
                pendingVideoCount() == pendingBefore
            }
        }
    }

    /**
     * Regression test for the production crash: skinned devices wrap the capture button shape
     * in a selector or layer-list, and the corner-radius animation cast the wrapper straight
     * to GradientDrawable (ClassCastException in onRecordingStart/afterRecordingStops).
     */
    @Test
    fun recordingUiAnimations_unwrapWrappedCaptureButtonDrawable() {
        recordingTest { scenario ->
            val shape = GradientDrawable()
            var dp8 = 0f
            var dp16 = 0f
            scenario.onActivity { activity ->
                dp8 = 8 * activity.resources.displayMetrics.density
                dp16 = 16 * activity.resources.displayMetrics.density
                val selector = StateListDrawable().apply { addState(StateSet.WILD_CARD, shape) }
                activity.captureButton.setImageDrawable(LayerDrawable(arrayOf(selector)))
                activity.tunePlayer = immediateTunePlayer()
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }

            // The animation reaching the nested shape proves the unwrapping worked.
            waitUntil(scenario, "corner radius animated to the recording shape") {
                abs(shape.cornerRadius - dp8) < 0.5f
            }

            scenario.onActivity { stopRecording(it) }
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }
            waitUntil(scenario, "corner radius animated back") {
                abs(shape.cornerRadius - dp16) < 0.5f
            }
        }
    }

    /** A drawable with no shape inside must skip the animation, not crash the recording. */
    @Test
    fun recordingUi_toleratesUnknownCaptureButtonDrawable() {
        recordingTest { scenario ->
            scenario.onActivity { activity ->
                activity.captureButton.setImageDrawable(ColorDrawable(Color.RED))
                activity.tunePlayer = immediateTunePlayer()
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }
            waitUntil(scenario, "recording UI is shown") {
                it.timerView.visibility == View.VISIBLE
            }

            scenario.onActivity { stopRecording(it) }
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }
        }
    }

    /**
     * A recording killed with the process leaves its output entry pending forever, holding the name
     * and the space. Nothing used to clean those up.
     */
    @Test
    fun stalePendingRecordings_areReaped() {
        runTest {
            val uri = insertPendingRecording()
            try {
                // A cutoff in the future stands in for an entry old enough to be an orphan
                deleteStalePendingVideos(olderThan = (-2).seconds)
                assertFalse(pendingRecordingExists(uri))
            } finally {
                deletePendingRecording(uri)
            }
        }
    }

    /** An in-flight recording is pending too, and reaping one would throw away the capture. */
    @Test
    fun freshPendingRecordings_surviveTheReaper() {
        runTest {
            val uri = insertPendingRecording()
            try {
                deleteStalePendingVideos(olderThan = 1.hours)
                assertTrue(pendingRecordingExists(uri))
            } finally {
                deletePendingRecording(uri)
            }
        }
    }

    /**
     * A fling used to rebind the camera out from under a running recorder. VIDEO is the last mode
     * in the strip, so the reachable direction out of it is the one onSwipeRight() serves; that is
     * where the guard has to hold.
     */
    @Test
    fun flingWhileRecording_leavesTheRecordingAlone() {
        // Not recordingTest(): that waits for a bound video use case at launch, and MainActivity
        // starts in whichever mode was last used -- the switch below is what binds the recorder.
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))
            }
            waitUntil(scenario, "video use case is bound") {
                cameraSession(it).videoCapture != null
            }

            val capturedBefore = lastCapturedUri(scenario)

            try {
                scenario.onActivity { activity ->
                    activity.tunePlayer = immediateTunePlayer()
                    activity.viewfinder.onAction(RecordingAction.RecordingRequested)
                }
                waitUntil(scenario, "recording has started") { hasRecordingStarted(it) }

                var mode: CameraMode? = null
                var stillRecording = false
                scenario.onActivity { activity ->
                    // Prove the fling reaches a mode it could switch to, so the assertions below
                    // cannot pass merely because there was nowhere to go.
                    val tabs = activity.tabLayout
                    assertNotNull(
                        "no mode to the right of ${activity.viewfinder.uiState.value.mode}",
                        tabs.getTabAt(tabs.selectedTabPosition - 1)
                    )

                    flingRight(activity)
                    mode = activity.viewfinder.uiState.value.mode
                    stillRecording = isRecording(activity)
                }

                assertEquals(CameraMode.VIDEO, mode)
                assertTrue("the recording was cut short", stillRecording)
            } finally {
                stopAndDeleteRecording(scenario, capturedBefore)
            }
        }
    }

    /**
     * Leaving a capture session while it records finalizes the recording after the preview is gone:
     * the confirm UI used to be built there and then, off a PreviewView with no bitmap left to give.
     */
    @Test
    fun leavingACaptureSessionWhileRecording_defersThePreview() {
        val intent = Intent(targetContext, VideoCaptureActivity::class.java)
            .setAction(MediaStore.ACTION_VIDEO_CAPTURE)

        recordingTest({ ActivityScenario.launch<VideoCaptureActivity>(intent) }) { scenario ->
            scenario.onActivity { activity ->
                activity.tunePlayer = immediateTunePlayer()
                activity.viewfinder.onAction(RecordingAction.RecordingRequested)
            }
            waitUntil(scenario, "recording has started") { hasRecordingStarted(it) }
            // A recording that wrote nothing is thrown away, and leaves no preview to defer
            waitUntil(scenario, "recording has content") {
                it.viewfinder.uiState.value.recording.duration >= 1.seconds
            }

            // Stops the activity, which stops the recording; the finalize event that used to crash
            // lands afterwards, on the main thread of a stopped activity.
            scenario.moveToState(Lifecycle.State.CREATED)
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }

            scenario.moveToState(Lifecycle.State.RESUMED)

            waitUntil(scenario, "the preview the finalize deferred arrives") {
                it.binding.confirmButton.visibility == View.VISIBLE
            }
        }
    }

    /**
     * The strip is only hidden once a recording really starts, so a tap on it while the start sound
     * still played rebound the camera and left the queued recording to start on a dead recorder.
     */
    @Test
    fun tappingAModeTabDuringTheDeferredStart_leavesTheModeAlone() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }
            waitUntil(scenario, "mode tabs are built") { it.tabLayout.tabCount > 0 }

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))
            }
            waitUntil(scenario, "video use case is bound") {
                cameraSession(it).videoCapture != null
            }

            val startSound = HeldStartSound()
            var mode: CameraMode? = null
            var highlighted: CameraMode? = null
            val capturedBefore = lastCapturedUri(scenario)

            try {
                scenario.onActivity { activity ->
                    activity.tunePlayer = manualTunePlayer(startSound)
                    activity.viewfinder.onAction(RecordingAction.RecordingRequested)
                    assertTrue(isRecording(activity))

                    assertTrue(
                        "no CAMERA tab to tap",
                        CameraMode.CAMERA in activity.tabLayout.getAllModes(),
                    )

                    // What both of the strip's touch listeners do with a tap
                    activity.viewfinder.onAction(CameraAction.ModeStrip.Released(CameraMode.CAMERA))

                    mode = activity.viewfinder.uiState.value.mode
                    highlighted = activity.tabLayout.selectedMode
                }

                waitForStartSound(scenario, startSound)

                // Abandon the queued start rather than record for real: the damage is done or not
                // by now, and a cancelled start leaves nothing behind to clean up.
                scenario.onActivity { activity ->
                    stopRecording(activity)
                    startSound.release()
                    assertFalse(isRecording(activity))
                }

                assertEquals(CameraMode.VIDEO, mode)
                assertEquals(CameraMode.VIDEO, highlighted)
            } finally {
                stopAndDeleteRecording(scenario, capturedBefore)
            }
        }
    }

    private fun isRecording(activity: MainActivity): Boolean {
        return activity.viewfinder.uiState.value.recording.isActive
    }

    private fun hasRecordingStarted(activity: MainActivity): Boolean {
        return activity.viewfinder.uiState.value.recording.timerVisible
    }

    private fun stopRecording(activity: MainActivity) {
        activity.viewfinder.onAction(RecordingAction.RecordingStopRequested)
    }

    private fun setPaused(activity: MainActivity, paused: Boolean) {
        activity.viewfinder.onAction(RecordingAction.RecordingPauseToggled(paused = paused))
    }

    private fun recordingTest(body: (ActivityScenario<VideoOnlyActivity>) -> Unit) {
        recordingTest({ ActivityScenario.launch(VideoOnlyActivity::class.java) }, body)
    }

    /**
     * Hands [body] an activity whose recorder is ready, and cleans up after it either way: a failed
     * assertion used to leave the recording it had started behind on the device.
     */
    private fun <A : MainActivity> recordingTest(
        launch: () -> ActivityScenario<A>,
        body: (ActivityScenario<A>) -> Unit,
    ) {
        launch().use { scenario ->
            waitUntil(scenario, "video use case is bound") {
                cameraSession(it).camera != null && cameraSession(it).videoCapture != null
            }
            val capturedBefore = lastCapturedUri(scenario)
            try {
                body(scenario)
            } finally {
                stopAndDeleteRecording(scenario, capturedBefore)
            }
        }
    }

    /**
     * Every step is best-effort: this also runs after a failed assertion, where the activity may
     * already be gone and where throwing would replace the failure the test is reporting.
     */
    private fun <A : MainActivity> stopAndDeleteRecording(
        scenario: ActivityScenario<A>,
        capturedBefore: Uri?,
    ) {
        runCatching { scenario.onActivity { stopRecording(it) } }
        runCatching {
            waitUntil(scenario, "recording is finalized") { !isRecording(it) }
        }
        runCatching { deleteNewCapture(scenario, capturedBefore) }
    }

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private suspend fun TestScope.deleteStalePendingVideos(olderThan: Duration) {
        val repository = CaptureOutputRepositoryImpl(
            contentResolver = targetContext.contentResolver,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        repository.deleteStalePendingVideos(olderThan = olderThan)
    }

    private fun insertPendingRecording(): Uri {
        val values = ContentValues().apply {
            val prefix = CapturedItemType.VIDEO.namePrefix
            put(MediaColumns.DISPLAY_NAME, "${prefix}20260724_153012_stale.mp4")
            put(MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaColumns.IS_PENDING, 1)
        }
        return targetContext.contentResolver.insert(videoCollectionUri, values)!!
    }

    /** Deleting an entry the reaper already took throws, so only clean up what is still there. */
    private fun deletePendingRecording(uri: Uri) {
        if (pendingRecordingExists(uri)) {
            targetContext.contentResolver.delete(uri, null, null)
        }
    }

    private fun pendingRecordingExists(uri: Uri): Boolean {
        @Suppress("DEPRECATION")
        val pendingUri = MediaStore.setIncludePending(uri)
        return targetContext.contentResolver
            .query(pendingUri, arrayOf(MediaColumns._ID), null, null, null)
            ?.use { it.count == 1 } ?: false
    }

    private fun <A : MainActivity> lastCapturedUri(scenario: ActivityScenario<A>): Uri? {
        var uri: Uri? = null
        scenario.onActivity { uri = storedLastCapturedItem(it)?.uri }
        return uri
    }

    /** Keeps test runs from accumulating videos on the device. */
    private fun <A : MainActivity> deleteNewCapture(scenario: ActivityScenario<A>, previous: Uri?) {
        runCatching {
            waitUntil(scenario, "the new capture is stored", timeoutMs = 2_000) {
                storedLastCapturedItem(it)?.uri != previous
            }
        }
        scenario.onActivity { activity ->
            val item = storedLastCapturedItem(activity) ?: return@onActivity
            if (item.uri != previous) {
                try {
                    activity.contentResolver.delete(item.uri, null, null)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private class HeldStartSound {

        @Volatile
        var isRequested = false
            private set

        private val released = CompletableDeferred<Unit>()

        suspend fun await() {
            isRequested = true
            released.await()
        }

        fun release() {
            released.complete(Unit)
        }
    }

    private companion object {
        // Each test starts a fresh activity, whose recorder numbers its recordings from one.
        const val FIRST_RECORDING_ID = 1
    }
}
