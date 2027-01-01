package app.grapheneos.camera.ui.previewoverlays.screen.model

import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.data.camera.model.WhiteBalance
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewContentState

internal sealed interface PreviewOverlaysAction {

    sealed interface LifecycleAction : PreviewOverlaysAction {

        data object ScreenResumed : LifecycleAction

        data object ScreenPaused : LifecycleAction
    }

    sealed interface FocusAction : PreviewOverlaysAction {

        data object FocusKeyPressed : FocusAction

        data object PreviewTapped : FocusAction

        data object PreviewLongPressed : FocusAction

        data object PreviewGestureStarted : FocusAction

        data class PreviewPressed(
            val x: Float,
            val y: Float,
            val hitRadius: Float,
        ) : FocusAction
    }

    sealed interface PreviewAction : PreviewOverlaysAction {

        data class DisplayRotationChanged(
            val rotation: DeviceOrientation,
        ) : PreviewAction

        data class PreviewContentChanged(
            val content: PreviewContentState,
        ) : PreviewAction

        data class PreviewFlashVisibilityChanged(
            val visible: Boolean,
        ) : PreviewAction

        data class PreviewCoveredChanged(
            val isCovered: Boolean,
        ) : PreviewAction
    }

    sealed interface ExposureAction : PreviewOverlaysAction {

        data object ButtonClicked : ExposureAction

        data object ResetClicked : ExposureAction

        data class ValueChanged(
            val value: Float,
        ) : ExposureAction

        data class PressChanged(
            val isPressed: Boolean,
        ) : ExposureAction
    }

    sealed interface ManualAction : PreviewOverlaysAction {

        data object ToggleClicked : ManualAction

        data object SliderPressed : ManualAction

        data object AutoClicked : ManualAction

        data class ParameterSelected(
            val parameter: ManualParameter,
        ) : ManualAction

        data class StopSelected(
            val index: Int,
        ) : ManualAction

        data class WhiteBalanceSelected(
            val whiteBalance: WhiteBalance,
        ) : ManualAction
    }

    sealed interface ZoomAction : PreviewOverlaysAction {

        data object Expanded : ZoomAction

        data class RatioChanged(
            val ratio: Float,
        ) : ZoomAction

        data class PresetSelected(
            val ratio: Float,
        ) : ZoomAction

        data object PreviewPinchStarted : ZoomAction

        data class PreviewPinchScaleChanged(
            val scaleFactor: Float,
        ) : ZoomAction

        data object PreviewPinchFinished : ZoomAction

        data class ShutterDragged(
            val offset: Dp,
            val upwardTravel: Dp,
            val downwardTravel: Dp,
        ) : ZoomAction

        data class ControlPressChanged(
            val isPressed: Boolean,
        ) : ZoomAction

        sealed interface ZoomKeyEvent : ZoomAction {

            val key: ZoomKey

            data class Pressed(
                override val key: ZoomKey,
            ) : ZoomKeyEvent

            data class LongPressed(
                override val key: ZoomKey,
            ) : ZoomKeyEvent

            data class Released(
                override val key: ZoomKey,
            ) : ZoomKeyEvent
        }
    }
}
