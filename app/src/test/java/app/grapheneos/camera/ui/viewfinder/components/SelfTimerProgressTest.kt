package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SelfTimerProgressTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val timer: MutableState<CaptureButtonKind.SelfTimer?> = mutableStateOf(null)
    private var shown: RingProgress = RingProgress.None
    private var ring: RingProgress.Determinate? = null

    private val fraction: Float
        get() {
            return requireNotNull(ring).fraction()
        }

    @Test
    fun aTick_doesNotRestartTheDrain() {
        start(seconds = 2)

        composeRule.mainClock.advanceTimeBy(1_500)
        composeRule.runOnIdle {
            assertEquals(0.25f, fraction, 0.03f)
            timer.value = timer.value?.copy(remaining = 1.seconds)
        }
        composeRule.mainClock.advanceTimeBy(600)

        composeRule.runOnIdle {
            assertEquals(0f, fraction, 0f)
        }
    }

    @Test
    fun aFinishedCountdown_drainsItsRemainderAtTheSameSpeed() {
        start(seconds = 1)

        composeRule.mainClock.advanceTimeBy(980)
        composeRule.runOnIdle {
            assertTrue(fraction > 0f && fraction < 0.05f)
            timer.value = null
        }
        composeRule.mainClock.advanceTimeBy(80)

        composeRule.runOnIdle {
            assertEquals(0f, fraction, 0f)
            assertEquals(RingProgress.None, shown)
        }
    }

    @Test
    fun aCancelledCountdown_drainsQuicklyInsteadOfVanishing() {
        start(seconds = 1)
        var atCancel = 0f

        composeRule.mainClock.advanceTimeBy(500)
        composeRule.runOnIdle {
            atCancel = fraction
            timer.value = null
        }
        composeRule.mainClock.advanceTimeBy(50)

        composeRule.runOnIdle {
            assertTrue(fraction > 0f && fraction < atCancel)
            assertTrue(shown is RingProgress.Determinate)
        }

        composeRule.mainClock.advanceTimeBy(100)

        composeRule.runOnIdle {
            assertEquals(0f, fraction, 0f)
            assertEquals(RingProgress.None, shown)
        }
    }

    private fun start(seconds: Int) {
        timer.value = CaptureButtonKind.SelfTimer(
            remaining = seconds.seconds,
            total = seconds.seconds,
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val progress = rememberSelfTimerProgress(timer.value)

            SideEffect {
                shown = progress
                if (progress is RingProgress.Determinate) {
                    ring = progress
                }
            }
        }
    }
}
