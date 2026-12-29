package app.grapheneos.camera

import android.Manifest
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.settings.repository.SettingsRepository
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction.RequiresIdleRecorder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class SelfTimerRegressionTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    /** An activity on a dozing device is already stopped, and cannot be paused again. */
    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @get:Rule
    val composeRule = createEmptyComposeRule()

    /**
     * A countdown left running in the background used to keep ticking and fire its capture into a
     * camera that had already been unbound.
     */
    @Test
    fun selfTimer_isCancelledWhenTheActivityPauses() {
        launchRestoringSelfTimer(MainActivity::class.java) { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            // Only a resumed activity can be paused: moveToState below would otherwise be a no-op
            // and the test would pass without exercising the fix.
            assertEquals(Lifecycle.State.RESUMED, scenario.state)

            scenario.onActivity { activity ->
                activity.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO))
                activity.quickSettings.onAction(RequiresIdleRecorder.SelfTimerSelected(10.seconds))
                activity.viewfinder.onAction(CaptureAction.SelfTimerStartClicked)
                assertTrue(isSelfTimerRunning(activity))
            }

            scenario.moveToState(Lifecycle.State.CREATED)

            scenario.onActivity { activity ->
                assertFalse(isSelfTimerRunning(activity))
                assertNull(activity.previewOverlays.uiState.value.selfTimerRemaining)
                assertEquals(
                    CaptureButtonKind.Photo(extensionMode = null),
                    captureButtonKind(activity),
                )
            }

            // Closing from a stopped state waits out the whole activity lifecycle timeout: the
            // empty activity the framework stopped us with is already resumed, so the resume it
            // blocks on before finishing us never arrives.
            scenario.moveToState(Lifecycle.State.RESUMED)
        }
    }

    /**
     * Cancelling a countdown restores the controls it hid. Doing that with no countdown up would
     * hand them back in a mode that hides them for its own reasons.
     */
    @Test
    fun cancelTimer_withNoCountdownRunning_leavesQrModeControlsHidden() {
        launchRestoringSelfTimer(MainActivity::class.java) { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            // A countdown has to have run at least once for the bug to be reachable: the guard this
            // replaced asked whether a timer had ever been built, not whether one was up.
            scenario.onActivity { activity ->
                activity.quickSettings.onAction(RequiresIdleRecorder.SelfTimerSelected(1.seconds))
                activity.viewfinder.onAction(CaptureAction.SelfTimerStartClicked)
                activity.viewfinder.onAction(CaptureAction.SelfTimerCancelClicked)
                assertFalse(isSelfTimerRunning(activity))
            }

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.QR_SCAN))
            }
            waitUntil(scenario, "QR mode is active") {
                it.viewfinder.uiState.value.mode == CameraMode.QR_SCAN
            }

            scenario.onActivity { activity ->
                activity.viewfinder.onAction(CaptureAction.SelfTimerCancelClicked)

                val uiState = activity.viewfinder.uiState.value
                assertNull(uiState.shutterRow.endButton)
                assertFalse(uiState.cancelButtonVisible)
            }
        }
    }

    /**
     * The capture button's two branches are mutually exclusive, so a running countdown is proof the
     * tap was not spent taking a photo. Checking this from the outside is awkward enough to invite
     * being skipped: a dump waits for an idle UI, and the countdown retexts itself every second.
     */
    @Test
    fun captureButton_withATimerSet_startsTheCountdownInsteadOfCapturing() {
        launchRestoringSelfTimer(MainActivity::class.java) { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            scenario.onActivity { activity ->
                activity.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO))
                activity.quickSettings.onAction(RequiresIdleRecorder.SelfTimerSelected(10.seconds))
            }

            composeRule.onNodeWithContentDescription(R.string.capture).performClick()

            scenario.onActivity { activity ->
                assertTrue(isSelfTimerRunning(activity))
                assertEquals(10.seconds, activity.previewOverlays.uiState.value.selfTimerRemaining)
                assertTrue(captureButtonKind(activity) is CaptureButtonKind.SelfTimer)
                assertFalse(activity.viewfinder.uiState.value.isSettingsPanelAvailable)
            }
            composeRule.onNodeWithContentDescription(R.string.cancel_timer).assertExists()
            composeRule.onModeTab(CameraMode.PHOTO).assertDoesNotExist()

            scenario.onActivity { activity ->
                activity.viewfinder.onAction(CaptureAction.SelfTimerCancelClicked)
            }
        }
    }

    /** The same button cancels the countdown it started, and owes back everything it hid. */
    @Test
    fun captureButton_duringACountdown_cancelsItAndPutsTheControlsBack() {
        launchRestoringSelfTimer(MainActivity::class.java) { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            scenario.onActivity { activity ->
                activity.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO))
                activity.quickSettings.onAction(RequiresIdleRecorder.SelfTimerSelected(10.seconds))
            }

            composeRule.onNodeWithContentDescription(R.string.capture).performClick()
            scenario.onActivity { activity -> assertTrue(isSelfTimerRunning(activity)) }

            composeRule.onNodeWithContentDescription(R.string.cancel_timer).performClick()

            scenario.onActivity { activity ->
                assertFalse(isSelfTimerRunning(activity))
                assertNull(activity.previewOverlays.uiState.value.selfTimerRemaining)
                assertEquals(
                    CaptureButtonKind.Photo(extensionMode = null),
                    captureButtonKind(activity),
                )
                assertTrue(activity.viewfinder.uiState.value.isSettingsPanelAvailable)
            }
            composeRule.onNodeWithContentDescription(R.string.capture).assertExists()
            composeRule.onModeTab(CameraMode.PHOTO).assertExists()
        }
    }

    private fun isSelfTimerRunning(activity: MainActivity): Boolean {
        return activity.viewfinder.uiState.value.selfTimerRemaining != null
    }

    private fun captureButtonKind(activity: MainActivity): CaptureButtonKind {
        return activity.viewfinder.uiState.value.shutterRow.captureButton.kind
    }

    private fun <T : MainActivity> launchRestoringSelfTimer(
        activityClass: Class<T>,
        block: (ActivityScenario<T>) -> Unit,
    ) {
        ActivityScenario.launch(activityClass).use { scenario ->
            lateinit var repository: SettingsRepository
            scenario.onActivity { repository = it.settingsRepository }
            val stored = repository.settings.value.selfTimerDuration

            try {
                block(scenario)
            } finally {
                repository.update { it.copy(selfTimerDuration = stored) }
            }
        }
    }
}
