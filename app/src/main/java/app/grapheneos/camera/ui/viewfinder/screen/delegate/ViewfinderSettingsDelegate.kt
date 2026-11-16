package app.grapheneos.camera.ui.viewfinder.screen.delegate

import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.CameraCapabilities
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.model.VideoQuality
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.repository.SettingsRepository
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

interface ViewfinderSettingsDelegate {

    fun bind(stateHolder: ViewfinderStateHolder)

    suspend fun trackSettings()
    suspend fun trackModeSettings()
    suspend fun trackSettingsPanelAvailability()

    /** Emits after each write of a setting the camera binds with, once the state holds it. */
    fun rebindRequests(): Flow<Unit>

    fun setScanAllCodes(enabled: Boolean)
    fun setIncludeAudio(enabled: Boolean)
    fun selectModeSlot(slot: ModeSlot)

    fun openSettingsPanel(highlight: QuickSetting? = null)
    fun closeSettingsPanel()
    fun onSettingsPanelVisibilityChanged(visible: Boolean)

    fun openCameraSettings(capabilities: CameraCapabilities)
}

internal class ViewfinderSettingsDelegateImpl @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewfinderSettingsDelegate {

    private lateinit var stateHolder: ViewfinderStateHolder

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private val interactions: ViewfinderInteractions
        get() = stateHolder.interactions.value

    private val currentSlot = MutableStateFlow<ModeSlot?>(null)

    override fun bind(stateHolder: ViewfinderStateHolder) {
        this.stateHolder = stateHolder

        stateHolder.update { it.copy(settings = settingsRepository.settings.value) }
    }

    override suspend fun trackSettings() {
        settingsRepository.settings.collect { settings ->
            stateHolder.update { it.copy(settings = settings) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun trackModeSettings() {
        currentSlot
            .filterNotNull()
            .flatMapLatest(settingsRepository::observeModeSettings)
            .collect { modeSettings ->
                stateHolder.update { it.copy(modeSettings = modeSettings) }
            }
    }

    override suspend fun trackSettingsPanelAvailability() {
        combine(
            stateHolder.state,
            stateHolder.interactions,
        ) { state, interactions ->
            state.isSettingsPanelOpen && !interactions.canOpenQuickSettings
        }
            .distinctUntilChanged()
            .collect { isOpenWhileUnavailable ->
                if (isOpenWhileUnavailable) {
                    stateHolder.postNavEvent(NavEvent.CloseSettingsPanel)
                }
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun rebindRequests(): Flow<Unit> {
        val aspectRatioWrites = settingsRepository.settings
            .map { settings -> settings.aspectRatio }
            .distinctUntilChanged()
            .drop(1)
        val videoFormatWrites = currentSlot
            .filterNotNull()
            .flatMapLatest { slot ->
                settingsRepository.observeModeSettings(slot)
                    .map { modeSettings ->
                        modeSettings.videoQuality to modeSettings.videoFrameRate
                    }
                    .distinctUntilChanged()
                    .drop(1)
            }

        return merge(
            aspectRatioWrites,
            videoFormatWrites,
        ).map { reload() }
    }

    override fun setScanAllCodes(enabled: Boolean) {
        update { it.copy(scanAllCodes = enabled) }
    }

    override fun setIncludeAudio(enabled: Boolean) {
        update { it.copy(includeAudio = enabled) }
    }

    override fun selectModeSlot(slot: ModeSlot) {
        currentSlot.value = slot

        stateHolder.update {
            it.copy(
                modeSettings = settingsRepository.modeSettings(slot),
                quickVideoQuality = quickVideoQuality(slot),
            )
        }
    }

    override fun openSettingsPanel(highlight: QuickSetting?) {
        if (!interactions.canOpenQuickSettings) return

        stateHolder.postNavEvent(NavEvent.OpenSettingsPanel(highlight = highlight))
    }

    override fun closeSettingsPanel() {
        if (!state.isSettingsPanelOpen) return

        stateHolder.postNavEvent(NavEvent.CloseSettingsPanel)
    }

    override fun onSettingsPanelVisibilityChanged(visible: Boolean) {
        stateHolder.update { it.copy(isSettingsPanelOpen = visible) }
    }

    override fun openCameraSettings(capabilities: CameraCapabilities) {
        when {
            !interactions.canOpenCameraSettings -> stateHolder.postEffect(
                Effect.ShowMessage(R.string.camera_settings_unavailable_during_recording),
            )

            else -> stateHolder.postNavEvent(NavEvent.OpenCameraSettings(capabilities))
        }
    }

    private fun reload() {
        val slot = currentSlot.value

        stateHolder.update {
            it.copy(
                settings = settingsRepository.settings.value,
                modeSettings = slot?.let(settingsRepository::modeSettings) ?: it.modeSettings,
                quickVideoQuality = slot?.let(::quickVideoQuality) ?: it.quickVideoQuality,
            )
        }
    }

    private fun quickVideoQuality(slot: ModeSlot): VideoQuality {
        return settingsRepository.modeSettings(slot.copy(mode = CameraMode.VIDEO)).videoQuality
    }

    private fun update(transform: (CameraSettings) -> CameraSettings) {
        val settings = settingsRepository.update(transform)

        stateHolder.update { it.copy(settings = settings) }
    }
}
