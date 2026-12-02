package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import app.grapheneos.camera.data.camera.model.CameraExposure

internal data class ExposureState(
    val value: CameraExposure? = null,
    val isPressed: Boolean = false,
    val keepsResetUntilRelease: Boolean = false,
    val interactionId: Long = 0,
) {

    fun isResetVisible(): Boolean {
        return value?.isCompensated() == true || keepsResetUntilRelease
    }

    fun withValue(value: CameraExposure): ExposureState {
        return copy(
            value = value,
            keepsResetUntilRelease = keepsResetUntilRelease || (isPressed && value.isCompensated()),
        )
    }

    fun withPressed(isPressed: Boolean): ExposureState {
        return copy(
            isPressed = isPressed,
            keepsResetUntilRelease = isPressed && isResetVisible(),
        )
    }

    fun idle(): ExposureState {
        return copy(
            isPressed = false,
            keepsResetUntilRelease = false,
        )
    }

    fun reset(): ExposureState {
        return ExposureState(interactionId = interactionId)
    }
}
