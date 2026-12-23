package app.grapheneos.camera.data.camera.session

import android.hardware.camera2.CameraCaptureSession
import androidx.camera.core.Camera
import app.grapheneos.camera.data.camera.mapper.ManualRequestMapper
import app.grapheneos.camera.data.camera.model.ManualCamera
import app.grapheneos.camera.data.camera.model.ManualSettings
import app.grapheneos.camera.data.camera.model.WhiteBalance
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ManualControl {

    /** Null unless the bound camera is in manual mode. */
    val camera: StateFlow<ManualCamera?>

    /** Has to be on the preview of a manual mode session. */
    val captureCallback: CameraCaptureSession.CaptureCallback

    /** Values survive a rebind of the same lens in manual mode, and nothing else. */
    fun attach(
        camera: Camera,
        mode: CameraMode,
        lensFacing: LensFacing,
    )

    fun detach()

    /** What the camera last metered on its own, whatever has been taken over since. */
    fun metered(): ManualSettings

    fun setIso(iso: Int)

    fun setExposureTime(exposureTimeNanos: Long)

    fun setAutoExposure()

    fun setWhiteBalance(whiteBalance: WhiteBalance)

    fun setFocusDistance(focusDistance: Float)

    fun setAutoFocus()
}

internal class ManualControlImpl @Inject constructor(
    private val manualSupport: ManualSupport,
    private val manualRequestMapper: ManualRequestMapper,
    private val captureOptionsWriter: CaptureOptionsWriter,
    private val meteringTracker: MeteringTracker,
) : ManualControl {

    private val _camera = MutableStateFlow<ManualCamera?>(null)
    override val camera: StateFlow<ManualCamera?> = _camera.asStateFlow()

    override val captureCallback: CameraCaptureSession.CaptureCallback
        get() {
            return meteringTracker.callback
        }

    private var attachedCamera: Camera? = null
    private var keptSettings = ManualSettings()
    private var keptLensFacing: LensFacing? = null

    override fun attach(
        camera: Camera,
        mode: CameraMode,
        lensFacing: LensFacing,
    ) {
        attachedCamera = camera
        meteringTracker.clear()

        val isManual = mode == CameraMode.MANUAL
        if (!isManual || lensFacing != keptLensFacing) {
            keptSettings = ManualSettings()
        }
        keptLensFacing = lensFacing.takeIf { isManual }
        _camera.value = when {
            isManual -> ManualCamera(
                capabilities = manualSupport.capabilities(camera.cameraInfo),
                settings = keptSettings,
            )
            else -> null
        }
        // CameraX keeps the options with the camera across binds, so every bind writes them.
        write(keptSettings)
    }

    override fun detach() {
        attachedCamera = null
        _camera.value = null
    }

    override fun metered(): ManualSettings {
        return ManualSettings(
            iso = meteringTracker.iso,
            exposureTimeNanos = meteringTracker.exposureTimeNanos,
            focusDistance = meteringTracker.focusDistance,
        )
    }

    override fun setIso(iso: Int) {
        val manual = _camera.value ?: return
        val exposureTime = manual.settings.exposureTimeNanos
            ?: meteringTracker.exposureTimeNanos
            ?: DEFAULT_EXPOSURE_TIME_NANOS

        updateExposure(manual = manual, iso = iso, exposureTimeNanos = exposureTime)
    }

    override fun setExposureTime(exposureTimeNanos: Long) {
        val manual = _camera.value ?: return
        val iso = manual.settings.iso ?: meteringTracker.iso ?: DEFAULT_ISO

        updateExposure(manual = manual, iso = iso, exposureTimeNanos = exposureTimeNanos)
    }

    override fun setAutoExposure() {
        val manual = _camera.value ?: return

        update(manual.settings.copy(iso = null, exposureTimeNanos = null))
    }

    override fun setWhiteBalance(whiteBalance: WhiteBalance) {
        val manual = _camera.value ?: return
        if (whiteBalance !in manual.capabilities.whiteBalances) return

        update(manual.settings.copy(whiteBalance = whiteBalance))
    }

    override fun setFocusDistance(focusDistance: Float) {
        val manual = _camera.value ?: return
        val minimumFocusDistance = manual.capabilities.minimumFocusDistance ?: return

        update(
            manual.settings.copy(
                focusDistance = focusDistance.coerceIn(0f, minimumFocusDistance),
            ),
        )
    }

    override fun setAutoFocus() {
        val manual = _camera.value ?: return

        update(manual.settings.copy(focusDistance = null))
    }

    private fun updateExposure(
        manual: ManualCamera,
        iso: Int,
        exposureTimeNanos: Long,
    ) {
        val isoRange = manual.capabilities.isoRange
        val timeRange = manual.capabilities.exposureTimeRange
        if (isoRange == null || timeRange == null) return

        update(
            manual.settings.copy(
                iso = iso.coerceIn(isoRange),
                exposureTimeNanos = exposureTimeNanos.coerceIn(timeRange),
            ),
        )
    }

    private fun update(settings: ManualSettings) {
        val manual = _camera.value ?: return
        if (settings == manual.settings) return

        keptSettings = settings
        _camera.value = manual.copy(settings = settings)
        write(settings)
    }

    private fun write(settings: ManualSettings) {
        val camera = attachedCamera ?: return

        captureOptionsWriter.write(
            control = camera.cameraControl,
            options = manualRequestMapper.map(settings),
        )
    }

    private companion object {
        private const val DEFAULT_ISO = 100
        private const val DEFAULT_EXPOSURE_TIME_NANOS = 10_000_000L
    }
}
