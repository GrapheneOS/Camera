package app.grapheneos.camera.data.camera.model

import android.hardware.camera2.CameraCaptureSession
import app.grapheneos.camera.data.core.model.AspectRatio

data class CameraBindRequest(
    val aspectRatio: AspectRatio,
    val previewTargetRotation: Int,
    val photo: PhotoBindRequest?,
    val video: VideoBindSettings?,
    val quickVideo: QuickVideoBindSettings?,
    val featureGroup: FeatureGroupRequest,
    val manualCaptureCallback: CameraCaptureSession.CaptureCallback? = null,
)
