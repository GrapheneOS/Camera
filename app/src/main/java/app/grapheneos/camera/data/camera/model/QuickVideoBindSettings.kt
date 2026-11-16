package app.grapheneos.camera.data.camera.model

import app.grapheneos.camera.data.core.model.VideoQuality

data class QuickVideoBindSettings(
    val quality: VideoQuality,
    val mirrorOnFrontCamera: Boolean,
)
