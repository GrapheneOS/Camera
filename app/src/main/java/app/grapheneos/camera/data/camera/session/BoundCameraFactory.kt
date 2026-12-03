package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraInfo
import app.grapheneos.camera.data.camera.model.BoundCamera
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.HighFrameRateSupport
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject

interface BoundCameraFactory {

    fun create(
        cameraInfo: CameraInfo,
        settings: CameraBindSettings,
        lensFacing: LensFacing,
        highFrameRate: HighFrameRateSupport?,
        appliedExtensionMode: ExtensionMode?,
    ): BoundCamera
}

internal class BoundCameraFactoryImpl @Inject constructor(
    private val lowLightBoostSupport: LowLightBoostSupport,
    private val videoQualitySupport: VideoQualitySupport,
) : BoundCameraFactory {

    override fun create(
        cameraInfo: CameraInfo,
        settings: CameraBindSettings,
        lensFacing: LensFacing,
        highFrameRate: HighFrameRateSupport?,
        appliedExtensionMode: ExtensionMode?,
    ): BoundCamera {
        return BoundCamera(
            mode = settings.mode,
            lensFacing = lensFacing,
            hasFlashUnit = cameraInfo.hasFlashUnit(),
            isLowLightBoostSupported = lowLightBoostSupport.isSupported(
                cameraInfo = cameraInfo,
                extensionMode = appliedExtensionMode,
            ),
            videoQualities = when {
                settings.video != null -> videoQualitySupport.supported(cameraInfo)
                else -> emptyList()
            },
            highFrameRate = highFrameRate,
        )
    }
}
