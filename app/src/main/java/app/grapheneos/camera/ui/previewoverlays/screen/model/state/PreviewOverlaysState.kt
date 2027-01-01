package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import app.grapheneos.camera.data.camera.model.CameraAdjustments
import app.grapheneos.camera.data.camera.model.LensAdjustments
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CameraModeCategory
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.GridType
import kotlin.time.Duration

internal data class PreviewOverlaysState(
    val settings: CameraSettings = CameraSettings(),
    val cameraAdjustments: CameraAdjustments = CameraAdjustments(),
    val displayRotation: DeviceOrientation = DeviceOrientation.DEGREES_0,
    val previewContent: PreviewContentState? = null,
    val isPreviewFlashVisible: Boolean = false,
    val isPreviewCovered: Boolean = false,
    val focus: FocusState = FocusState(),
    val level: LevelState = LevelState(),
    val requestedControl: PreviewControl = PreviewControl.Zoom,
    val zoom: ZoomState = ZoomState(),
    val exposure: ExposureState = ExposureState(),
    val manual: ManualState = ManualState(),
) {

    fun isManualVisible(): Boolean {
        return isManualShown() && isPreviewInteractive() && !isPreviewFlashVisible &&
            !isPreviewCovered
    }

    /** Holds through a capture, a rebind and Quick Settings, so the controls do not jump. */
    fun isManualShown(): Boolean {
        return isManualAvailable() && manual.camera != null &&
            previewContent?.isCaptureResultVisible != true
    }

    fun isManualAvailable(): Boolean {
        return previewContent?.mode == CameraMode.MANUAL
    }

    fun isManualExpanded(): Boolean {
        return isManualAvailable() && !manual.isCollapsed &&
            previewContent?.controlsHidden != true
    }

    /**
     * Manual mode meters through its own controls, not through taps. A lens that cannot be
     * moved has nothing else to meter, so its taps stay as they are.
     */
    fun isTapForFocusOnly(): Boolean {
        return previewContent?.mode == CameraMode.MANUAL &&
            manual.camera?.capabilities?.minimumFocusDistance != null
    }

    fun isManualFocus(): Boolean {
        return previewContent?.mode == CameraMode.MANUAL &&
            manual.camera?.settings?.focusDistance != null
    }

    fun isPreviewInteractive(): Boolean {
        val content = previewContent ?: return false
        return content.mode != CameraMode.QR_SCAN &&
            content.isPreviewStreaming &&
            !isPreviewReplaced(content)
    }

    fun isPreviewInputAvailable(): Boolean {
        return isPreviewInteractive() && !isPreviewFlashVisible && !isPreviewCovered
    }

    fun isGridVisible(): Boolean {
        val content = previewContent ?: return false
        return settings.gridType != GridType.NONE &&
            content.mode != CameraMode.QR_SCAN &&
            !isPreviewHidden(content)
    }

    fun visibleSelfTimerRemaining(): Duration? {
        val content = previewContent ?: return null
        return when {
            content.mode == CameraMode.QR_SCAN || isPreviewHidden(content) -> null
            else -> content.selfTimerRemaining
        }
    }

    fun isFocusVisible(): Boolean {
        return focus.selection?.visible == true && isPreviewInteractive() && !isPreviewFlashVisible
    }

    fun isLevelVisible(): Boolean {
        return isLevelAvailable() && level.visible
    }

    fun isLevelAvailable(): Boolean {
        val content = previewContent ?: return false

        return settings.gyroscopeSuggestions &&
            content.mode.category == CameraModeCategory.PHOTO &&
            content.lensFacing == LensFacing.BACK &&
            content.isPreviewStreaming &&
            content.selfTimerRemaining == null &&
            !isPreviewReplaced(content)
    }

    fun adjustments(): LensAdjustments {
        val content = previewContent ?: return LensAdjustments()
        return cameraAdjustments.of(content.modeSlot())
    }

    fun isZoomAvailable(): Boolean {
        val content = previewContent ?: return false
        return content.mode != CameraMode.QR_SCAN &&
            !content.isCaptureResultVisible &&
            zoom.isAdjustable()
    }

    fun activeControl(): PreviewControl? {
        if (previewContent?.controlsHidden == true) return null

        val defaultControl = PreviewControl.Zoom.takeIf { isZoomAvailable() }
        return when (requestedControl) {
            PreviewControl.Zoom -> defaultControl
            PreviewControl.Exposure -> PreviewControl.Exposure.takeIf {
                !isManualAvailable() && isPreviewInteractive() &&
                    exposure.value?.isAdjustable() == true
            } ?: defaultControl
        }
    }

    fun isZoomActive(): Boolean {
        return activeControl() == PreviewControl.Zoom
    }

    fun isExposureActive(): Boolean {
        return activeControl() == PreviewControl.Exposure
    }

    fun withResolvedControlRequest(): PreviewOverlaysState {
        return copy(requestedControl = activeControl() ?: PreviewControl.Zoom)
    }

    fun withPerFrameValuesOf(other: PreviewOverlaysState): PreviewOverlaysState {
        return copy(
            level = other.level,
            zoom = zoom.withPerFrameValuesOf(other.zoom),
        )
    }

    private fun isPreviewHidden(content: PreviewContentState): Boolean {
        return isPreviewReplaced(content) || isPreviewFlashVisible
    }

    private fun isPreviewReplaced(content: PreviewContentState): Boolean {
        return content.isTransitionFrameVisible || content.isCaptureResultVisible
    }
}
