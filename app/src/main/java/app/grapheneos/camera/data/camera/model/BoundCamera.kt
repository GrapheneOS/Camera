package app.grapheneos.camera.data.camera.model

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.model.VideoQuality

data class BoundCamera(
    val mode: CameraMode,
    val lensFacing: LensFacing,
    val hasFlashUnit: Boolean,
    val videoQualities: List<VideoQuality>,
    val highFrameRate: HighFrameRateSupport? = null,
    val isLowLightBoostSupported: Boolean = false,
) {

    fun modeSlot(): ModeSlot {
        return ModeSlot(
            mode = mode,
            lensFacing = lensFacing,
        )
    }

    fun recordingLight(): FlashMode? {
        return when {
            lensFacing == LensFacing.FRONT -> FlashMode.SELF_ILLUMINATION
            hasFlashUnit -> FlashMode.ON
            else -> null
        }
    }

    fun flashModes(): List<FlashMode> {
        // The flash and low light boost are metered by auto exposure, which manual mode can turn
        // off at any moment.
        if (mode == CameraMode.MANUAL) {
            return listOfNotNull(
                FlashMode.OFF,
                FlashMode.SELF_ILLUMINATION.takeIf { lensFacing == LensFacing.FRONT },
            )
        }
        return buildList {
            add(FlashMode.OFF)
            if (hasFlashUnit && mode.category != CameraModeCategory.VIDEO) {
                add(FlashMode.AUTO)
            }
            if (hasFlashUnit) {
                add(FlashMode.ON)
            }
            if (lensFacing == LensFacing.FRONT) {
                add(FlashMode.SELF_ILLUMINATION)
            }
            if (isLowLightBoostSupported) {
                add(FlashMode.LOW_LIGHT_BOOST)
            }
        }
    }
}
