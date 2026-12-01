package app.grapheneos.camera.ui.quicksettings.screen.model

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.core.model.VideoQuality
import kotlin.time.Duration

@Immutable
internal data class QuickSettingsUiState(
    val modeGroup: ModeGroup = ModeGroup.PHOTO,
    val flash: QuickChoiceUiModel<FlashMode>? = null,
    val selfTimer: QuickChoiceUiModel<Duration>? = null,
    val aspectRatio: QuickChoiceUiModel<AspectRatio>? = null,
    val videoQuality: QuickChoiceUiModel<VideoQuality>? = null,
    val videoFrameRate: QuickChoiceUiModel<VideoFrameRate>? = null,
    val includeAudio: Boolean? = null,
    val settingsButtonVisible: Boolean = true,
    val dialog: QuickSettingsDialog? = null,
)
