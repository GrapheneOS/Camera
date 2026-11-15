package app.grapheneos.camera.domain.capture.coordinator

import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.domain.camera.usecase.BlinkTimerLight
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SelfTimerTest {

    private val playCameraSound = mockk<PlayCameraSound>(relaxed = true)
    private val blinkTimerLight = mockk<BlinkTimerLight>(relaxed = true)

    @Test
    fun start_countsDownOneSecondApartAndThenFinishes() {
        runTest {
            val timer = createTimer()
            val timeline = mutableListOf<Pair<SelfTimerState, Long>>()
            var finishedAt: Long? = null
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                timer.state.collect { state -> timeline += state to currentTime }
            }

            timer.start(
                scope = backgroundScope,
                duration = DURATION,
                blinksLight = false,
                onFinished = { finishedAt = currentTime },
            )
            advanceTimeBy(DURATION)
            runCurrent()

            assertEquals(
                listOf(
                    SelfTimerState.Inactive to 0L,
                    SelfTimerState.Running(remaining = 3.seconds, total = DURATION) to 0L,
                    SelfTimerState.Running(remaining = 2.seconds, total = DURATION) to 1_000L,
                    SelfTimerState.Running(remaining = 1.seconds, total = DURATION) to 2_000L,
                    SelfTimerState.Inactive to 3_000L,
                ),
                timeline,
            )
            assertEquals(3_000L, finishedAt)
            coVerifyOrder {
                playCameraSound(CameraSound.TIMER_TICK)
                playCameraSound(CameraSound.TIMER_TICK)
                playCameraSound(CameraSound.TIMER_FINAL_SECOND)
            }
        }
    }

    @Test
    fun start_withTheLight_blinksOnceThenTwiceAndLeavesTheLastSecondDark() {
        runTest {
            val timer = createTimer()

            timer.start(
                scope = backgroundScope,
                duration = 5.seconds,
                blinksLight = true,
                onFinished = {},
            )
            advanceTimeBy(5.seconds)
            runCurrent()

            coVerifyOrder {
                blinkTimerLight(1)
                blinkTimerLight(1)
                blinkTimerLight(2)
                blinkTimerLight(2)
            }
            coVerify(exactly = 4) { blinkTimerLight(any()) }
        }
    }

    @Test
    fun start_withoutTheLight_neverBlinks() {
        runTest {
            val timer = createTimer()

            timer.start(
                scope = backgroundScope,
                duration = DURATION,
                blinksLight = false,
                onFinished = {},
            )
            advanceTimeBy(DURATION)
            runCurrent()

            coVerify(exactly = 0) { blinkTimerLight(any()) }
        }
    }

    @Test
    fun cancel_stopsTheCountdownAtOnceWithoutFinishingIt() {
        runTest {
            val timer = createTimer()
            var isFinished = false
            timer.start(
                scope = backgroundScope,
                duration = DURATION,
                blinksLight = false,
                onFinished = { isFinished = true },
            )

            timer.cancel()
            assertEquals(SelfTimerState.Inactive, timer.state.value)

            advanceTimeBy(DURATION)
            runCurrent()

            assertFalse(isFinished)
        }
    }

    @Test
    fun start_whileCounting_startsOverWithoutFinishingTheFirst() {
        runTest {
            val timer = createTimer()
            val finishes = mutableListOf<Long>()
            repeat(2) {
                timer.start(
                    scope = backgroundScope,
                    duration = DURATION,
                    blinksLight = false,
                    onFinished = { finishes += currentTime },
                )
                advanceTimeBy(1.seconds)
            }

            advanceTimeBy(DURATION)
            runCurrent()

            assertEquals(listOf(4_000L), finishes)
        }
    }

    private fun TestScope.createTimer(): SelfTimer {
        return SelfTimerImpl(
            playCameraSound = playCameraSound,
            blinkTimerLight = blinkTimerLight,
            mainDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private companion object {
        val DURATION = 3.seconds
    }
}
