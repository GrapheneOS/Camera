package app.grapheneos.camera.data.core.store

import app.grapheneos.camera.data.core.model.CameraMode

internal fun storedModeName(mode: CameraMode): String {
    return when (mode) {
        CameraMode.QR_SCAN -> "QR_SCAN"
        CameraMode.AUTO -> "AUTO"
        CameraMode.FACE_RETOUCH -> "FACE_RETOUCH"
        CameraMode.PORTRAIT -> "PORTRAIT"
        CameraMode.NIGHT -> "NIGHT"
        CameraMode.HDR -> "HDR"
        CameraMode.PHOTO -> "PHOTO"
        CameraMode.VIDEO -> "VIDEO"
        CameraMode.MANUAL -> "MANUAL"
    }
}
