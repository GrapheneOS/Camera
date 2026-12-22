package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey

internal data class ZoomKeyPress(
    val key: ZoomKey,
    val isHeld: Boolean = false,
)
