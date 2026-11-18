package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable

@Immutable
data class CaptureButtonUiModel(
    val kind: CaptureButtonKind = CaptureButtonKind.Photo(extensionMode = null),
    val visible: Boolean = true,
    val enabled: Boolean = true,
    val recordsOnHold: Boolean = false,
)
