package app.grapheneos.camera.ui.components.lensswitchbutton

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import app.grapheneos.camera.ui.core.preview.PREVIEW_LENS_SWITCH_ICON
import app.grapheneos.camera.ui.core.theme.CameraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LensSwitchButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0
    private val haptics = mutableListOf<HapticFeedbackType>()
    private val hapticFeedback = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            haptics += hapticFeedbackType
        }
    }

    @Test
    fun lensSwitchButton_tapped_vibratesAndReportsTheTap() {
        composeRule.setContent {
            CameraTheme {
                CompositionLocalProvider(LocalHapticFeedback provides hapticFeedback) {
                    LensSwitchButton(
                        flipped = false,
                        onClick = { clicks += 1 },
                        icon = PREVIEW_LENS_SWITCH_ICON,
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }
        }

        composeRule.onNodeWithTag(TAG).performClick()

        composeRule.runOnIdle {
            assertEquals(1, clicks)
            assertEquals(listOf(HapticFeedbackType.VirtualKey), haptics)
        }
    }

    private companion object {
        private const val TAG = "lensSwitch"
    }
}
