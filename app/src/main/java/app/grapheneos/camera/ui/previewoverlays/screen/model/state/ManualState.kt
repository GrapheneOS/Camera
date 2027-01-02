package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import app.grapheneos.camera.data.camera.model.CameraExposure
import app.grapheneos.camera.data.camera.model.ManualCamera
import app.grapheneos.camera.data.camera.model.ManualSettings

internal data class ManualState(
    val camera: ManualCamera? = null,
    val isCollapsed: Boolean = false,
    val exposure: CameraExposure? = null,
    val selected: ManualParameter? = null,
    /** What the camera was doing when a control was last picked up: where its slider starts. */
    val metered: ManualSettings = ManualSettings(),
)
