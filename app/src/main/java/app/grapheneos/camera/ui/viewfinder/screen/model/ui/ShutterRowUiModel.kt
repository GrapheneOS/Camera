package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable

@Immutable
data class ShutterRowUiModel(
    val startButton: StartButtonUiModel? = StartButtonUiModel.LensSwitch,
    val captureButton: CaptureButtonUiModel = CaptureButtonUiModel(),
    val endButton: EndButtonUiModel? = EndButtonUiModel.Gallery(),
)
