package app.grapheneos.camera.ui.viewfinder.components.gesture

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import app.grapheneos.camera.ui.components.capturebutton.gesture.CaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTarget

internal class ShutterDragTracker(
    private val holdState: CaptureButtonHoldState,
    private val lockTarget: State<CaptureButtonTarget>,
    private val layoutDirection: State<LayoutDirection>,
    private val density: State<Density>,
    private val viewConfiguration: State<ViewConfiguration>,
) {

    private var coordinates: LayoutCoordinates? = null
    private var pressPosition: Offset? = null
    private var gesture = Gesture.Undecided
    private var zoomOffsetY = 0f

    private val touchSlop: Float
        get() = viewConfiguration.value.touchSlop

    fun onPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }

    fun onInteraction(interaction: Interaction) {
        when (interaction) {
            is PressInteraction.Press -> {
                pressPosition = interaction.pressPosition
                gesture = Gesture.Undecided
                zoomOffsetY = 0f
            }

            is PressInteraction.Release -> pressPosition = null
            is PressInteraction.Cancel -> pressPosition = null
        }
    }

    // A hold that set off toward the lock only zooms once the finger is back on the button, and the
    // way back is not counted.
    fun drag(delta: Offset): ShutterDrag? {
        val offset = holdState.offset
        val wasLocking = gesture == Gesture.Lock
        gesture = gestureAfter(offset)
        val zooms = gesture == Gesture.Zoom && !wasLocking

        if (zooms) {
            zoomOffsetY += delta.y
        }

        return when {
            !zooms || delta.y == 0f -> null
            else -> pressYInRoot()?.let { pressY ->
                with(density.value) {
                    ShutterDrag(
                        offsetY = zoomOffsetY.toDp(),
                        pressY = pressY.toDp(),
                    )
                }
            }
        }
    }

    private fun gestureAfter(offset: Offset): Gesture {
        return when (gesture) {
            Gesture.Undecided -> when {
                offset.getDistance() <= touchSlop -> Gesture.Undecided
                isHeadedForTheLock(offset) -> Gesture.Lock
                else -> Gesture.Zoom
            }

            Gesture.Lock -> when {
                isBackOnTheButton(offset) -> Gesture.Zoom
                else -> Gesture.Lock
            }

            Gesture.Zoom -> Gesture.Zoom
        }
    }

    private fun isHeadedForTheLock(offset: Offset): Boolean {
        return lockTarget.value.isHeadedFor(
            offset = offset,
            touchSlop = touchSlop,
            layoutDirection = layoutDirection.value,
        )
    }

    private fun isBackOnTheButton(offset: Offset): Boolean {
        val position = pressPosition?.plus(offset)
        val size = coordinates?.size?.toSize()
        val isBackFromTheLock = lockTarget.value.travelled(
            offset = offset,
            layoutDirection = layoutDirection.value,
        ) <= touchSlop

        return when {
            position == null || size == null -> false
            else -> isBackFromTheLock && size.toRect().contains(position)
        }
    }

    private fun pressYInRoot(): Float? {
        val coordinates = coordinates
        val position = pressPosition

        return when {
            coordinates == null || !coordinates.isAttached || position == null -> null
            else -> coordinates.localToRoot(position).y
        }
    }

    private enum class Gesture {
        Undecided,
        Lock,
        Zoom,
    }
}

@Composable
internal fun rememberShutterDragTracker(
    holdState: CaptureButtonHoldState,
    lockTarget: CaptureButtonTarget,
    interactionSource: InteractionSource,
): ShutterDragTracker {
    val density = rememberUpdatedState(LocalDensity.current)
    val viewConfiguration = rememberUpdatedState(LocalViewConfiguration.current)
    val layoutDirection = rememberUpdatedState(LocalLayoutDirection.current)
    val currentLockTarget = rememberUpdatedState(lockTarget)
    val tracker = remember(holdState) {
        ShutterDragTracker(
            holdState = holdState,
            lockTarget = currentLockTarget,
            layoutDirection = layoutDirection,
            density = density,
            viewConfiguration = viewConfiguration,
        )
    }

    LaunchedEffect(tracker, interactionSource) {
        interactionSource.interactions.collect(tracker::onInteraction)
    }

    return tracker
}
