package app.grapheneos.camera.ui.quicksettings.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.grapheneos.camera.BuildConfig
import app.grapheneos.camera.data.camera.mapper.CameraFlashMapper
import app.grapheneos.camera.data.camera.session.CameraSession
import app.grapheneos.camera.data.camera.session.VideoRecordingSession
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.core.model.VideoQuality
import app.grapheneos.camera.data.settings.repository.SettingsRepository
import app.grapheneos.camera.domain.clipboard.model.CopyTextResult
import app.grapheneos.camera.domain.clipboard.usecase.CopyText
import app.grapheneos.camera.domain.core.model.CameraEntryPoint
import app.grapheneos.camera.ui.quicksettings.screen.mapper.QuickSettingsUiStateMapper
import app.grapheneos.camera.ui.quicksettings.screen.model.OptionLimit
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction as Action
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction.RequiresIdleRecorder
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent as NavEvent
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsScreenEffect as Effect
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsState
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

internal interface QuickSettingsScreenModel {

    val uiState: StateFlow<QuickSettingsUiState>

    val effects: Flow<Effect>
    val navigationEvents: Flow<NavEvent>

    fun onAction(action: Action)
}

@HiltViewModel
internal class QuickSettingsViewModel @Inject constructor(
    uiStateMapper: QuickSettingsUiStateMapper,
    private val entryPoint: CameraEntryPoint,
    private val settingsRepository: SettingsRepository,
    private val session: CameraSession,
    private val recordingSession: VideoRecordingSession,
    private val flashMapper: CameraFlashMapper,
    private val copyText: CopyText,
    private val appLabel: AppLabel,
) : ViewModel(),
    QuickSettingsScreenModel {

    private val stateHolder = QuickSettingsStateHolder(
        initial = QuickSettingsState(
            settings = settingsRepository.settings.value,
        ),
    )

    override val uiState: StateFlow<QuickSettingsUiState> = stateHolder.derive { state ->
        uiStateMapper.map(state)
    }

    override val effects: Flow<Effect> = stateHolder.effects

    override val navigationEvents: Flow<NavEvent> = stateHolder.navigationEvents

    private val state: QuickSettingsState
        get() = stateHolder.state.value

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                stateHolder.update {
                    it.copy(settings = settings)
                }
            }
        }

        viewModelScope.launch {
            session.boundCamera.collect { boundCamera ->
                stateHolder.update {
                    it.copy(boundCamera = boundCamera)
                }
            }
        }

        viewModelScope.launch {
            recordingSession.isRecording.collect { isRecording ->
                stateHolder.update {
                    it.copy(isRecording = isRecording)
                }
            }
        }

        viewModelScope.launch {
            recordingSession.isLightEnabled.collect { isLightEnabled ->
                stateHolder.update {
                    it.copy(isRecordingLightEnabled = isLightEnabled)
                }
            }
        }

        viewModelScope.launch { trackModeSettings() }
    }

    override fun onAction(action: Action) {
        when (action) {
            is RequiresIdleRecorder -> onIdleRecorderAction(action)
            is Action.FlashModeSelected -> onFlashModeSelected(action.mode)
            is Action.LimitClicked -> showLimit(action.limit)
            is Action.LimitDismissed -> hideLimit()
        }
    }

    private fun onIdleRecorderAction(action: RequiresIdleRecorder) {
        if (recordingSession.isRecording.value) return

        when (action) {
            is RequiresIdleRecorder.CameraSettingsClicked -> openCameraSettings()
            is RequiresIdleRecorder.CameraSettingsLongClicked -> copyVersion()
            is RequiresIdleRecorder.SelfTimerSelected -> setSelfTimerDuration(action.duration)
            is RequiresIdleRecorder.AspectRatioSelected -> setAspectRatio(action.ratio)
            is RequiresIdleRecorder.VideoQualitySelected -> setVideoQuality(action.quality)
            is RequiresIdleRecorder.VideoFrameRateSelected -> setVideoFrameRate(action.frameRate)
            is RequiresIdleRecorder.AudioToggled -> setIncludeAudio(action.enabled)
        }
    }

    // A video taken from photo mode is lit for itself: the photo's flash stays as it was set.
    private fun onFlashModeSelected(mode: FlashMode) {
        when {
            state.isQuickVideo() -> recordingSession.setLightEnabled(mode != FlashMode.OFF)
            else -> setFlashMode(mode)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun trackModeSettings() {
        stateHolder.state
            .mapNotNull { state -> state.boundCamera?.modeSlot() }
            .distinctUntilChanged()
            .flatMapLatest(settingsRepository::observeModeSettings)
            .collect { modeSettings ->
                stateHolder.update { it.copy(modeSettings = modeSettings) }
            }
    }

    private fun openCameraSettings() {
        stateHolder.postNavEvent(
            NavEvent.OpenCameraSettings(
                entryPoint = entryPoint,
                capabilities = session.capabilities(),
            ),
        )
    }

    private fun copyVersion() {
        val version = "${appLabel.label()} version ${BuildConfig.VERSION_NAME}"

        if (copyText(version) == CopyTextResult.Unconfirmed) {
            stateHolder.send(Effect.TextCopied)
        }
    }

    private fun setAspectRatio(ratio: AspectRatio) {
        settingsRepository.update { it.copy(aspectRatio = ratio) }
    }

    private fun setIncludeAudio(enabled: Boolean) {
        settingsRepository.update { it.copy(includeAudio = enabled) }
    }

    private fun setSelfTimerDuration(duration: Duration) {
        settingsRepository.update { it.copy(selfTimerDuration = duration) }
    }

    private fun setFlashMode(mode: FlashMode) {
        val camera = state.boundCamera ?: return
        val flash = flashMapper.map(
            camera = camera,
            requestedMode = mode,
            frameRate = state.modeSettings.videoFrameRate,
        )
        if (mode != flash.selectedMode) return

        settingsRepository.updateMode(slot = camera.modeSlot()) { it.copy(flashMode = mode) }
    }

    private fun setVideoFrameRate(frameRate: VideoFrameRate) {
        val slot = state.boundCamera?.modeSlot() ?: return

        settingsRepository.updateMode(slot = slot) { it.copy(videoFrameRate = frameRate) }
    }

    private fun showLimit(limit: OptionLimit) {
        stateHolder.update { it.copy(shownLimit = limit) }
    }

    private fun hideLimit() {
        stateHolder.update { it.copy(shownLimit = null) }
    }

    private fun setVideoQuality(quality: VideoQuality) {
        val slot = state.boundCamera?.modeSlot() ?: return

        settingsRepository.updateMode(slot = slot) { it.copy(videoQuality = quality) }
    }
}
