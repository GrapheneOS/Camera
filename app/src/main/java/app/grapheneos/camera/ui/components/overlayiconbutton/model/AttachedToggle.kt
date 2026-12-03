package app.grapheneos.camera.ui.components.overlayiconbutton.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
internal data class AttachedToggle(
    val checked: Boolean,
    val icon: ImageVector,
    val checkedIcon: ImageVector,
    val contentDescription: String,
)
