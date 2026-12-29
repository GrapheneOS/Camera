package app.grapheneos.camera.ui.camerabinding

import android.view.Surface
import app.grapheneos.camera.data.core.model.DeviceOrientation

/** How far the device is turned when the display shows [surfaceRotation]. */
internal fun deviceOrientationOf(surfaceRotation: Int): DeviceOrientation {
    return when (surfaceRotation) {
        Surface.ROTATION_90 -> DeviceOrientation.DEGREES_270
        Surface.ROTATION_180 -> DeviceOrientation.DEGREES_180
        Surface.ROTATION_270 -> DeviceOrientation.DEGREES_90
        else -> DeviceOrientation.DEGREES_0
    }
}
