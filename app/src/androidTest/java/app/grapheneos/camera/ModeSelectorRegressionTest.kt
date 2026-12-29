package app.grapheneos.camera

import android.Manifest
import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import androidx.camera.view.PreviewView
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.screen.PreviewFrameHolderImpl
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class ModeSelectorRegressionTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @get:Rule
    val composeRule = createEmptyComposeRule()

    /**
     * Switching mode rebinds the camera, which blocks the main thread for up to half a second. Run
     * on the lift, that block swallowed the strip's whole centring animation: the slider died under
     * the finger the moment it left, which is what still felt laggy once the strip itself was
     * tracking properly.
     */
    @Test
    fun liftingAFinger_letsTheStripSettleBeforeRebindingTheCamera() {
        assumeTrue("the strip cannot settle gradually with animations off", animatorsEnabled())

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val modes = awaitStrip(scenario)
            val startMode = currentMode(scenario)
            val target = nextTo(startMode, modes)

            dragTowards(scenario, from = startMode, to = target) { activity ->
                assertEquals(
                    "the camera rebound while the strip was still moving",
                    startMode,
                    activity.viewfinder.uiState.value.mode,
                )
            }

            waitUntil(scenario, "the camera switched once the strip had settled") {
                it.viewfinder.uiState.value.mode == target
            }
        }
    }

    /**
     * Anything that acts on the mode has to be able to overtake the settle, or a capture that lands
     * in the window would go to the mode being left behind. The camera key in QR mode only toggles
     * the torch, which it leaves alone, so the strip glides there.
     */
    @Test
    fun aCaptureDuringTheGlide_appliesTheModeTheStripWasHeadingFor() {
        assumeTrue("nothing is left to overtake with animations off", animatorsEnabled())

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val modes = awaitStrip(scenario)
            assumeTrue("there is no QR tab to glide to", modes.first() == CameraMode.QR_SCAN)
            selectMode(scenario, modes[1])

            dragTowards(scenario, from = modes[1], to = CameraMode.QR_SCAN)
            waitUntil(scenario, "the strip headed for QR") {
                it.viewfinder.uiState.value.modeTabs.targetMode == CameraMode.QR_SCAN
            }

            var isGliding = false
            var mode: CameraMode? = null
            scenario.onActivity { activity ->
                isGliding = activity.viewfinder.uiState.value.mode == modes[1]
                activity.viewfinder.onAction(CaptureAction.CaptureKeyPressed)
                mode = activity.viewfinder.uiState.value.mode
            }

            assumeTrue("the strip settled before it could be overtaken", isGliding)
            assertEquals(
                "the mode the strip was heading for never reached the camera",
                CameraMode.QR_SCAN,
                mode,
            )
        }
    }

    /**
     * The switch blurs the last preview frame behind the transition, and taking that frame reads it
     * back off the GPU synchronously -- a tenth of a second added to the freeze the rebind already
     * costs. Touching the strip has to get the copy going early enough for the switch to find one
     * waiting.
     */
    @Test
    fun draggingTheStrip_hasTheTransitionFrameReadyForTheModeSwitch() {
        assumeTrue("the switch cannot wait for a copy with animations off", animatorsEnabled())

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val modes = awaitStrip(scenario)
            val startMode = currentMode(scenario)
            val target = nextTo(startMode, modes)

            var prefetched: Bitmap? = null
            val touchedAt = SystemClock.uptimeMillis()
            dragTowards(scenario, from = startMode, to = target) { activity ->
                assertEquals(
                    "the camera switched before there was anything to check",
                    startMode,
                    activity.viewfinder.uiState.value.mode,
                )
                prefetched = activity.previewFrames.lastFrame
                assertNotNull("the drag started no copy of the preview", prefetched)
            }

            waitUntil(scenario, "the camera switched to $target") {
                it.viewfinder.uiState.value.mode == target
            }
            val switchedAfterMs = SystemClock.uptimeMillis() - touchedAt
            assumeTrue(
                "the switch came ${switchedAfterMs}ms after the touch, past the copy's freshness",
                switchedAfterMs < PreviewFrameHolderImpl.PREFETCH_FRESHNESS_MS,
            )
            scenario.onActivity {
                assertSame(
                    "the switch read a fresh frame back instead of using the one waiting for it",
                    prefetched,
                    it.previewFrames.lastFrame,
                )
            }
        }
    }

    /**
     * The rebind holds the main thread for half a second with the preview already gone, and the
     * stream state that used to raise the blurred stand-in only changes from inside that block --
     * so it reached the screen after the freeze it was there to cover, and the switch read as a
     * dead UI. It has to be up while the strip is still gliding.
     */
    @Test
    fun liftingAFinger_blursThePreviewBeforeTheCameraRebinds() {
        assumeTrue("nothing glides before the rebind with animations off", animatorsEnabled())

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val modes = awaitStrip(scenario)
            val startMode = currentMode(scenario)
            val target = nextTo(startMode, modes)

            dragTowards(scenario, from = startMode, to = target)

            var overlayWhileGliding: Int? = null
            waitUntil(scenario, "the strip took the release") { activity ->
                val uiState = activity.viewfinder.uiState.value
                val isGliding = uiState.modeTabs.targetMode == target && uiState.mode == startMode

                if (isGliding) {
                    overlayWhileGliding = activity.mainOverlay.visibility
                }
                isGliding || uiState.mode == target
            }

            assumeTrue(
                "the camera switched before the glide could be seen",
                overlayWhileGliding != null,
            )
            assertEquals(
                "the preview was left live over the freeze the switch is about to cost",
                View.VISIBLE,
                overlayWhileGliding,
            )
        }
    }

    /**
     * A copy that comes back empty is retried, and the touch that starts one can be the very touch
     * that sends the activity away -- the shutter in video mode raises a permission dialog, and the
     * surface goes with it. PixelCopy throws for a surface that has gone rather than reporting it,
     * and the retry runs on a bare thread of its own, so that threw the whole process away.
     */
    @Test
    fun leavingTheActivityUnderAPrefetch_doesNotTakeTheProcessDown() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val modes = awaitStrip(scenario)
            val nextMode = nextTo(currentMode(scenario), modes)

            scenario.onActivity { activity ->
                // Started against a surface the rebind has just emptied, so the copy comes back
                // with nothing and schedules the retry this is about.
                activity.viewfinder.onAction(CameraAction.ModeSelected(nextMode))
                activity.previewFrames.prefetch()
            }
            scenario.moveToState(Lifecycle.State.CREATED)
            // Outlast the retries, which is where the copy meets the surface the exit took away.
            Thread.sleep(RETRY_WINDOW_MS)

            scenario.moveToState(Lifecycle.State.RESUMED)
            waitUntil(scenario, "the camera came back") { cameraSession(it).camera != null }
        }
    }

    /**
     * Photo and video preview at different aspect ratios, so a switch between them resizes the box
     * the transition still is sitting in -- and the still is of the camera being left behind. Left
     * to the layout's fitStart it shrank to fit the new shape, putting a black bar down the side of
     * the preview for as long as the new camera took to start streaming.
     */
    @Test
    fun aSwitchThatReshapesThePreview_leavesNoBarBesideTheTransitionStill() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitStrip(scenario)

            for (mode in listOf(CameraMode.VIDEO, CameraMode.PHOTO)) {
                scenario.onActivity { releaseStrip(it, mode) }

                // The rebind that applies the new ratio runs whole inside one message, so a poll
                // that sees the mode has landed sees a layout the resize has already asked for.
                waitUntil(scenario, "the preview took $mode's aspect ratio") {
                    it.viewfinder.uiState.value.mode == mode && !it.previewView.isLayoutRequested
                }

                scenario.onActivity { activity ->
                    // Once the still is up its geometry outlives the transition, so this reads the
                    // same mismatch the eye had to catch mid-switch.
                    val overlay = activity.mainOverlay
                    val still = overlay.drawable
                    assumeTrue(
                        "no frame was copied in time to stand in for the preview",
                        still != null,
                    )
                    val drawn = RectF(
                        0f,
                        0f,
                        still!!.intrinsicWidth.toFloat(),
                        still.intrinsicHeight.toFloat(),
                    )
                    overlay.imageMatrix.mapRect(drawn)

                    assertTrue(
                        "entering $mode drew the still as " +
                            "${drawn.width()}x${drawn.height()} in a " +
                            "${overlay.width}x${overlay.height} preview",
                        drawn.left <= 0f && drawn.top <= 0f &&
                            drawn.right >= overlay.width && drawn.bottom >= overlay.height,
                    )
                }
            }
        }
    }

    @Test
    fun takingBackASwitchMidGlide_doesNotStrandTheTransition() {
        assumeTrue(
            "the switch lands before it can be taken back with animations off",
            animatorsEnabled(),
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val modes = awaitStrip(scenario)

            // The transition only goes up over a frame to blur, and nothing has taken one yet.
            scenario.onActivity { it.previewFrames.prefetch() }
            waitUntil(scenario, "a frame is ready to blur") { it.previewFrames.lastFrame != null }

            val startMode = currentMode(scenario)
            scenario.onActivity { activity ->
                releaseStrip(activity, nextTo(startMode, modes))

                assertEquals(
                    "the switch reached the camera before it could be taken back",
                    startMode,
                    activity.viewfinder.uiState.value.mode,
                )
                assertEquals(
                    "the switch put up no transition to strand",
                    View.VISIBLE,
                    activity.mainOverlay.visibility,
                )

                // Back to the tab the camera never left, in the window the first switch is still
                // gliding through.
                releaseStrip(activity, startMode)
            }

            waitUntil(scenario, "the transition came back down off the live preview") {
                it.mainOverlay.visibility != View.VISIBLE
            }
            scenario.onActivity {
                assertEquals(
                    "the camera left the mode the strip came back to",
                    startMode,
                    it.viewfinder.uiState.value.mode,
                )
            }
        }
    }

    private fun animatorsEnabled(): Boolean {
        return ValueAnimator.areAnimatorsEnabled()
    }

    // A neighbouring mode, whichever side of [mode] the strip has one on.
    private fun nextTo(
        mode: CameraMode,
        modes: List<CameraMode>,
    ): CameraMode {
        val index = modes.indexOf(mode)

        return modes.getOrElse(index + 1) { modes[index - 1] }
    }

    private fun <A : MainActivity> awaitStrip(scenario: ActivityScenario<A>): List<CameraMode> {
        awaitModeTabs(scenario)

        var modes = emptyList<CameraMode>()
        scenario.onActivity {
            modes = it.viewfinder.uiState.value.modeTabs.modes
        }
        assertTrue("a strip of ${modes.size} modes cannot be dragged across", modes.size >= 2)

        // A surface the camera has not filled yet has no frame to copy and nothing to blur, so a
        // gesture dispatched before this would be testing the wrong half of the switch.
        waitUntil(scenario, "the preview is streaming") {
            it.previewView.previewStreamState.value == PreviewView.StreamState.STREAMING
        }
        composeRule.waitForIdle()

        return modes
    }

    private fun <A : MainActivity> currentMode(scenario: ActivityScenario<A>): CameraMode {
        var mode = CameraMode.PHOTO
        scenario.onActivity { mode = it.viewfinder.uiState.value.mode }

        return mode
    }

    private fun <A : MainActivity> selectMode(
        scenario: ActivityScenario<A>,
        mode: CameraMode,
    ) {
        scenario.onActivity { it.viewfinder.onAction(CameraAction.ModeSelected(mode)) }
        waitUntil(scenario, "$mode is bound") { cameraSession(it).boundCamera.value?.mode == mode }
        waitUntil(scenario, "the preview is streaming") {
            it.previewView.previewStreamState.value == PreviewView.StreamState.STREAMING
        }
        composeRule.waitForIdle()
    }

    // Two thirds of the way over: past the halfway point that decides the mode, but short of its
    // centre, so the strip still has somewhere to glide to.
    private fun <A : MainActivity> dragTowards(
        scenario: ActivityScenario<A>,
        from: CameraMode,
        to: CameraMode,
        onLift: (A) -> Unit = {},
    ) {
        val start = composeRule.modeTabCenterInWindow(from)
        val target = composeRule.modeTabCenterInWindow(to)

        dragStrip(
            scenario = scenario,
            from = start,
            byX = (start.x - target.x) * 2 / 3,
            onLift = onLift,
        )
    }

    private fun releaseStrip(
        activity: MainActivity,
        mode: CameraMode,
    ) {
        activity.viewfinder.onAction(CameraAction.ModeStrip.Released(mode))
    }

    private companion object {
        private const val RETRY_WINDOW_MS = 400L
    }
}
