package app.grapheneos.camera

import android.Manifest
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class PreviewSwipeTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @Test
    fun flingingThePreviewDown_switchesTheCamera() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)
            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.PHOTO))
            }
            waitUntil(scenario, "photo mode is bound") {
                cameraSession(it).boundCamera.value?.mode == CameraMode.PHOTO
            }

            var lensFacing = LensFacing.BACK
            var hasOppositeLens = false
            scenario.onActivity { activity ->
                lensFacing = activity.viewfinder.uiState.value.lensFacing
                hasOppositeLens = cameraSession(activity).isLensFacingSupported(
                    lensFacing = lensFacing.opposite(),
                    extensionMode = null,
                )
            }
            assumeTrue("this device has a single camera", hasOppositeLens)

            scenario.onActivity { flingDown(it) }

            waitUntil(scenario, "the fling switched the camera") {
                it.viewfinder.uiState.value.lensFacing == lensFacing.opposite()
            }
        }
    }
}
