package app.grapheneos.camera.ui.previewoverlays.screen.delegate

import app.grapheneos.camera.data.camera.session.ExposureControl
import app.grapheneos.camera.data.camera.session.ManualControl
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapper
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.ManualUiStateMapper
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ManualAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.ManualAdjustmentUiModel
import javax.inject.Inject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal interface ManualDelegate {

    fun bind(stateHolder: StateHolder<PreviewOverlaysState>)

    fun onAction(action: ManualAction)

    suspend fun trackManual()
}

internal class ManualDelegateImpl @Inject constructor(
    private val manualControl: ManualControl,
    private val exposureControl: ExposureControl,
    private val manualStopsMapper: ManualStopsMapper,
    private val manualUiStateMapper: ManualUiStateMapper,
) : ManualDelegate {

    private lateinit var stateHolder: StateHolder<PreviewOverlaysState>

    private val state: PreviewOverlaysState
        get() = stateHolder.state.value

    override fun bind(stateHolder: StateHolder<PreviewOverlaysState>) {
        this.stateHolder = stateHolder
    }

    override fun onAction(action: ManualAction) {
        if (!state.isManualVisible()) return

        when (action) {
            is ManualAction.ToggleClicked -> onToggleClicked()
            is ManualAction.ParameterSelected -> onParameterSelected(action.parameter)
            is ManualAction.SliderPressed -> takeMeteredValues()
            is ManualAction.StopSelected -> onStopSelected(action.index)
            is ManualAction.WhiteBalanceSelected -> {
                manualControl.setWhiteBalance(action.whiteBalance)
            }
            is ManualAction.AutoClicked -> onAutoClicked()
        }
    }

    override suspend fun trackManual() {
        coroutineScope {
            launch {
                manualControl.camera.collect { camera ->
                    stateHolder.update { state ->
                        state.copy(manual = state.manual.copy(camera = camera))
                    }
                }
            }
            exposureControl.exposure.collect { exposure ->
                stateHolder.update { state ->
                    state.copy(manual = state.manual.copy(exposure = exposure))
                }
            }
        }
    }

    private fun onToggleClicked() {
        stateHolder.update { state ->
            state.copy(
                manual = state.manual.copy(
                    isCollapsed = !state.manual.isCollapsed,
                    selected = null,
                ),
            )
        }
    }

    private fun onParameterSelected(parameter: ManualParameter) {
        stateHolder.update { state ->
            val selected = parameter.takeUnless { it == state.manual.selected }

            state.copy(manual = state.manual.copy(selected = selected))
        }
        takeMeteredValues()
    }

    private fun takeMeteredValues() {
        val metered = manualControl.metered()

        stateHolder.update { state ->
            state.copy(manual = state.manual.copy(metered = metered))
        }
    }

    private fun onStopSelected(index: Int) {
        val camera = state.manual.camera
        val model = manualUiStateMapper.map(state.manual)
        val slider = model?.adjustment as? ManualAdjustmentUiModel.Slider
        if (camera == null || slider == null || index !in 0 until slider.count) return

        val capabilities = camera.capabilities
        when (model.selected?.parameter) {
            ManualParameter.Iso -> capabilities.isoRange?.let { range ->
                manualControl.setIso(manualStopsMapper.isoStops(range)[index])
            }

            ManualParameter.ShutterSpeed -> capabilities.exposureTimeRange?.let { range ->
                manualControl.setExposureTime(
                    manualStopsMapper.exposureTimeStops(range)[index],
                )
            }

            ManualParameter.ExposureCompensation -> state.manual.exposure?.let { exposure ->
                exposureControl.setCompensationIndex(exposure.compensationRange.first + index)
            }

            ManualParameter.Focus -> capabilities.minimumFocusDistance?.let { minimum ->
                manualControl.setFocusDistance(minimum * index / (slider.count - 1))
            }

            ManualParameter.WhiteBalance, null -> Unit
        }
    }

    private fun onAutoClicked() {
        val model = manualUiStateMapper.map(state.manual) ?: return

        when (model.selected?.parameter) {
            ManualParameter.Iso,
            ManualParameter.ShutterSpeed,
            -> manualControl.setAutoExposure()

            ManualParameter.ExposureCompensation -> exposureControl.setCompensationIndex(0)
            ManualParameter.Focus -> manualControl.setAutoFocus()
            ManualParameter.WhiteBalance, null -> Unit
        }
    }
}
