package app.grapheneos.camera

import android.Manifest
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class QuickVideoBindRegressionTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @Test
    fun photoMode_withAVideoBesideThePhoto_stillSavesPictures() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)
            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO))
            }
            waitUntil(scenario, "photo mode is bound") {
                cameraSession(it).boundCamera.value?.mode == CameraMode.PHOTO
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

            scenario.onActivity { activity ->
                assertNotNull(cameraSession(activity).videoCapture)
                activity.viewfinder.onAction(CaptureAction.ShutterClicked)
            }

            waitUntil(scenario, "the picture is saved", timeoutMs = 20_000) {
                val uri = storedLastCapturedItem(it)?.uri
                uri != null && uri != previousUri
            }
            scenario.onActivity { activity ->
                storedLastCapturedItem(activity)?.uri?.let { uri ->
                    activity.contentResolver.delete(uri, null, null)
                }
            }
        }
    }
}
