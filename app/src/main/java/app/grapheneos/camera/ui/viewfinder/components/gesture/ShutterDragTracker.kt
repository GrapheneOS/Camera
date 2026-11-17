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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import app.grapheneos.camera.ui.components.capturebutton.gesture.CaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTarget
import kotlin.math.abs

internal class ShutterDragTracker(
    private val holdState: CaptureButtonHoldState,
    private val lockDirection: State<Offset>,
    private val density: State<Density>,
    private val viewConfiguration: State<ViewConfiguration>,
) {

    private var coordinates: LayoutCoordinates? = null
    private var pressPosition: Offset? = null
    private var gesture = Gesture.Undecided

    fun onPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }

    fun onInteraction(interaction: Interaction) {
        when (interaction) {
            is PressInteraction.Press -> {
                pressPosition = interaction.pressPosition
                gesture = Gesture.Undecided
            }

            is PressInteraction.Release -> pressPosition = null
            is PressInteraction.Cancel -> pressPosition = null
        }
    }

    fun drag(delta: Offset): ShutterDrag? {
        val offset = holdState.offset
        val pressY = pressYInRoot()
        gesture = gestureAfter(offset)

        return when {
            gesture != Gesture.Zoom || delta.y == 0f || pressY == null -> null
            else -> with(density.value) {
                ShutterDrag(
                    offsetY = offset.y.toDp(),
                    pressY = pressY.toDp(),
                )
            }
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

    private fun gestureAfter(offset: Offset): Gesture {
        val isPastSlop = offset.getDistance() > viewConfiguration.value.touchSlop

        return when {
            gesture == Gesture.Lock && !isPastSlop -> Gesture.Undecided
            gesture != Gesture.Undecided || !isPastSlop -> gesture
            leadsToLock(offset) -> Gesture.Lock
            else -> Gesture.Zoom
        }
    }

    private fun leadsToLock(offset: Offset): Boolean {
        val direction = lockDirection.value
        val travelled = offset.x * direction.x + offset.y * direction.y
        val across = abs(offset.x * direction.y - offset.y * direction.x)

        return travelled > across
    }

    private enum class Gesture {
        Undecided,
        Zoom,
        Lock,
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
    val lockDirection = rememberUpdatedState(
        lockTarget.direction.unitVector(layoutDirection = LocalLayoutDirection.current),
    )
    val tracker = remember(holdState) {
        ShutterDragTracker(
            holdState = holdState,
            lockDirection = lockDirection,
            density = density,
            viewConfiguration = viewConfiguration,
        )
    }

    LaunchedEffect(tracker, interactionSource) {
        interactionSource.interactions.collect(tracker::onInteraction)
    }

    return tracker
}
