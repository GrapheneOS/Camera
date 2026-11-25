package app.grapheneos.camera.ui.components.capturebutton.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs

/** A place to release a hold on to commit it, [distance] away from the button's center. */
@Immutable
internal data class CaptureButtonTarget(
    val direction: CaptureButtonDirection,
    val distance: Dp,
    val icon: ImageVector,
    val accessibilityLabel: String,
) {

    internal fun progress(
        offset: Offset,
        density: Density,
        layoutDirection: LayoutDirection,
    ): Float {
        val travelled = travelled(
            offset = offset,
            layoutDirection = layoutDirection,
        )
        val distancePx = with(density) { distance.toPx() }

        return (travelled / distancePx).coerceIn(0f, 1f)
    }

    internal fun travelled(
        offset: Offset,
        layoutDirection: LayoutDirection,
    ): Float {
        val unitVector = direction.unitVector(layoutDirection = layoutDirection)

        return offset.x * unitVector.x + offset.y * unitVector.y
    }

    internal fun isHeadedFor(
        offset: Offset,
        touchSlop: Float,
        layoutDirection: LayoutDirection,
    ): Boolean {
        val unitVector = direction.unitVector(layoutDirection = layoutDirection)
        val travelled = travelled(
            offset = offset,
            layoutDirection = layoutDirection,
        )
        val across = abs(offset.x * unitVector.y - offset.y * unitVector.x)

        return travelled > touchSlop && travelled > across
    }

    internal fun position(
        density: Density,
        layoutDirection: LayoutDirection,
    ): Offset {
        val distancePx = with(density) { distance.toPx() }

        return direction.unitVector(layoutDirection = layoutDirection) * distancePx
    }

    internal fun pull(
        offset: Offset,
        density: Density,
        layoutDirection: LayoutDirection,
    ): Offset {
        val progress = progress(
            offset = offset,
            density = density,
            layoutDirection = layoutDirection,
        )

        return position(
            density = density,
            layoutDirection = layoutDirection,
        ) * progress
    }
}
