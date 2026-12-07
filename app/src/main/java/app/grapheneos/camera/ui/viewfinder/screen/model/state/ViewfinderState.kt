package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.data.core.model.VideoQuality
import app.grapheneos.camera.data.permission.model.AppPermission
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.ModeSettings
import app.grapheneos.camera.data.settings.model.SettingsDefaults
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderDialog
import com.google.zxing.BarcodeFormat

data class ViewfinderState(
    val mode: CameraMode,
    val requiresVideoModeOnly: Boolean,
    val lastPhotoMode: CameraMode = CameraMode.PHOTO,
    val isCaptureSession: Boolean = false,
    val showsCameraModeTabs: Boolean = false,
    val settings: CameraSettings = CameraSettings(),
    val modeSettings: ModeSettings = ModeSettings(),
    val quickVideoQuality: VideoQuality = SettingsDefaults.VIDEO_QUALITY,
    val session: ViewfinderSessionState = ViewfinderSessionState(),
    val modeStrip: ViewfinderModeStripState = ViewfinderModeStripState(),
    val preview: ViewfinderPreviewState = ViewfinderPreviewState(),
    val flashMode: FlashMode = SettingsDefaults.FLASH_MODE,
    val capture: ViewfinderCaptureState = ViewfinderCaptureState(),
    val gallery: ViewfinderGalleryState = ViewfinderGalleryState(),
    val recording: ViewfinderRecordingState = ViewfinderRecordingState(),
    val missingPermissions: Set<AppPermission> = emptySet(),
    val dialog: ViewfinderDialog? = null,
    val isSettingsPanelOpen: Boolean = false,
    val deviceOrientation: DeviceOrientation? = null,
    val displayRotation: DeviceOrientation = DeviceOrientation.DEGREES_0,
    val autoRotateEnabled: Boolean = false,
    val keepsScreenAwake: Boolean = false,
) {

    fun isQrMode(): Boolean {
        return mode.category == CameraModeCategory.QR
    }

    fun isVideoMode(): Boolean {
        return mode.category == CameraModeCategory.VIDEO
    }

    fun hidesControls(): Boolean {
        return capture.isSelfTimerRunning() || recording.hidesControls()
    }

    fun modeStripTarget(): CameraMode {
        return modeStrip.pendingMode ?: mode
    }

    fun stripGroup(): ModeGroup {
        return modeStripTarget().group
    }

    fun stripModes(): List<CameraMode> {
        val group = stripGroup()

        return session.availableModes.filter { it.group == group }
    }

    fun aspectRatio(): AspectRatio {
        return when (mode.category) {
            CameraModeCategory.PHOTO -> settings.aspectRatio
            CameraModeCategory.VIDEO -> AspectRatio.RATIO_16_9
            CameraModeCategory.QR -> AspectRatio.RATIO_4_3
        }
    }

    fun barcodeFormats(): Set<BarcodeFormat> {
        return when {
            settings.scanAllCodes -> BarcodeFormat.entries.toSet()
            else -> BarcodeFormat.entries.filterTo(mutableSetOf()) {
                it.name in settings.enabledBarcodeFormats
            }
        }
    }

    fun isReviewingRecordedVideo(): Boolean {
        val isAwaitingReview = capture.hasResult() || recording.isSaving

        return isCaptureSession && requiresVideoModeOnly && isAwaitingReview
    }

    fun includesLocation(): Boolean {
        return settings.geoTagging && AppPermission.LOCATION !in missingPermissions
    }

    fun includesAudio(): Boolean {
        return settings.includeAudio && AppPermission.MICROPHONE !in missingPermissions
    }

    fun lacksMicrophone(): Boolean {
        return settings.includeAudio && AppPermission.MICROPHONE in missingPermissions
    }

    fun selfIlluminates(): Boolean {
        return when {
            session.lensFacing != LensFacing.FRONT -> false

            mode.category == CameraModeCategory.PHOTO && recording.isActive() -> {
                recording.isLightEnabled
            }

            else -> modeSettings.flashMode == FlashMode.SELF_ILLUMINATION
        }
    }
}
