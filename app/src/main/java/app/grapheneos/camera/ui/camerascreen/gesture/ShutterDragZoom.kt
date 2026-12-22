package app.grapheneos.camera.ui.camerascreen.gesture

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import app.grapheneos.camera.ui.camerascreen.CameraOverlayInsets
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag

@Composable
internal fun rememberShutterDragZoom(
    insets: CameraOverlayInsets,
    onPreviewOverlaysAction: (PreviewOverlaysAction) -> Unit,
): (ShutterDrag) -> Unit {
    val currentOnPreviewOverlaysAction by rememberUpdatedState(onPreviewOverlaysAction)
    val bottomY = insets.windowSize.height - insets.bottomWindowInset

    return remember(insets, bottomY) {
        { drag: ShutterDrag ->
            currentOnPreviewOverlaysAction(
                ZoomAction.ShutterDragged(
                    offset = drag.offsetY,
                    upwardTravel = drag.pressY - insets.previewCenterY,
                    downwardTravel = bottomY - drag.pressY,
                ),
            )
        }
    }
}
