package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraInfo
import androidx.camera.lifecycle.ProcessCameraProvider
import app.grapheneos.camera.data.camera.mapper.CameraXStateMapper
import app.grapheneos.camera.data.camera.model.LensAdjustments
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject

interface CameraAdjustmentSupport {

    fun adjustments(cameraInfo: CameraInfo): LensAdjustments

    fun adjustmentsByLens(provider: ProcessCameraProvider): Map<LensFacing, LensAdjustments>
}

internal class CameraAdjustmentSupportImpl @Inject constructor(
    private val cameraXStateMapper: CameraXStateMapper,
) : CameraAdjustmentSupport {

    override fun adjustments(
        cameraInfo: CameraInfo,
    ): LensAdjustments {
        val exposure = cameraXStateMapper.map(cameraInfo.exposureState)

        return LensAdjustments(isExposureAdjustable = exposure.isAdjustable())
    }

    override fun adjustmentsByLens(
        provider: ProcessCameraProvider,
    ): Map<LensFacing, LensAdjustments> {
        return camerasByLens(provider) { cameraInfo ->
            adjustments(cameraInfo)
        }
    }
}
