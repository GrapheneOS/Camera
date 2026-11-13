package app.grapheneos.camera

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.MediaStore
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.ui.activities.CaptureActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CaptureSessionRegressionTest {

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @Test
    fun cancelButton_closesTheSessionWithoutAResult() {
        val intent = Intent(
            InstrumentationRegistry.getInstrumentation().targetContext,
            CaptureActivity::class.java,
        ).setAction(MediaStore.ACTION_IMAGE_CAPTURE)

        ActivityScenario.launchActivityForResult<CaptureActivity>(intent).use { scenario ->
            waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }

            scenario.onActivity { activity ->
                activity.cancelButtonView.performClick()
            }

            assertEquals(Activity.RESULT_CANCELED, scenario.result.resultCode)
        }
    }
}
