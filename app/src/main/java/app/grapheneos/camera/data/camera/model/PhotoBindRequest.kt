package app.grapheneos.camera.data.camera.model

import android.util.Size

/** [resolution] is the one the photo is held to; null leaves the choice to CameraX. */
data class PhotoBindRequest(
    val settings: PhotoBindSettings,
    val ultraHdr: Boolean,
    val resolution: Size?,
    val targetRotation: Int,
)
