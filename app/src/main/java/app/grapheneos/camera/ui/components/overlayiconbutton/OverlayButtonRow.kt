package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import app.grapheneos.camera.ui.components.motion.SETTLE_SPEC
import app.grapheneos.camera.ui.components.motion.crossfade

private val BUTTON_GAP = 3.dp
private val OUTER_CORNER_RADIUS = OVERLAY_ICON_BUTTON_SIZE / 2
private val INNER_CORNER_RADIUS = 8.dp
private val MIDDLE_BUTTON_SHAPE = RoundedCornerShape(size = INNER_CORNER_RADIUS)
private val LAST_BUTTON_SHAPE = RoundedCornerShape(
    topStart = INNER_CORNER_RADIUS,
    topEnd = OUTER_CORNER_RADIUS,
    bottomEnd = OUTER_CORNER_RADIUS,
    bottomStart = INNER_CORNER_RADIUS,
)

/**
 * The row supplies each button's shape. Pass an empty [trailingItems] list to hide the extra
 * buttons together. Outgoing items keep their positions and receive `isExiting = true` so
 * they can disable input while `revealProgress` animates back to zero.
 */
@Composable
internal fun <TrailingItem> OverlayButtonRow(
    trailingItems: List<TrailingItem>,
    modifier: Modifier = Modifier,
    leadingButton: @Composable (shape: Shape) -> Unit,
    trailingButton: @Composable (
        item: TrailingItem,
        shape: Shape,
        revealProgress: Float,
        isExiting: Boolean,
    ) -> Unit,
) {
    val transition = updateTransition(
        targetState = trailingItems,
        label = "Trailing buttons",
    )
    val joinedFraction by transition.animateFloat(transitionSpec = { SETTLE_SPEC }) { items ->
        when {
            items.isEmpty() -> 0f
            else -> 1f
        }
    }
    val revealProgress = joinedFraction.coerceIn(0f, 1f)
    val endRadius = lerp(
        start = OUTER_CORNER_RADIUS,
        stop = INNER_CORNER_RADIUS,
        fraction = revealProgress,
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingButton(
            RoundedCornerShape(
                topStart = OUTER_CORNER_RADIUS,
                topEnd = endRadius,
                bottomEnd = endRadius,
                bottomStart = OUTER_CORNER_RADIUS,
            ),
        )
        transition.AnimatedContent(
            transitionSpec = { crossfade() },
            contentKey = { it.isNotEmpty() },
        ) { shownItems ->
            if (shownItems.isNotEmpty()) {
                val isExiting = transition.targetState.isEmpty()
                Row(
                    modifier = Modifier.padding(start = BUTTON_GAP),
                    horizontalArrangement = Arrangement.spacedBy(space = BUTTON_GAP),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    shownItems.forEachIndexed { index, item ->
                        val shape = when (index) {
                            shownItems.lastIndex -> LAST_BUTTON_SHAPE
                            else -> MIDDLE_BUTTON_SHAPE
                        }
                        trailingButton(item, shape, revealProgress, isExiting)
                    }
                }
            }
        }
    }
}
