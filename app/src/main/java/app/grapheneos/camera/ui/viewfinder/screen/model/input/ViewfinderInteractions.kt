package app.grapheneos.camera.ui.viewfinder.screen.model.input

data class ViewfinderInteractions(
    val canSwitchMode: Boolean,
    val canSwitchLens: Boolean,
    val canOpenGallery: Boolean,
    val canOpenQuickSettings: Boolean,
    val canOpenCameraSettings: Boolean,
    val canCancelCaptureSession: Boolean,
    val canStartQuickVideo: Boolean,
    val captureControl: CaptureControl,
)
