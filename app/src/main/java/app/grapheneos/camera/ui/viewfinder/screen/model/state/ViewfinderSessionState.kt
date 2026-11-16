package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing

data class ViewfinderSessionState(
    val lensFacing: LensFacing = LensFacing.BACK,
    val canTakePicture: Boolean = false,
    val canRecord: Boolean = false,
    val isTorchEnabled: Boolean = false,
    val isQrResultShown: Boolean = false,
    val sensorOrientationDegrees: Int? = null,
    val availableModes: Set<CameraMode> = emptySet(),
)
