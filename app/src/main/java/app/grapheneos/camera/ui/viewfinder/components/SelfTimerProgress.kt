package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val SELF_TIMER_FINISH_DURATION = 100.milliseconds

@Composable
internal fun rememberSelfTimerProgress(selfTimer: CaptureButtonKind.SelfTimer?): RingProgress {
    val fraction = remember { Animatable(initialValue = 0f) }
    var total by remember { mutableStateOf(Duration.ZERO) }
    val hasRemainder by remember { derivedStateOf { fraction.value > 0f } }
    val progress = remember {
        RingProgress.Determinate(fraction = { fraction.value })
    }

    LaunchedEffect(selfTimer?.total) {
        when (selfTimer) {
            null -> {
                val remainingDuration = (total * fraction.value.toDouble())
                    .coerceAtMost(SELF_TIMER_FINISH_DURATION)
                fraction.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = remainingDuration.inWholeMilliseconds.toInt(),
                        easing = LinearEasing,
                    ),
                )
            }

            else -> {
                total = selfTimer.total
                fraction.snapTo(targetValue = (selfTimer.remaining / selfTimer.total).toFloat())
                fraction.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = selfTimer.remaining.inWholeMilliseconds.toInt(),
                        easing = LinearEasing,
                    ),
                )
            }
        }
    }

    return when {
        selfTimer != null || hasRemainder -> progress
        else -> RingProgress.None
    }
}
