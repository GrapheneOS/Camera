package app.grapheneos.camera.data.camera.session

import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import javax.inject.Inject

interface MeteringTracker {

    val callback: CameraCaptureSession.CaptureCallback

    val iso: Int?
    val exposureTimeNanos: Long?
    val focusDistance: Float?

    fun clear()
}

internal class MeteringTrackerImpl @Inject constructor() : MeteringTracker {

    @Volatile
    override var iso: Int? = null
        private set

    @Volatile
    override var exposureTimeNanos: Long? = null
        private set

    @Volatile
    override var focusDistance: Float? = null
        private set

    override val callback = object : CameraCaptureSession.CaptureCallback() {
        override fun onCaptureCompleted(
            session: CameraCaptureSession,
            request: CaptureRequest,
            result: TotalCaptureResult,
        ) {
            iso = result.get(CaptureResult.SENSOR_SENSITIVITY)
            exposureTimeNanos = result.get(CaptureResult.SENSOR_EXPOSURE_TIME)
            focusDistance = result.get(CaptureResult.LENS_FOCUS_DISTANCE)
        }
    }

    override fun clear() {
        iso = null
        exposureTimeNanos = null
        focusDistance = null
    }
}
