package app.grapheneos.camera.ui.viewfinder.components.gesture

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

@Immutable
internal data class ShutterDrag(
    val offsetY: Dp,
    val pressY: Dp,
)
