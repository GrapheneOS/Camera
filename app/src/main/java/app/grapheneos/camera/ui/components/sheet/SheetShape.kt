package app.grapheneos.camera.ui.components.sheet

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

internal val SHEET_CORNER_RADIUS = 28.dp

internal val SHEET_SHAPE = RoundedCornerShape(
    topStart = SHEET_CORNER_RADIUS,
    topEnd = SHEET_CORNER_RADIUS,
)

internal val SIDE_SHEET_SHAPE = RoundedCornerShape(
    topStart = SHEET_CORNER_RADIUS,
    bottomStart = SHEET_CORNER_RADIUS,
)
