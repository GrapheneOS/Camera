package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.camera.model.CameraZoom
import kotlin.math.abs
import kotlin.math.pow

internal data class ShutterZoomState(
    val initialRatio: Float,
    val origin: Dp = 0.dp,
    val offset: Dp = 0.dp,
    val offsetFraction: Double = 0.0,
    val furthestTravelFraction: Double = 0.0,
) {

    fun move(
        offset: Dp,
        upwardTravel: Dp,
        downwardTravel: Dp,
    ): ShutterZoomState {
        val distance = offset - origin
        val travel = when {
            distance < 0.dp -> upwardTravel + origin
            else -> downwardTravel - origin
        }
        val fraction = when {
            travel > 0.dp -> (distance / travel).toDouble().coerceIn(-1.0, 1.0)
            else -> 0.0
        }

        return copy(
            offset = offset,
            offsetFraction = fraction,
            furthestTravelFraction = maxOf(furthestTravelFraction, abs(fraction)),
        )
    }

    fun restartedAt(ratio: Float): ShutterZoomState {
        return ShutterZoomState(
            initialRatio = ratio,
            origin = offset,
            offset = offset,
        )
    }

    fun zoomRatio(zoom: CameraZoom): Float {
        val minRatio = zoom.minZoomRatio.toDouble()
        val maxRatio = zoom.maxZoomRatio.toDouble()
        val targetRatio = when {
            offsetFraction < 0.0 -> maxRatio
            else -> minRatio
        }
        val neutralRatio = 1.0.coerceIn(
            minimumValue = minRatio,
            maximumValue = maxRatio,
        )
        val referenceRatio = neutralRatio * (targetRatio / neutralRatio).pow(abs(offsetFraction))
        val initialOffset = (initialRatio / neutralRatio).pow(1.0 - furthestTravelFraction)

        return (referenceRatio * initialOffset)
            .coerceIn(
                minimumValue = minRatio,
                maximumValue = maxRatio,
            )
            .toFloat()
    }
}
