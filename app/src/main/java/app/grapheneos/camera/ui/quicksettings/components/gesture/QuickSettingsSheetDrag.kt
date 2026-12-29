package app.grapheneos.camera.ui.quicksettings.components.gesture

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.ui.Modifier
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState

internal fun Modifier.quickSettingsSheetDrag(
    state: QuickSettingsSheetState,
    onSettle: (isShown: Boolean) -> Unit,
    enabled: Boolean = true,
): Modifier {
    return draggable(
        state = state.dragState,
        orientation = Orientation.Vertical,
        enabled = enabled,
        onDragStopped = { velocity ->
            if (state.sheet.isDragging) {
                onSettle(state.release(velocity))
            }
        },
    )
}
