package app.grapheneos.camera.data.camera.session

import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.TorchState
import androidx.lifecycle.Observer
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface TorchControl {

    /** False while no camera is attached. */
    val isEnabled: StateFlow<Boolean>

    val isAvailable: Boolean
    val isStrengthSupported: Boolean
    val strengthLevel: Int

    fun attach(camera: Camera)
    fun detach()

    fun enable(enabled: Boolean)
    fun setStrengthLevel(level: Int)
}

internal class TorchControlImpl @Inject constructor() : TorchControl {

    private val _isEnabled = MutableStateFlow(false)
    override val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    override val isAvailable: Boolean
        get() {
            return camera?.cameraInfo?.hasFlashUnit() ?: false
        }

    override val isStrengthSupported: Boolean
        get() {
            return camera?.cameraInfo?.isTorchStrengthSupported ?: false
        }

    override val strengthLevel: Int
        get() {
            return camera?.cameraInfo?.torchStrengthLevel?.value
                ?: CameraInfo.TORCH_STRENGTH_LEVEL_UNSUPPORTED
        }

    private var camera: Camera? = null

    private val torchStateObserver = Observer<Int> { state ->
        _isEnabled.value = state == TorchState.ON
    }

    override fun attach(camera: Camera) {
        detach()
        this.camera = camera
        camera.cameraInfo.torchState.observeForever(torchStateObserver)
    }

    override fun detach() {
        camera?.cameraInfo?.torchState?.removeObserver(torchStateObserver)
        camera = null
        _isEnabled.value = false
    }

    override fun enable(enabled: Boolean) {
        if (!isAvailable) return

        camera?.cameraControl?.enableTorch(enabled)
    }

    override fun setStrengthLevel(level: Int) {
        camera?.cameraControl?.setTorchStrengthLevel(level)
    }
}
