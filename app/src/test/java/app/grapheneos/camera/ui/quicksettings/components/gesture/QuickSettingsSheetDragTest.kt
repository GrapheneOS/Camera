package app.grapheneos.camera.ui.quicksettings.components.gesture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QuickSettingsSheetDragTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val state = QuickSettingsSheetState(
        settleVelocity = SETTLE_VELOCITY,
        minFlingDistance = MIN_FLING_DISTANCE,
    ).also { it.updateHeight(height = HEIGHT) }
    private val settles = mutableListOf<Boolean>()

    @Test
    fun swipingUp_opensTheSheetAndSwipingDown_closesIt() {
        setContent(enabled = true)

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeUp() }
        composeRule.onNodeWithTag(TAG).performTouchInput { swipeDown() }

        composeRule.runOnIdle { assertEquals(listOf(true, false), settles) }
    }

    @Test
    fun swipingDownAHiddenSheet_leavesItAlone() {
        setContent(enabled = true)

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeDown() }

        composeRule.runOnIdle {
            assertEquals(emptyList<Boolean>(), settles)
            assertFalse(state.sheet.isDragging)
        }
    }

    @Test
    fun whileDisabled_leavesTheSheetAlone() {
        setContent(enabled = false)

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeUp() }

        composeRule.runOnIdle {
            assertEquals(emptyList<Boolean>(), settles)
            assertFalse(state.isShown)
        }
    }

    @Test
    fun closingAfterAFastFlingThatEndedAtTheTop_hidesTheSheet() {
        setContent(enabled = true)
        composeRule.runOnIdle { state.drag(-HEIGHT) }
        composeRule.runOnIdle { state.release(velocity = -FAST_FLING_VELOCITY) }

        composeRule.runOnIdle { state.show(false) }

        composeRule.runOnIdle { assertTrue(state.isHidden) }
    }

    private fun setContent(enabled: Boolean) {
        composeRule.setContent {
            LaunchedEffect(state) { state.animate() }
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .testTag(TAG)
                    .quickSettingsSheetDrag(
                        state = state,
                        onSettle = { isShown -> settles += isShown },
                        enabled = enabled,
                    ),
            )
        }
    }

    private companion object {
        private const val TAG = "dragArea"
        private const val HEIGHT = 400f
        private const val SETTLE_VELOCITY = 125f
        private const val FAST_FLING_VELOCITY = 4000f
        private const val MIN_FLING_DISTANCE = 25f
    }
}
