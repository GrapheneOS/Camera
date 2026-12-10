package app.grapheneos.camera.ui.core.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun SelfIlluminationTheme(
    selfIlluminating: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseColorScheme = MaterialTheme.colorScheme
    val baseColors = MaterialTheme.cameraColors
    val litColorScheme = remember(context, baseColors.selfIllumination) {
        cameraColorScheme(
            context = context,
            darkTheme = false,
        ).copy(surfaceContainer = baseColors.selfIllumination)
    }
    val litFraction by animateFloatAsState(
        targetValue = when {
            selfIlluminating -> 1f
            else -> 0f
        },
        animationSpec = tween(),
    )

    val colorScheme = when (litFraction) {
        0f -> baseColorScheme
        1f -> litColorScheme
        else -> lerp(
            start = baseColorScheme,
            stop = litColorScheme,
            fraction = litFraction,
        )
    }

    val controlColors = baseColors.copy(
        background = lerp(
            start = baseColors.background,
            stop = baseColors.selfIllumination,
            fraction = litFraction,
        ),
        onBackground = lerp(
            start = baseColors.onBackground,
            stop = litColorScheme.onBackground,
            fraction = litFraction,
        ),
        controlContainer = lerp(
            start = baseColors.controlContainer,
            stop = baseColors.overlayScrim,
            fraction = litFraction,
        ),
        onControlContainer = lerp(
            start = baseColors.onControlContainer,
            stop = baseColors.overlay,
            fraction = litFraction,
        ),
        controlAccent = lerp(
            start = baseColors.controlAccent,
            stop = baseColors.overlayAccent,
            fraction = litFraction,
        ),
    )

    CompositionLocalProvider(LocalCameraColors provides controlColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
