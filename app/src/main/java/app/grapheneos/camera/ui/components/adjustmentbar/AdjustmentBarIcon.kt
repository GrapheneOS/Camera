package app.grapheneos.camera.ui.components.adjustmentbar

import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import app.grapheneos.camera.ui.components.motion.LocalContentRotation
import app.grapheneos.camera.ui.components.motion.animatePressScale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

private const val PRESSED_SCALE = 1.1f

private val REPEAT_INTERVAL = 100.milliseconds

@Composable
internal fun AdjustmentBarIcon(
    icon: ImageVector,
    label: String?,
    valueDescription: String,
    tint: Color,
    enabled: Boolean,
    tryStep: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val rotation = LocalContentRotation.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentTryStep by rememberUpdatedState(tryStep)
    var isPressed by remember { mutableStateOf(false) }
    val scale by animatePressScale(
        isPressed = isPressed,
        pressedScale = PRESSED_SCALE,
    )

    Box(
        // Semantics instead of clickable: arrow keys already step the bar, so the icons take no
        // key focus.
        modifier = modifier
            .stepButtonSemantics(
                label = label,
                valueDescription = valueDescription,
                enabled = enabled,
                tryStep = { currentTryStep() },
            )
            .stepWhilePressed(
                isEnabled = { currentEnabled },
                tryStep = { currentTryStep() },
                onPressChanged = { pressed -> isPressed = pressed },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation()
            },
            tint = tint,
        )
    }
}

private fun Modifier.stepButtonSemantics(
    label: String?,
    valueDescription: String,
    enabled: Boolean,
    tryStep: () -> Boolean,
): Modifier {
    return when (label) {
        null -> this
        else -> semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = label
            stateDescription = valueDescription
            if (!enabled) {
                disabled()
            }
            onClick { tryStep() }
        }
    }
}

private fun Modifier.stepWhilePressed(
    isEnabled: () -> Boolean,
    tryStep: () -> Boolean,
    onPressChanged: (Boolean) -> Unit,
): Modifier {
    return pointerInput(Unit) {
        val longPressTimeout = viewConfiguration.longPressTimeoutMillis.milliseconds

        detectTapGestures(
            onPress = {
                if (isEnabled()) {
                    onPressChanged(true)
                    repeatWhileHeld(
                        delay = longPressTimeout,
                        tryStep = { isEnabled() && tryStep() },
                    )
                    onPressChanged(false)
                }
            },
            onLongPress = {},
            onTap = {
                if (isEnabled()) {
                    tryStep()
                }
            },
        )
    }
}

private suspend fun PressGestureScope.repeatWhileHeld(
    delay: Duration,
    tryStep: () -> Boolean,
) {
    var isHeld = withTimeoutOrNull(delay) { tryAwaitRelease() } == null

    while (isHeld && tryStep()) {
        isHeld = withTimeoutOrNull(REPEAT_INTERVAL) { tryAwaitRelease() } == null
    }

    if (isHeld) {
        tryAwaitRelease()
    }
}
