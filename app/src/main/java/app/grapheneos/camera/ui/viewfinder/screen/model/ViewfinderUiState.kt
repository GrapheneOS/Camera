package app.grapheneos.camera.ui.viewfinder.screen.model

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureResultUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.PreviewUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.QrUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.SubSettingUiModel
import kotlin.time.Duration

@Immutable
data class ViewfinderUiState(
    val mode: CameraMode = CameraMode.CAMERA,
    val lensFacing: LensFacing = LensFacing.BACK,
    val preview: PreviewUiModel = PreviewUiModel(),
    val modeTabs: ModeTabsUiModel = ModeTabsUiModel(),
    val shutterRow: ShutterRowUiModel = ShutterRowUiModel(),
    val selfTimerRemaining: Duration? = null,
    val recording: RecordingUiModel = RecordingUiModel(),
    val qr: QrUiModel = QrUiModel(),
    val captureResult: CaptureResultUiModel = CaptureResultUiModel(),
    val iconRotationDegrees: Float = 0f,
    val cancelButtonVisible: Boolean = false,
    val controlsHidden: Boolean = false,
    val isTakingPicture: Boolean = false,
    val keepScreenOn: Boolean = false,
    val isSelfIlluminating: Boolean = false,
    val isSettingsPanelAvailable: Boolean = false,
    val subSetting: SubSettingUiModel? = null,
    val handlesVolumeKeys: Boolean = true,
    val dialog: ViewfinderDialog? = null,
)
