package app.grapheneos.camera.ui.previewoverlays.screen.model.input

internal enum class ZoomKey(
    val direction: ZoomDirection,
    val isVolumeKey: Boolean,
) {
    VOLUME_UP(
        direction = ZoomDirection.IN,
        isVolumeKey = true,
    ),
    VOLUME_DOWN(
        direction = ZoomDirection.OUT,
        isVolumeKey = true,
    ),
    ZOOM_IN(
        direction = ZoomDirection.IN,
        isVolumeKey = false,
    ),
    ZOOM_OUT(
        direction = ZoomDirection.OUT,
        isVolumeKey = false,
    ),
}
