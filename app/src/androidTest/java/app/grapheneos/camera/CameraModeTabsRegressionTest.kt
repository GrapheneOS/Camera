package app.grapheneos.camera

import android.Manifest
import android.content.Intent
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.activities.CaptureActivity
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.activities.VideoCaptureActivity
import app.grapheneos.camera.ui.activities.VideoOnlyActivity
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class CameraModeTabsRegressionTest {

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
     * The tab strip used to highlight whatever the user last touched, so a mode changed from code
     * (a failed extension bind, the QR tile) left it pointing at another mode.
     */
    @Test
    fun tabStrip_followsAModeChangedFromCode() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))
            }
            composeRule.onModeTab(CameraMode.VIDEO).assertIsSelected()

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO))
            }
            composeRule.onModeTab(CameraMode.PHOTO).assertIsSelected()
        }
    }

    /**
     * The strip was only made transparent there, and a transparent strip still takes taps: a
     * disabled parent does not disable its children.
     */
    @Test
    fun videoOnlyActivity_buildsNoModeTabs() {
        ActivityScenario.launch(VideoOnlyActivity::class.java).use { assertNoModeTabs(it) }
    }

    /**
     * A capture session hides the strip but used to keep its tabs, so the swipe handlers -- which
     * read the tab model, not the strip -- could still switch modes there.
     */
    @Test
    fun captureSessions_buildNoModeTabs() {
        launchCaptureSession(CaptureActivity::class.java, MediaStore.ACTION_IMAGE_CAPTURE)
            .use { assertNoModeTabs(it) }
        launchCaptureSession(VideoCaptureActivity::class.java, MediaStore.ACTION_VIDEO_CAPTURE)
            .use { assertNoModeTabs(it) }
    }

    /**
     * An app that asked for a single photo got the camera switched to another mode behind its back
     * when the user flung the preview, because only the strip was hidden, not the tabs behind it.
     */
    @Test
    fun flingInACaptureSession_leavesTheModeAlone() {
        // Prove the synthetic fling reaches onFling() at all: without this leg the assertion below
        // would hold just as well for a fling that never registered.
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)

            var nextMode: CameraMode? = null
            scenario.onActivity { activity ->
                val uiState = activity.viewfinder.uiState.value
                val modes = uiState.modeTabs.modes
                val mode = uiState.mode
                val next = modes.getOrNull(modes.indexOf(mode) - 1)
                assertNotNull("no mode to the right of $mode", next)
                nextMode = next

                flingRight(activity)
            }

            // The strip slides to the new mode before the camera rebinds, so the switch lands a
            // few frames after the fling rather than inside it.
            waitUntil(scenario, "the fling switched the mode to $nextMode") {
                it.viewfinder.uiState.value.mode == nextMode
            }
        }

        launchCaptureSession(CaptureActivity::class.java, MediaStore.ACTION_IMAGE_CAPTURE)
            .use { scenario ->
                waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

                // Flinging before the tabs were built would pass whether or not any get built
                Thread.sleep(TAB_BUILD_DWELL_MS)

                scenario.onActivity { activity ->
                    flingLeft(activity)
                    assertEquals(CameraMode.PHOTO, activity.viewfinder.uiState.value.mode)
                }
            }
    }

    private fun <A : MainActivity> assertNoModeTabs(scenario: ActivityScenario<A>) {
        waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

        // Asserting straight after the bind would also hold while a build was merely still
        // pending, so outlast the extension probe round that used to precede one.
        Thread.sleep(TAB_BUILD_DWELL_MS)

        scenario.onActivity {
            assertEquals(
                "${it.javaClass.simpleName} built mode tabs",
                emptyList<CameraMode>(),
                it.viewfinder.uiState.value.modeTabs.modes,
            )
        }
    }

    private fun <A : MainActivity> launchCaptureSession(
        activityClass: Class<A>,
        action: String,
    ): ActivityScenario<A> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return ActivityScenario.launch(Intent(context, activityClass).setAction(action))
    }

    private companion object {
        private const val TAB_BUILD_DWELL_MS = 2000L
    }
}
