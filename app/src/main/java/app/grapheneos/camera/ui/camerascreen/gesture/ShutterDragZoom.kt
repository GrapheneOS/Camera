package app.grapheneos.camera.ui.camerascreen.gesture

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.grapheneos.camera.ui.camerascreen.CameraOverlayInsets
import app.grapheneos.camera.ui.common.components.bottomBar
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag

@Composable
internal fun rememberShutterDragZoom(
    previewOverlays: PreviewOverlaysScreenModel,
    insets: CameraOverlayInsets,
): (ShutterDrag) -> Unit {
    val bottomY = insets.height - WindowInsets.bottomBar.asPaddingValues().calculateBottomPadding()

    return remember(previewOverlays, insets, bottomY) {
        { drag: ShutterDrag ->
            previewOverlays.onAction(
                ZoomAction.ShutterDragged(
                    offset = drag.offsetY,
                    upwardTravel = drag.pressY - insets.previewCenterY,
                    downwardTravel = bottomY - drag.pressY,
                ),
            )
        }
    }
}
