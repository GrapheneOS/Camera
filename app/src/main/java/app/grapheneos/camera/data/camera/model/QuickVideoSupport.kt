package app.grapheneos.camera.data.camera.model

import android.util.Size
import app.grapheneos.camera.data.core.model.VideoQuality

sealed interface QuickVideoSupport {

    data object Unsupported : QuickVideoSupport

    data class Supported(
        val photoResolution: Size,
        val videoQuality: VideoQuality,
    ) : QuickVideoSupport
}
