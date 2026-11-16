package app.grapheneos.camera.data.camera.model

import android.util.Size

data class QuickVideoBinding(
    val probeKey: QuickVideoProbeKey,
    val settings: QuickVideoBindSettings,
    val photoResolution: Size,
)
