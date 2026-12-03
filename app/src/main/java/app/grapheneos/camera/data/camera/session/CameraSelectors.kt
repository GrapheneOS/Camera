package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import app.grapheneos.camera.data.core.model.LensFacing

private val FRONT_CAMERA_SELECTOR: CameraSelector = CameraSelector.Builder()
    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
    .build()

private val REAR_CAMERA_SELECTOR: CameraSelector = CameraSelector.Builder()
    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
    .build()

internal fun cameraSelectorFor(lensFacing: LensFacing): CameraSelector {
    return when (lensFacing) {
        LensFacing.FRONT -> FRONT_CAMERA_SELECTOR
        LensFacing.BACK -> REAR_CAMERA_SELECTOR
    }
}

internal fun <T> camerasByLens(
    provider: ProcessCameraProvider,
    read: (CameraInfo) -> T,
): Map<LensFacing, T> {
    return LensFacing.entries
        .filter { lensFacing ->
            provider.hasCamera(cameraSelectorFor(lensFacing))
        }
        .associateWith { lensFacing ->
            read(provider.getCameraInfo(cameraSelectorFor(lensFacing)))
        }
}
