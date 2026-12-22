package app.grapheneos.camera.ui.previewoverlays.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.grapheneos.camera.data.camera.repository.CameraAdjustmentRepository
import app.grapheneos.camera.data.settings.repository.SettingsRepository
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.previewoverlays.screen.delegate.ExposureDelegate
import app.grapheneos.camera.ui.previewoverlays.screen.delegate.FocusDelegate
import app.grapheneos.camera.ui.previewoverlays.screen.delegate.LevelDelegate
import app.grapheneos.camera.ui.previewoverlays.screen.delegate.ManualDelegate
import app.grapheneos.camera.ui.previewoverlays.screen.delegate.ZoomDelegate
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.PreviewOverlaysUiStateMapper
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction as Action
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ExposureAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.FocusAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.LifecycleAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ManualAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.PreviewAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.LevelUiState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.PreviewOverlaysUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal interface PreviewOverlaysScreenModel {

    val uiState: StateFlow<PreviewOverlaysUiState>

    val levelUiState: StateFlow<LevelUiState>

    val zoomRatio: StateFlow<Float>

    fun onAction(action: Action)
}

@HiltViewModel
internal class PreviewOverlaysViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    cameraAdjustmentRepository: CameraAdjustmentRepository,
    uiStateMapper: PreviewOverlaysUiStateMapper,
    private val focusDelegate: FocusDelegate,
    private val levelDelegate: LevelDelegate,
    private val zoomDelegate: ZoomDelegate,
    private val exposureDelegate: ExposureDelegate,
    private val manualDelegate: ManualDelegate,
) : ViewModel(),
    PreviewOverlaysScreenModel {

    private val stateHolder = StateHolder(
        initial = PreviewOverlaysState(
            settings = settingsRepository.settings.value,
            cameraAdjustments = cameraAdjustmentRepository.adjustments.value,
        ),
    )

    override val uiState: StateFlow<PreviewOverlaysUiState> = stateHolder.derive(
        isAffected = { previous, current ->
            previous.withPerFrameValuesOf(current) != current
        },
    ) { state ->
        uiStateMapper.map(state)
    }

    override val levelUiState: StateFlow<LevelUiState> = stateHolder.derive { state ->
        uiStateMapper.mapLevel(state)
    }

    override val zoomRatio: StateFlow<Float> = stateHolder.derive { state ->
        uiStateMapper.mapZoomRatio(state)
    }

    private var resumedWork: Job? = null

    init {
        levelDelegate.bind(stateHolder)
        focusDelegate.bind(stateHolder)
        zoomDelegate.bind(stateHolder)
        exposureDelegate.bind(stateHolder)
        manualDelegate.bind(stateHolder)

        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                updatePreview { state -> state.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            cameraAdjustmentRepository.adjustments.collect { adjustments ->
                stateHolder.update { state -> state.copy(cameraAdjustments = adjustments) }
            }
        }
    }

    override fun onAction(action: Action) {
        when (action) {
            is LifecycleAction -> onLifecycleAction(action)
            is PreviewAction -> onPreviewAction(action)
            is FocusAction -> focusDelegate.onAction(action)
            is ZoomAction -> zoomDelegate.onAction(action)
            is ExposureAction -> exposureDelegate.onAction(action)
            is ManualAction -> manualDelegate.onAction(action)
        }
    }

    private fun onLifecycleAction(action: LifecycleAction) {
        when (action) {
            is LifecycleAction.ScreenResumed -> onScreenResumed()
            is LifecycleAction.ScreenPaused -> onScreenPaused()
        }
    }

    private fun onPreviewAction(action: PreviewAction) {
        when (action) {
            is PreviewAction.DisplayRotationChanged -> onRotationChanged(action)
            is PreviewAction.PreviewContentChanged -> onContentChanged(action)
            is PreviewAction.PreviewFlashVisibilityChanged -> onFlashChanged(action)
            is PreviewAction.PreviewCoveredChanged -> onCoveredChanged(action)
        }
    }

    private fun onRotationChanged(action: PreviewAction.DisplayRotationChanged) {
        stateHolder.update { state -> state.copy(displayRotation = action.rotation) }
    }

    private fun onContentChanged(action: PreviewAction.PreviewContentChanged) {
        updatePreview { state -> state.copy(previewContent = action.content) }
    }

    private fun onFlashChanged(action: PreviewAction.PreviewFlashVisibilityChanged) {
        updatePreview { state -> state.copy(isPreviewFlashVisible = action.visible) }
    }

    private fun onCoveredChanged(action: PreviewAction.PreviewCoveredChanged) {
        updatePreview { state -> state.copy(isPreviewCovered = action.isCovered) }
    }

    private fun updatePreview(transform: (PreviewOverlaysState) -> PreviewOverlaysState) {
        stateHolder.update { previous ->
            val current = transform(previous)
            current.copy(
                level = levelDelegate.levelAfterChange(
                    previous = previous,
                    current = current,
                ),
                focus = focusDelegate.focusAfterChange(
                    previous = previous,
                    current = current,
                ),
                zoom = zoomDelegate.zoomAfterChange(
                    previous = previous,
                    current = current,
                ),
                exposure = exposureDelegate.exposureAfterChange(
                    previous = previous,
                    current = current,
                ),
            ).withResolvedControlRequest()
        }
    }

    private fun onScreenResumed() {
        if (resumedWork?.isActive == true) return

        resumedWork = viewModelScope.launch {
            launch { levelDelegate.trackLevel() }
            launch { focusDelegate.trackFocus() }
            launch { zoomDelegate.trackZoom() }
            launch { exposureDelegate.trackExposure() }
            launch { manualDelegate.trackManual() }
        }
    }

    private fun onScreenPaused() {
        resumedWork?.cancel()
        resumedWork = null
        levelDelegate.onScreenPaused()
        focusDelegate.onScreenPaused()
        zoomDelegate.onScreenPaused()
        exposureDelegate.onScreenPaused()
        stateHolder.update { state -> state.copy(isPreviewFlashVisible = false) }
    }
}
