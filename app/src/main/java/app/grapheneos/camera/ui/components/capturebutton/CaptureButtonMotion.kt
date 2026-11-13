package app.grapheneos.camera.ui.components.capturebutton

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color
import app.grapheneos.camera.ui.components.motion.LIFT_SPEC
import app.grapheneos.camera.ui.components.motion.MORPH_SPEC
import app.grapheneos.camera.ui.components.motion.QUICK_COLOR_SPEC
import app.grapheneos.camera.ui.components.motion.QUICK_SPEC
import app.grapheneos.camera.ui.components.motion.SETTLE_COLOR_SPEC
import app.grapheneos.camera.ui.components.motion.crossfade
import app.grapheneos.camera.ui.components.progress.model.RingProgress

private const val PRESSED_SCALE = 1.1f
private const val HELD_SCALE = 1.15f
private const val PRESSED_ALPHA = 0.8f
private const val PROGRESS_FADE_OUT_MILLIS = 120

private val PROGRESS_FADE_OUT = fadeOut(
    animationSpec = tween(durationMillis = PROGRESS_FADE_OUT_MILLIS),
)

@Composable
internal fun animatePressedScale(
    isPressed: Boolean,
    isHeld: Boolean,
): State<Float> {
    return animateFloatAsState(
        targetValue = when {
            isHeld -> HELD_SCALE
            isPressed -> PRESSED_SCALE
            else -> 1f
        },
        animationSpec = when {
            isHeld -> LIFT_SPEC
            else -> MORPH_SPEC
        },
    )
}

@Composable
internal fun animatePressedColor(
    color: Color,
    isPressed: Boolean,
    isHeld: Boolean,
): State<Color> {
    return animateColorAsState(
        targetValue = when {
            isPressed && !isHeld -> color.copy(alpha = color.alpha * PRESSED_ALPHA)
            else -> color
        },
        animationSpec = when {
            isHeld -> SETTLE_COLOR_SPEC
            else -> QUICK_COLOR_SPEC
        },
    )
}

@Composable
internal fun animateVisibility(visible: Boolean): State<Float> {
    return animateFloatAsState(
        targetValue = when {
            visible -> 1f
            else -> 0f
        },
        animationSpec = QUICK_SPEC,
    )
}

internal fun AnimatedContentTransitionScope<RingProgress>.progressTransition(): ContentTransform {
    val isFinishing = initialState is RingProgress.Determinate && targetState == RingProgress.None

    return when {
        isFinishing -> EnterTransition.None togetherWith PROGRESS_FADE_OUT using null
        else -> crossfade()
    }
}
