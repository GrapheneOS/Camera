package app.grapheneos.camera.ui.previewoverlays.screen.mapper

import app.grapheneos.camera.data.camera.model.ManualCamera
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapper
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualAdjustmentUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualParameterUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualValueUiModel
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.collections.immutable.toImmutableList

internal interface ManualUiStateMapper {

    fun map(state: ManualState): ManualUiModel?
}

internal class ManualUiStateMapperImpl @Inject constructor(
    private val manualStopsMapper: ManualStopsMapper,
) : ManualUiStateMapper {

    override fun map(state: ManualState): ManualUiModel? {
        val camera = state.camera ?: return null
        val parameters = ManualParameter.entries.filter { parameter ->
            isOffered(parameter, state, camera)
        }.map { parameter ->
            ManualParameterUiModel(
                parameter = parameter,
                value = value(parameter, state, camera),
            )
        }
        val selection = parameters.firstOrNull { it.parameter == state.selected }
            ?: parameters.firstOrNull()

        return selection?.let { selected ->
            ManualUiModel(
                parameters = parameters.toImmutableList(),
                selected = selected,
                adjustment = adjustment(selected.parameter, state, camera),
            )
        }
    }

    private fun isOffered(
        parameter: ManualParameter,
        state: ManualState,
        camera: ManualCamera,
    ): Boolean {
        val capabilities = camera.capabilities
        val isoStops = capabilities.isoRange?.let(manualStopsMapper::isoStops).orEmpty()
        val timeStops = capabilities.exposureTimeRange
            ?.let(manualStopsMapper::exposureTimeStops)
            .orEmpty()
        // ISO and exposure time can only be taken over together.
        val isExposureOffered = isoStops.size > 1 && timeStops.size > 1

        return when (parameter) {
            ManualParameter.Iso -> isExposureOffered
            ManualParameter.ShutterSpeed -> isExposureOffered
            ManualParameter.ExposureCompensation -> state.exposure?.isAdjustable() == true
            ManualParameter.WhiteBalance -> capabilities.whiteBalances.size > 1
            ManualParameter.Focus -> capabilities.minimumFocusDistance != null
        }
    }

    private fun value(
        parameter: ManualParameter,
        state: ManualState,
        camera: ManualCamera,
    ): ManualValueUiModel {
        val settings = camera.settings
        val value = when (parameter) {
            ManualParameter.Iso -> settings.iso?.let(ManualValueUiModel::Iso)

            ManualParameter.ShutterSpeed -> {
                settings.exposureTimeNanos?.let(ManualValueUiModel::ShutterSpeed)
            }

            ManualParameter.ExposureCompensation -> {
                state.exposure
                    ?.takeUnless { settings.isManualExposure() }
                    ?.let { exposure ->
                        ManualValueUiModel.ExposureCompensation(
                            exposure.compensationIndex * exposure.compensationStep,
                        )
                    }
            }

            ManualParameter.WhiteBalance -> ManualValueUiModel.Preset(settings.whiteBalance)

            ManualParameter.Focus -> settings.focusDistance?.let { distance ->
                ManualValueUiModel.Focus(
                    percent = (focusFraction(distance, camera) * PERCENT).roundToInt(),
                )
            }
        }

        return value ?: ManualValueUiModel.Auto
    }

    private fun adjustment(
        parameter: ManualParameter,
        state: ManualState,
        camera: ManualCamera,
    ): ManualAdjustmentUiModel {
        val settings = camera.settings

        return when (parameter) {
            ManualParameter.Iso -> {
                val stops = manualStopsMapper.isoStops(
                    requireNotNull(camera.capabilities.isoRange) { "ISO is offered" },
                )
                val current = settings.iso ?: state.metered.iso ?: stops.first()

                ManualAdjustmentUiModel.Slider(
                    index = stops.indices.minBy { abs(stops[it] - current) },
                    count = stops.size,
                    isResetVisible = settings.iso != null,
                )
            }

            ManualParameter.ShutterSpeed -> {
                val stops = manualStopsMapper.exposureTimeStops(
                    requireNotNull(camera.capabilities.exposureTimeRange) { "Time is offered" },
                )
                val current = settings.exposureTimeNanos
                    ?: state.metered.exposureTimeNanos
                    ?: stops.first()

                ManualAdjustmentUiModel.Slider(
                    index = stops.indices.minBy { abs(stops[it] - current) },
                    count = stops.size,
                    isResetVisible = settings.exposureTimeNanos != null,
                )
            }

            ManualParameter.ExposureCompensation -> compensation(state, camera)

            ManualParameter.WhiteBalance -> ManualAdjustmentUiModel.WhiteBalances(
                choices = camera.capabilities.whiteBalances.toImmutableList(),
                selected = settings.whiteBalance,
            )

            ManualParameter.Focus -> {
                val distance = settings.focusDistance ?: state.metered.focusDistance ?: 0f

                ManualAdjustmentUiModel.Slider(
                    index = (focusFraction(distance, camera) * FOCUS_STEPS).roundToInt(),
                    count = FOCUS_STEPS + 1,
                    isResetVisible = settings.focusDistance != null,
                )
            }
        }
    }

    private fun compensation(state: ManualState, camera: ManualCamera): ManualAdjustmentUiModel {
        val exposure = state.exposure

        return when {
            exposure == null || camera.settings.isManualExposure() -> {
                ManualAdjustmentUiModel.CompensationUnavailable
            }
            else -> {
                val range = exposure.compensationRange

                ManualAdjustmentUiModel.Slider(
                    index = exposure.compensationIndex.coerceIn(range) - range.first,
                    count = range.last - range.first + 1,
                    isResetVisible = exposure.isCompensated(),
                )
            }
        }
    }

    private fun focusFraction(distance: Float, camera: ManualCamera): Float {
        val minimumFocusDistance = camera.capabilities.minimumFocusDistance ?: return 0f

        return (distance / minimumFocusDistance).coerceIn(0f, 1f)
    }

    private companion object {
        private const val PERCENT = 100
        private const val FOCUS_STEPS = 40
    }
}
