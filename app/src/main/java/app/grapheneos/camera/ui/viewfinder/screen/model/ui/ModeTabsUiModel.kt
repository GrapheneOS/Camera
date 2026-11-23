package app.grapheneos.camera.ui.viewfinder.screen.model.ui

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.ModeGroup
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class ModeTabsUiModel(
    val visible: Boolean = false,
    val modes: ImmutableList<CameraMode> = persistentListOf(),
    val selectedGroup: ModeGroup = ModeGroup.PHOTO,
    val selectedMode: CameraMode = CameraMode.CAMERA,
    val targetMode: CameraMode = CameraMode.CAMERA,
    val selectionId: Int = 0,
    val isSwitching: Boolean = false,
)
