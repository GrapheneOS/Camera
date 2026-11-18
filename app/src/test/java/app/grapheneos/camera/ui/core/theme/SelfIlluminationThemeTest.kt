package app.grapheneos.camera.ui.core.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SelfIlluminationThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun selfIllumination_darkensWhatIsDrawnOnTheBackground() {
        var unlit = Color.Unspecified
        var lit = Color.Unspecified

        composeRule.setContent {
            CameraTheme(darkTheme = true) {
                SelfIlluminationTheme(selfIlluminating = false) {
                    unlit = MaterialTheme.cameraColors.onBackground
                }
                SelfIlluminationTheme(selfIlluminating = true) {
                    lit = MaterialTheme.cameraColors.onBackground
                }
            }
        }

        composeRule.runOnIdle {
            assertEquals(Color.White, unlit)
            assertEquals(
                cameraColorScheme(
                    context = context,
                    darkTheme = false,
                ).onBackground,
                lit,
            )
        }
    }
}
