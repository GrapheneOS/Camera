package app.grapheneos.camera.domain.capture.model

import kotlin.time.Duration

sealed interface SelfTimerState {

    data object Inactive : SelfTimerState

    data class Running(
        val remaining: Duration,
        val total: Duration,
    ) : SelfTimerState
}
