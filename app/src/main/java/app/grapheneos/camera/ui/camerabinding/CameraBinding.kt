package app.grapheneos.camera.ui.camerabinding

import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.PreviewTarget
import app.grapheneos.camera.data.camera.session.CameraSession
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing

/**
 * Binds the camera to a screen's preview: waits for the camera provider, takes the other lens when
 * the preferred one is missing and binds what the [Client] asks for. The camera session shows one
 * preview, so it serves one screen at a time.
 */
interface CameraBinding {

    fun onScreenCreated(target: PreviewTarget)
    fun onScreenDestroyed()

    /**
     * Binds once the camera provider is ready; [forced] binds again a camera that is already bound.
     * Needs the camera permission.
     */
    fun start(forced: Boolean)

    fun rebind()

    /** Rebinds with the other lens; false when the camera lacks it. */
    fun switchLens(): Boolean

    fun setPreviewRotation(rotation: DeviceOrientation)

    /** The screen the camera is bound for. */
    interface Client {
        val extensionMode: ExtensionMode?
        val preferredLensFacing: LensFacing

        fun onCameraUnavailable()

        /** Null leaves the camera as it is. */
        fun prepareBind(): CameraBindSettings?
        fun onLensSelected(lensFacing: LensFacing)
        fun onBindOutcome(outcome: BindOutcome)
    }
}

internal class CameraBindingImpl(
    private val session: CameraSession,
    private val client: CameraBinding.Client,
) : CameraBinding {

    override fun onScreenCreated(target: PreviewTarget) {
        session.setPreviewTarget(target)
    }

    override fun onScreenDestroyed() {
        session.setPreviewTarget(null)
    }

    override fun start(forced: Boolean) {
        session.initialize(
            extensionMode = client.extensionMode,
            onReady = { bind(forced = forced) },
            onUnavailable = client::onCameraUnavailable,
        )
    }

    override fun rebind() {
        bind(forced = true)
    }

    override fun switchLens(): Boolean {
        val lensFacing = session.lensFacing.opposite()
        val isSupported = session.isLensFacingSupported(
            lensFacing = lensFacing,
            extensionMode = client.extensionMode,
        )
        if (!isSupported) return false

        session.lensFacing = lensFacing
        rebind()

        return true
    }

    override fun setPreviewRotation(rotation: DeviceOrientation) {
        session.setPreviewRotation(rotation)
    }

    private fun bind(forced: Boolean) {
        if (!canBind(forced)) return
        val settings = client.prepareBind() ?: return

        selectLens()
        client.onBindOutcome(session.bind(settings))
    }

    private fun canBind(forced: Boolean): Boolean {
        return when {
            !session.isActive -> false
            session.cameraProvider == null -> false
            else -> forced || !session.isBound
        }
    }

    private fun selectLens() {
        val extensionMode = client.extensionMode
        session.lensFacing = client.preferredLensFacing.supportedOrOpposite {
            session.isLensFacingSupported(
                lensFacing = it,
                extensionMode = extensionMode,
            )
        }
        session.selectLensFacing(session.lensFacing)
        client.onLensSelected(session.lensFacing)
    }
}
