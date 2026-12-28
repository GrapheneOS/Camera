package app.grapheneos.camera.ui.camerabinding

import app.grapheneos.camera.data.camera.session.CameraSession
import javax.inject.Inject

interface CameraBindingFactory {

    fun create(client: CameraBinding.Client): CameraBinding
}

internal class CameraBindingFactoryImpl @Inject constructor(
    private val session: CameraSession,
) : CameraBindingFactory {

    override fun create(client: CameraBinding.Client): CameraBinding {
        return CameraBindingImpl(
            session = session,
            client = client,
        )
    }
}
