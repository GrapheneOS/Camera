package app.grapheneos.camera

import android.Manifest
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class SettingsPanelRegressionTest {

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
     * Back used to fall through the panel to the activity, which left the panel on screen and
     * sent the camera to the background.
     */
    @Test
    fun back_dismissesTheSettingsPanel() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            scenario.onActivity {
                it.viewfinder.onAction(SettingsAction.QuickSettingsButtonClicked)
            }
            waitUntil(scenario, "the settings panel takes back") { interceptsBack(it) }

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitUntil(scenario, "the settings panel is dismissed") { !interceptsBack(it) }

            assertEquals(Lifecycle.State.RESUMED, scenario.state)
        }
    }

    /**
     * Back belongs to the panel only while the panel is up. A callback left enabled would swallow
     * back for the rest of the session, and one never enabled would not dismiss the panel at all.
     */
    @Test
    fun backIsIntercepted_onlyWhileTheSettingsPanelIsUp() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            scenario.onActivity { activity ->
                assertFalse(interceptsBack(activity))

                activity.viewfinder.onAction(SettingsAction.QuickSettingsButtonClicked)
            }
            waitUntil(scenario, "the settings panel takes back") { interceptsBack(it) }

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.Preview.Tapped)
            }
            waitUntil(scenario, "the settings panel gives back up") { !interceptsBack(it) }
        }
    }

    @Test
    fun swipingUpTheModeStrip_opensTheSettingsPanel() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitPhotoMode(scenario)

            composeRule.onModeTab(CameraMode.PHOTO).performTouchInput {
                swipeUp(startY = centerY, endY = centerY - SWIPE_PX)
            }

            waitUntil(scenario, "the settings panel opened") { interceptsBack(it) }
        }
    }

    /** The strip takes a sideways drag, so the sheet that a vertical one opens stays shut. */
    @Test
    fun swipingTheModeStripSideways_changesTheModeAndLeavesThePanelShut() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitPhotoMode(scenario)

            composeRule.onModeTab(CameraMode.PHOTO).performTouchInput {
                swipeLeft(startX = centerX, endX = centerX - SWIPE_PX)
            }

            waitUntil(scenario, "the strip switched to video") {
                it.viewfinder.uiState.value.mode == CameraMode.VIDEO
            }
            scenario.onActivity { assertFalse(interceptsBack(it)) }
        }
    }

    private fun awaitPhotoMode(scenario: ActivityScenario<MainActivity>) {
        awaitModeTabs(scenario)
        scenario.onActivity { it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO)) }
        waitUntil(scenario, "photo mode is bound") {
            cameraSession(it).boundCamera.value?.mode == CameraMode.PHOTO
        }
    }

    private fun interceptsBack(activity: MainActivity): Boolean {
        return activity.onBackPressedDispatcher.hasEnabledCallbacks()
    }

    private companion object {
        private const val SWIPE_PX = 400f
    }
}
