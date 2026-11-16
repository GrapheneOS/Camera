package app.grapheneos.camera.ui.components.capturebutton

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import app.grapheneos.camera.ui.components.motion.SETTLE_SPEC
import app.grapheneos.camera.ui.components.shuttercore.drawShutterCore

private const val SETTLED = 1f

// Morphing the held core into a resting one of another tone runs the lift settling into the
// resting core's growth, and the held tone spills past the button for a moment.
@Stable
internal class CaptureButtonRelease {

    private val progress = Animatable(SETTLED)

    private var heldCore: CoreSnapshot? = null
    private var letGoCore: CoreSnapshot? = null

    suspend fun onHoldChanged(isHeld: Boolean) {
        if (isHeld) return

        letGoCore = heldCore?.takeUnless { core -> core.isArmed }
        heldCore = null

        if (letGoCore != null) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = SETTLED,
                animationSpec = SETTLE_SPEC,
            )
        }
    }

    fun DrawScope.drawCore(
        isHeld: Boolean,
        isArmed: Boolean,
        color: Color,
        coreSize: Float,
        cornerFraction: Float,
    ) {
        if (isHeld) {
            heldCore = CoreSnapshot(
                color = color,
                size = coreSize,
                cornerFraction = cornerFraction,
                isArmed = isArmed,
            )
        }

        val letGo = letGoCore
        val fraction = progress.value

        when {
            letGo == null || fraction >= SETTLED -> drawShutterCore(
                color = color,
                coreSize = coreSize,
                cornerFraction = cornerFraction,
            )

            else -> {
                drawShutterCore(
                    color = letGo.color.copy(alpha = letGo.color.alpha * (SETTLED - fraction)),
                    coreSize = letGo.size * (SETTLED - fraction),
                    cornerFraction = letGo.cornerFraction,
                )
                drawShutterCore(
                    color = color.copy(alpha = color.alpha * fraction),
                    coreSize = coreSize * fraction,
                    cornerFraction = cornerFraction,
                )
            }
        }
    }

    private class CoreSnapshot(
        val color: Color,
        val size: Float,
        val cornerFraction: Float,
        val isArmed: Boolean,
    )
}

@Composable
internal fun rememberCaptureButtonRelease(isHeld: Boolean): CaptureButtonRelease {
    val release = remember { CaptureButtonRelease() }

    LaunchedEffect(release, isHeld) {
        release.onHoldChanged(isHeld)
    }

    return release
}
