package app.grapheneos.camera.domain.capture.coordinator

import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.domain.camera.usecase.BlinkTimerLight
import app.grapheneos.camera.domain.capture.model.SelfTimerState
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface SelfTimer {

    val state: StateFlow<SelfTimerState>

    /**
     * Counts [duration] down in [scope], which the countdown never outlives, replacing any countdown
     * already running, and calls [onFinished] once it reaches zero.
     */
    fun start(
        scope: CoroutineScope,
        duration: Duration,
        blinksLight: Boolean,
        onFinished: () -> Unit,
    )

    fun cancel()
}

internal class SelfTimerImpl @Inject constructor(
    private val playCameraSound: PlayCameraSound,
    private val blinkTimerLight: BlinkTimerLight,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
) : SelfTimer {

    private val _state = MutableStateFlow<SelfTimerState>(SelfTimerState.Inactive)
    override val state: StateFlow<SelfTimerState> = _state.asStateFlow()

    private var countdown: Job? = null

    override fun start(
        scope: CoroutineScope,
        duration: Duration,
        blinksLight: Boolean,
        onFinished: () -> Unit,
    ) {
        cancel()
        _state.value = SelfTimerState.Running(
            remaining = duration,
            total = duration,
        )

        countdown = scope.launch(mainDispatcher) {
            for (secondsLeft in duration.inWholeSeconds.toInt() downTo 1) {
                _state.value = SelfTimerState.Running(
                    remaining = secondsLeft.seconds,
                    total = duration,
                )
                playCameraSound(tickSound(secondsLeft))

                val flashes = timerLightFlashes(secondsLeft)
                if (blinksLight && flashes > 0) {
                    this@launch.launch(mainDispatcher) { blinkTimerLight(flashes) }
                }

                delay(TICK)
            }

            countdown = null
            _state.value = SelfTimerState.Inactive
            onFinished()
        }
    }

    override fun cancel() {
        countdown?.cancel()
        countdown = null
        _state.value = SelfTimerState.Inactive
    }

    private fun tickSound(secondsLeft: Int): CameraSound {
        return when (secondsLeft) {
            1 -> CameraSound.TIMER_FINAL_SECOND
            else -> CameraSound.TIMER_TICK
        }
    }

    // The last second stays dark.
    private fun timerLightFlashes(secondsLeft: Int): Int {
        return when {
            secondsLeft == 1 -> 0
            secondsLeft <= TIMER_LIGHT_FINAL_SECONDS -> 2
            else -> 1
        }
    }

    private companion object {
        private const val TIMER_LIGHT_FINAL_SECONDS = 3

        private val TICK = 1.seconds
    }
}
