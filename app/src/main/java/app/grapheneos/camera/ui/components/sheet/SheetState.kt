package app.grapheneos.camera.ui.components.sheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.util.lerp
import app.grapheneos.camera.ui.components.motion.follow
import app.grapheneos.camera.ui.components.sheet.model.SheetAnchor
import app.grapheneos.camera.ui.components.sheet.model.SheetLayout
import kotlin.math.abs

private const val CLOSED_POSITION = 0f
private const val OPEN_POSITION = 1f
private const val EXPANDED_POSITION = 2f

@Composable
internal fun animateSheetPositionAsState(
    sheetState: SheetState,
    animationSpec: AnimationSpec<Float>,
): State<Float> {
    val position = remember(sheetState) { Animatable(sheetState.targetPosition()) }

    LaunchedEffect(position) {
        position.follow(
            target = sheetState::targetPosition,
            isAnimated = { !sheetState.isDragging },
            animationSpec = animationSpec,
        )
    }

    return position.asState()
}

@Stable
internal class SheetState(
    private val settleVelocity: Float,
    private val minFlingDistance: Float = 0f,
    initialAnchor: SheetAnchor = SheetAnchor.Closed,
) {

    var anchor by mutableStateOf(initialAnchor)
        private set

    var isDragging by mutableStateOf(false)
        private set

    var layout by mutableStateOf(SheetLayout())
        private set

    val dragState = DraggableState { delta -> drag(delta) }

    private var dragStartTop = 0f
    private var dragTop by mutableFloatStateOf(0f)

    fun isShown(): Boolean {
        return targetPosition() > CLOSED_POSITION
    }

    fun updateLayout(layout: SheetLayout) {
        this.layout = layout
    }

    fun moveTo(anchor: SheetAnchor) {
        if (isDragging) return

        this.anchor = anchor
    }

    fun collapse() {
        if (anchor == SheetAnchor.Expanded) {
            anchor = SheetAnchor.Open
        }
    }

    fun targetPosition(): Float {
        return when {
            isDragging -> positionOf(dragTop)
            else -> positionOf(anchor)
        }
    }

    fun startDrag(position: Float) {
        dragStartTop = topAt(position)
        dragTop = dragStartTop
        isDragging = true
    }

    fun drag(panChange: Float): Float {
        val previousTop = dragTop
        val highestTop = when {
            canExpand() -> layout.expandedTop
            else -> layout.openTop
        }

        dragTop = (dragTop + panChange).coerceIn(
            minimumValue = highestTop,
            maximumValue = layout.closedTop,
        )

        return dragTop - previousTop
    }

    fun cancelDrag() {
        isDragging = false
    }

    fun release(velocity: Float): SheetAnchor {
        val canFling = abs(dragTop - dragStartTop) >= minFlingDistance

        anchor = when {
            canFling && velocity <= -settleVelocity -> nextAnchorUp()
            canFling && velocity >= settleVelocity -> nextAnchorDown()
            else -> nearestAnchor()
        }
        isDragging = false

        return anchor
    }

    fun topAt(position: Float): Float {
        return when {
            position <= OPEN_POSITION -> lerp(
                start = layout.closedTop,
                stop = layout.openTop,
                fraction = position,
            )
            else -> lerp(
                start = layout.openTop,
                stop = layout.expandedTop,
                fraction = position - OPEN_POSITION,
            )
        }
    }

    fun heightAt(position: Float): Float {
        return layout.closedTop - topAt(position)
    }

    fun openingAt(position: Float): Float {
        return position.coerceIn(
            minimumValue = CLOSED_POSITION,
            maximumValue = OPEN_POSITION,
        )
    }

    fun expansionAt(position: Float): Float {
        return (position - OPEN_POSITION).coerceIn(
            minimumValue = CLOSED_POSITION,
            maximumValue = OPEN_POSITION,
        )
    }

    private fun canExpand(): Boolean {
        return layout.canExpand || anchor == SheetAnchor.Expanded
    }

    private fun anchors(): List<SheetAnchor> {
        return SheetAnchor.entries.filter { it != SheetAnchor.Expanded || canExpand() }
    }

    private fun nextAnchorUp(): SheetAnchor {
        return anchors()
            .filter { topOf(it) < dragTop }
            .maxByOrNull(::topOf)
            ?: anchors().minBy(::topOf)
    }

    private fun nextAnchorDown(): SheetAnchor {
        return anchors()
            .filter { topOf(it) > dragTop }
            .minByOrNull(::topOf)
            ?: SheetAnchor.Closed
    }

    private fun nearestAnchor(): SheetAnchor {
        return anchors().minBy { abs(topOf(it) - dragTop) }
    }

    private fun positionOf(anchor: SheetAnchor): Float {
        return when (anchor) {
            SheetAnchor.Closed -> CLOSED_POSITION
            SheetAnchor.Open -> OPEN_POSITION
            SheetAnchor.Expanded -> EXPANDED_POSITION
        }
    }

    private fun positionOf(top: Float): Float {
        return when {
            top >= layout.openTop -> openingAtTop(top)
            else -> OPEN_POSITION + expansionAtTop(top)
        }
    }

    private fun openingAtTop(top: Float): Float {
        val travel = (layout.closedTop - layout.openTop).coerceAtLeast(1f)

        return ((layout.closedTop - top) / travel).coerceIn(
            minimumValue = CLOSED_POSITION,
            maximumValue = OPEN_POSITION,
        )
    }

    private fun expansionAtTop(top: Float): Float {
        val travel = (layout.openTop - layout.expandedTop).coerceAtLeast(1f)

        return (layout.openTop - top) / travel
    }

    private fun topOf(anchor: SheetAnchor): Float {
        return when (anchor) {
            SheetAnchor.Closed -> layout.closedTop
            SheetAnchor.Open -> layout.openTop
            SheetAnchor.Expanded -> layout.expandedTop
        }
    }
}
