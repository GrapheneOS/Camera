package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.squarebutton.SQUARE_BUTTON_SIZE

private val MAX_ROW_WIDTH = 384.dp

// Distances are from the edge of the available width: the row keeps to its maximum width in the
// middle, and SpaceEvenly leaves four equal gaps around its three slots.
@Immutable
internal data class ShutterRowGeometry(
    val availableWidth: Dp,
    val shutterDiameter: Dp,
) {
    val rowWidth = minOf(availableWidth, MAX_ROW_WIDTH)
    val centerSize = minOf(shutterDiameter, rowWidth / 2)
    val sideSize = minOf(SQUARE_BUTTON_SIZE, (rowWidth - centerSize) / 2)
    private val gap = (rowWidth - sideSize * 2 - centerSize) / 4
    private val sideButtonOuterEdge = (availableWidth - rowWidth) / 2 + gap
    val sideButtonSpan = sideButtonOuterEdge..sideButtonOuterEdge + sideSize
    val lockDistance = centerSize / 2 + gap + sideSize / 2
}
