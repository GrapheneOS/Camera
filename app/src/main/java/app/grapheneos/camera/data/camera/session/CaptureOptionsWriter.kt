package app.grapheneos.camera.data.camera.session

import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraControl
import javax.inject.Inject

interface CaptureOptionsWriter {
    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    fun write(control: CameraControl, options: CaptureRequestOptions)
}

internal class CaptureOptionsWriterImpl @Inject constructor() : CaptureOptionsWriter {
    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    override fun write(control: CameraControl, options: CaptureRequestOptions) {
        Camera2CameraControl.from(control).setCaptureRequestOptions(options)
    }
}
