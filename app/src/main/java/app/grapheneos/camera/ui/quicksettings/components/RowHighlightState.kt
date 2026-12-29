package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.grapheneos.camera.ui.core.model.QuickSetting

@Stable
internal class RowHighlightState {

    private val alpha = Animatable(initialValue = 0f)

    private var setting by mutableStateOf<QuickSetting?>(null)

    suspend fun blink(setting: QuickSetting) {
        this.setting = setting
        try {
            repeat(BLINK_COUNT) {
                animateAlpha(target = 1f)
                animateAlpha(target = 0f)
            }
        } finally {
            this.setting = null
        }
    }

    fun alphaOf(row: QuickSetting): Float {
        return when (row) {
            setting -> alpha.value
            else -> 0f
        }
    }

    private suspend fun animateAlpha(target: Float) {
        alpha.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = BLINK_PHASE_MILLIS,
                easing = LinearEasing,
            ),
        )
    }

    private companion object {
        const val BLINK_COUNT = 2
        const val BLINK_PHASE_MILLIS = 250
    }
}
