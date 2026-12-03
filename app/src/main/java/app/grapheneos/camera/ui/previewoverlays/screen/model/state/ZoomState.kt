package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomDirection

internal data class ZoomState(
    val value: CameraZoom? = null,
    val lensFacing: LensFacing = LensFacing.BACK,
    val isExpanded: Boolean = false,
    val isControlPressed: Boolean = false,
    val isPreviewPinching: Boolean = false,
    val shutterZoom: ShutterZoomState? = null,
    val interactionId: Long = 0,
    val pendingPreset: Preset? = null,
    val keyPress: ZoomKeyPress? = null,
) {

    fun isAdjustable(): Boolean {
        return value?.isAdjustable() == true
    }

    fun targetRatio(): Float? {
        return pendingPreset?.ratio ?: value?.zoomRatio
    }

    fun isContinuouslyAdjusted(): Boolean {
        return isPreviewPinching || keyPress?.isHeld == true
    }

    fun isBeingAdjusted(): Boolean {
        return isControlPressed || isPreviewPinching || keyPress != null || pendingPreset != null
    }

    fun heldKeyDirection(): ZoomDirection? {
        return when (keyPress?.isHeld) {
            true -> keyPress.key.direction
            else -> null
        }
    }

    fun withPerFrameValuesOf(other: ZoomState): ZoomState {
        val otherValue = other.value

        return copy(
            value = when {
                value == null || otherValue == null -> value
                else -> value.copy(
                    zoomRatio = otherValue.zoomRatio,
                    linearZoom = otherValue.linearZoom,
                )
            },
            shutterZoom = other.shutterZoom,
            interactionId = other.interactionId,
        )
    }

    fun idle(): ZoomState {
        return ZoomState(
            value = value,
            lensFacing = lensFacing,
            interactionId = interactionId,
        )
    }

    data class Preset(
        val ratio: Float,
        val requestId: Long,
    )
}
