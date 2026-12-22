package app.grapheneos.camera.ui.viewfinder.screen

import app.grapheneos.camera.data.camera.model.PreviewTarget
import app.grapheneos.camera.domain.capture.model.ThumbnailSize

class ViewfinderHost(
    val previewTarget: PreviewTarget,
    val previewFrames: PreviewFrameHolder,
    val thumbnailSize: ThumbnailSize,
)
