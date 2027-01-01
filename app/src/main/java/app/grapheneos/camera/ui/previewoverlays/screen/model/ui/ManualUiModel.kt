package app.grapheneos.camera.ui.previewoverlays.screen.model.ui

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.data.camera.model.WhiteBalance
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import kotlinx.collections.immutable.ImmutableList

@Immutable
internal data class ManualUiModel(
    val parameters: ImmutableList<ManualParameterUiModel>,
    val selected: ManualParameterUiModel?,
    val adjustment: ManualAdjustmentUiModel?,
)

@Immutable
internal data class ManualParameterUiModel(
    val parameter: ManualParameter,
    val value: ManualValueUiModel,
)

@Immutable
internal sealed interface ManualValueUiModel {

    data object Auto : ManualValueUiModel

    data class Iso(
        val iso: Int,
    ) : ManualValueUiModel

    data class ShutterSpeed(
        val exposureTimeNanos: Long,
    ) : ManualValueUiModel

    data class ExposureCompensation(
        val value: Float,
    ) : ManualValueUiModel

    data class Preset(
        val whiteBalance: WhiteBalance,
    ) : ManualValueUiModel

    /** 0 is infinity, 100 the closest the lens focuses. */
    data class Focus(
        val percent: Int,
    ) : ManualValueUiModel
}

@Immutable
internal sealed interface ManualAdjustmentUiModel {

    data class Slider(
        val index: Int,
        val count: Int,
        val isResetVisible: Boolean,
    ) : ManualAdjustmentUiModel

    data class WhiteBalances(
        val choices: ImmutableList<WhiteBalance>,
        val selected: WhiteBalance,
    ) : ManualAdjustmentUiModel

    /** Compensation moves the target of auto exposure, which manual values turn off. */
    data object CompensationUnavailable : ManualAdjustmentUiModel
}
