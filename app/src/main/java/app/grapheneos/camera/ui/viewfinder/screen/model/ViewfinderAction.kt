package app.grapheneos.camera.ui.viewfinder.screen.model

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.data.permission.model.AppPermission
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeDirection
import app.grapheneos.camera.ui.viewfinder.screen.model.input.VolumeKey

sealed interface ViewfinderAction {

    sealed interface CameraAction : ViewfinderAction {

        data object LensSwitchClicked : CameraAction

        data class ModeSelected(
            val mode: CameraMode,
        ) : CameraAction

        data class ModeGroupSelected(
            val group: ModeGroup,
        ) : CameraAction

        data class DisplayRotationChanged(
            val rotation: DeviceOrientation,
        ) : CameraAction

        sealed interface ModeStrip : CameraAction {

            data class Released(
                val mode: CameraMode,
            ) : ModeStrip

            data class Settled(
                val mode: CameraMode,
            ) : ModeStrip
        }

        sealed interface Preview : CameraAction {

            data object Tapped : Preview

            data class Swiped(
                val direction: SwipeDirection,
            ) : Preview
        }
    }

    sealed interface CaptureAction : ViewfinderAction {

        data object ShutterClicked : CaptureAction

        data object CaptureButtonClicked : CaptureAction

        data object CaptureKeyPressed : CaptureAction

        sealed interface ShutterHold : CaptureAction {

            data object Started : ShutterHold

            data object Released : ShutterHold

            data object Locked : ShutterHold
        }

        data object GalleryClicked : CaptureAction

        data object GalleryLongClicked : CaptureAction

        data object SelfTimerStartClicked : CaptureAction

        data object SelfTimerCancelClicked : CaptureAction

        data object StorageLocationNotFound : CaptureAction

        data object CancelClicked : CaptureAction

        data object RetakeClicked : CaptureAction

        data object PlayResultClicked : CaptureAction

        sealed interface VolumeKeyEvent : CaptureAction {

            val key: VolumeKey

            data class Pressed(
                override val key: VolumeKey,
            ) : VolumeKeyEvent

            data class LongPressed(
                override val key: VolumeKey,
            ) : VolumeKeyEvent

            data class Released(
                override val key: VolumeKey,
            ) : VolumeKeyEvent

            data class Canceled(
                override val key: VolumeKey,
            ) : VolumeKeyEvent
        }
    }

    sealed interface RecordingAction : ViewfinderAction {

        data object RecordingStopRequested : RecordingAction

        data object RecordingRequested : RecordingAction

        data class StartSoundPlayed(
            val recordingId: Int,
        ) : RecordingAction

        data class MuteToggled(
            val muted: Boolean,
        ) : RecordingAction

        data class RecordingPauseToggled(
            val paused: Boolean,
        ) : RecordingAction
    }

    sealed interface LifecycleAction : ViewfinderAction {

        data object ScreenStarted : LifecycleAction

        data object ScreenStopped : LifecycleAction

        data object ScreenResumed : LifecycleAction

        data object ScreenPaused : LifecycleAction

        data object ScreenInteracted : LifecycleAction

        data object PreviewStreamingStarted : LifecycleAction

        data object PreviewStreamingStopped : LifecycleAction

        data object ScreenDestroyed : LifecycleAction

        data class ScreenCreated(
            val host: ViewfinderHost,
        ) : LifecycleAction
    }

    sealed interface PermissionAction : ViewfinderAction {

        data class RequestAnswered(
            val permission: AppPermission,
        ) : PermissionAction

        data class RationaleRequired(
            val permission: AppPermission,
        ) : PermissionAction
    }

    sealed interface LocationAction : ViewfinderAction {

        data object EnableLocationClicked : LocationAction
    }

    sealed interface SettingsAction : ViewfinderAction {

        data object QuickSettingsButtonClicked : SettingsAction

        data object QuickSettingsButtonLongClicked : SettingsAction

        data class ScanAllCodesToggled(
            val enabled: Boolean,
        ) : SettingsAction

        data class StatusBarClicked(
            val setting: QuickSetting,
        ) : SettingsAction

        data class SettingsPanelVisibilityChanged(
            val visible: Boolean,
        ) : SettingsAction
    }

    sealed interface DialogAction : ViewfinderAction {

        data object Dismissed : DialogAction

        data object PictureFailureDetailsClicked : DialogAction

        data object PictureFailureDetailsCopyClicked : DialogAction

        data object QrResultDismissed : DialogAction

        data class QrResultCopyClicked(
            val text: String,
        ) : DialogAction

        sealed interface Choice : DialogAction {

            data object PermissionSettingsClicked : Choice

            data object RecordWithoutAudioClicked : Choice

            data object CameraSettingsClicked : Choice
        }
    }
}
