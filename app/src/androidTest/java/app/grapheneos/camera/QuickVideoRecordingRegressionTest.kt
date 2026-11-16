package app.grapheneos.camera

import android.Manifest
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuickVideoRecordingRegressionTest {

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @Test
    fun holdingTheShutterInPhotoMode_recordsAVideoSavedOnRelease() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)
            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.CAMERA))
            }
            waitUntil(scenario, "photo mode is bound") {
                cameraSession(it).boundCamera.value?.mode == CameraMode.CAMERA
            }

            var isVideoBound = false
            var previousUri: Uri? = null
            scenario.onActivity { activity ->
                isVideoBound = cameraSession(activity).videoCapture != null
                previousUri = storedLastCapturedItem(activity)?.uri
            }
            assumeTrue(
                "this camera cannot keep the photo whole beside a video",
                isVideoBound,
            )

            scenario.onActivity { it.viewfinder.onAction(CaptureAction.ShutterHold.Started) }
            waitUntil(scenario, "a second is recorded", timeoutMs = 20_000) {
                it.viewfinder.uiState.value.recording.duration >= 1.seconds
            }
            scenario.onActivity { it.viewfinder.onAction(CaptureAction.ShutterHold.Released) }

            waitUntil(scenario, "the video is saved", timeoutMs = 20_000) {
                val item = storedLastCapturedItem(it)
                item != null && item.uri != previousUri && item.type == CapturedItemType.VIDEO
            }
            scenario.onActivity { activity ->
                assertEquals(CameraMode.CAMERA, activity.viewfinder.uiState.value.mode)
                storedLastCapturedItem(activity)?.uri?.let { uri ->
                    activity.contentResolver.delete(uri, null, null)
                }
            }
        }
    }
}
