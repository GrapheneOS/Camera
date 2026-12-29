package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.graphics.Bitmap
import android.util.Log
import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.CameraCapabilities
import app.grapheneos.camera.data.camera.model.CameraSessionEvent
import app.grapheneos.camera.data.camera.session.CameraSession
import app.grapheneos.camera.data.camera.session.TorchControl
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.domain.camera.usecase.ResolveAvailableModes
import app.grapheneos.camera.domain.camera.usecase.ResolveDroppedVideoQuality
import app.grapheneos.camera.domain.core.model.CameraEntryPoint
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import javax.inject.Inject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

interface ViewfinderCameraDelegate {

    val lensFacing: LensFacing
    val isCameraReady: Boolean
    val canRecord: Boolean

    fun bind(stateHolder: ViewfinderStateHolder)

    fun setLensFacing(lensFacing: LensFacing)

    suspend fun trackSession()

    fun onScreenCreated(host: ViewfinderHost)
    fun onScreenDestroyed()

    fun refreshSessionState()
    fun announceBind()
    fun unbindCamera()

    fun applyFlashMode(value: FlashMode)
    fun toggleTorch()

    fun dismissQrResult()

    fun capabilities(): CameraCapabilities

    fun holdPreviewFrame()
    fun currentPreviewFrame(): Bitmap?
}

internal class ViewfinderCameraDelegateImpl @Inject constructor(
    private val session: CameraSession,
    private val torch: TorchControl,
    private val entryPoint: CameraEntryPoint,
    private val resolveAvailableModes: ResolveAvailableModes,
    private val resolveDroppedVideoQuality: ResolveDroppedVideoQuality,
) : ViewfinderCameraDelegate {

    private lateinit var stateHolder: ViewfinderStateHolder

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private var host: ViewfinderHost? = null

    override val lensFacing: LensFacing
        get() {
            return session.lensFacing
        }

    override val isCameraReady: Boolean
        get() {
            return session.camera != null
        }

    override val canRecord: Boolean
        get() {
            return session.camera != null && session.videoCapture != null
        }

    override fun bind(stateHolder: ViewfinderStateHolder) {
        this.stateHolder = stateHolder
    }

    override fun setLensFacing(lensFacing: LensFacing) {
        session.lensFacing = lensFacing
        stateHolder.update {
            it.copy(session = it.session.copy(lensFacing = lensFacing))
        }
    }

    override suspend fun trackSession() {
        coroutineScope {
            launch {
                session.events.collect { event ->
                    onSessionEvent(event)
                }
            }

            launch {
                torch.isEnabled.collect { isEnabled ->
                    onTorchChanged(isEnabled)
                }
            }

            launch {
                stateHolder.state
                    .map { state -> state.barcodeFormats() }
                    .distinctUntilChanged()
                    .collect { barcodeFormats -> session.setBarcodeFormats(barcodeFormats) }
            }

            launch {
                stateHolder.state
                    .map { state -> state.modeSettings.flashMode }
                    .distinctUntilChanged()
                    .collect(::applyFlashMode)
            }

            stateHolder.state
                .mapNotNull { state -> state.deviceOrientation }
                .distinctUntilChanged()
                .collect { orientation -> session.setCaptureOrientation(orientation) }
        }
    }

    override fun onScreenCreated(host: ViewfinderHost) {
        this.host = host
    }

    override fun onScreenDestroyed() {
        host = null

        stateHolder.update {
            it.copy(session = it.session.copy(isQrResultShown = false))
        }
    }

    override fun refreshSessionState() {
        stateHolder.update {
            it.copy(
                session = it.session.copy(
                    lensFacing = session.lensFacing,
                    canTakePicture = session.imageCapture != null,
                    canRecord = session.videoCapture != null,
                    sensorOrientationDegrees = session.sensorOrientationDegrees,
                ),
            )
        }
    }

    override fun announceBind() {
        loadTabs()
    }

    override fun unbindCamera() {
        session.unbind()
    }

    override fun applyFlashMode(value: FlashMode) {
        session.setFlashMode(
            flashMode = value,
            slot = ModeSlot(
                mode = state.mode,
                lensFacing = session.lensFacing,
            ),
        )
        stateHolder.update {
            it.copy(flashMode = value)
        }
    }

    override fun toggleTorch() {
        torch.enable(!torch.isEnabled.value)
    }

    override fun dismissQrResult() {
        stateHolder.update { it.copy(session = it.session.copy(isQrResultShown = false)) }
    }

    override fun capabilities(): CameraCapabilities {
        return session.capabilities()
    }

    override fun holdPreviewFrame() {
        host?.previewFrames?.holdCurrentFrame()
    }

    override fun currentPreviewFrame(): Bitmap? {
        return host?.previewFrames?.currentFrame()
    }

    private fun onSessionEvent(event: CameraSessionEvent) {
        when (event) {
            is CameraSessionEvent.FeaturesSelected -> onFeaturesSelected(event)
            is CameraSessionEvent.QrCodeScanned -> showQrResult(event.text)

            is CameraSessionEvent.ExtensionsUnavailable -> {
                postEffect(Effect.ShowMessage(R.string.extensions_manager_init_failure))
            }
        }
    }

    private fun onFeaturesSelected(event: CameraSessionEvent.FeaturesSelected) {
        // The full request-vs-result picture (including which stabilization feature, if any,
        // survived) is only ever logged, never shown: the lead wants EIS left silently in its
        // known state -- 4K keeps priority and stabilization is given up without a notice.
        Log.i(TAG, "Requested ${event.requested} but got ${event.selected}")

        val droppedQuality = resolveDroppedVideoQuality(
            lensFacing = event.boundLensFacing,
            requestedQualityFeature = event.qualityFeature,
            selected = event.selected,
        ) ?: return

        postEffect(Effect.ShowVideoQualityUnsupported(droppedQuality))
    }

    private fun showQrResult(text: String) {
        if (state.session.isQrResultShown) return

        session.unbind()

        stateHolder.update { it.copy(session = it.session.copy(isQrResultShown = true)) }

        postEffect(Effect.ShowQrResult(text))
    }

    private fun onTorchChanged(isEnabled: Boolean) {
        stateHolder.update { state ->
            state.copy(session = state.session.copy(isTorchEnabled = isEnabled))
        }
    }

    private fun loadTabs() {
        if (!entryPoint.showsCameraModeTabs) {
            return
        }

        session.probeUnknownExtensions(
            onRestart = { loadTabs() },
            onSettled = { buildTabs() },
        )
    }

    private fun buildTabs() {
        val availableModes = resolveAvailableModes(
            allowsQrScanning = entryPoint.allowsQrScanning,
            extensionsAvailable = session.extensionsAvailable,
        )

        stateHolder.update {
            it.copy(session = it.session.copy(availableModes = availableModes))
        }
    }

    private fun postEffect(effect: Effect) {
        stateHolder.postEffect(effect)
    }

    private companion object {
        private const val TAG = "ViewfinderCamera"
    }
}
