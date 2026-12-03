package app.grapheneos.camera.ui.previewoverlays.screen.delegate

import app.grapheneos.camera.data.accessibility.repository.RecommendedTimeouts
import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.camera.model.CameraZoomEvent
import app.grapheneos.camera.data.camera.session.ZoomControl
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapper
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomDirection
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewControl
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ShutterZoomState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ZoomKeyPress
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ZoomState
import javax.inject.Inject
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal interface ZoomDelegate {

    fun bind(stateHolder: StateHolder<PreviewOverlaysState>)

    fun zoomAfterChange(
        previous: PreviewOverlaysState,
        current: PreviewOverlaysState,
    ): ZoomState

    fun onAction(action: ZoomAction)

    fun onScreenPaused()

    suspend fun trackZoom()
}

internal class ZoomDelegateImpl @Inject constructor(
    private val zoomControl: ZoomControl,
    private val zoomPresetsMapper: ZoomPresetsMapper,
    private val recommendedTimeouts: RecommendedTimeouts,
) : ZoomDelegate {

    private lateinit var stateHolder: StateHolder<PreviewOverlaysState>

    private val state: PreviewOverlaysState
        get() = stateHolder.state.value

    private var lastPresetId = 0L

    override fun bind(stateHolder: StateHolder<PreviewOverlaysState>) {
        this.stateHolder = stateHolder
    }

    override fun zoomAfterChange(
        previous: PreviewOverlaysState,
        current: PreviewOverlaysState,
    ): ZoomState {
        val cameraChanged = previous.previewContent?.mode != current.previewContent?.mode ||
            previous.previewContent?.lensFacing != current.previewContent?.lensFacing
        val isHeld = current.previewContent?.isRecordingHeldOnShutter == true
        val wasHeld = previous.previewContent?.isRecordingHeldOnShutter == true
        val startsShutterZoom = isHeld && (!wasHeld || !previous.isZoomAvailable())

        return when {
            !current.isZoomAvailable() -> current.zoom.idle()

            cameraChanged -> current.zoom.copy(
                pendingPreset = null,
                shutterZoom = null,
            )

            startsShutterZoom -> current.zoom.idle().copy(
                shutterZoom = current.zoom.value?.let { value ->
                    ShutterZoomState(initialRatio = value.zoomRatio)
                },
            )

            !isHeld -> current.zoom.copy(shutterZoom = null)
            else -> current.zoom
        }
    }

    override fun onAction(action: ZoomAction) {
        when (action) {
            is ZoomAction.Expanded -> onExpanded()
            is ZoomAction.RatioChanged -> onRatioChanged(action.ratio)
            is ZoomAction.PresetSelected -> onPresetSelected(action.ratio)
            is ZoomAction.ControlPressChanged -> onControlPressChanged(action.isPressed)
            is ZoomAction.PreviewPinchStarted -> onPreviewPinchStarted()
            is ZoomAction.PreviewPinchScaleChanged -> onPreviewPinchScaleChanged(action.scaleFactor)
            is ZoomAction.PreviewPinchFinished -> onPreviewPinchFinished()
            is ZoomAction.ShutterDragged -> onShutterDragged(action)
            is ZoomAction.ZoomKeyEvent.Pressed -> onKeyPressed(action.key)
            is ZoomAction.ZoomKeyEvent.LongPressed -> onKeyLongPressed(action.key)
            is ZoomAction.ZoomKeyEvent.Released -> onKeyReleased(action.key)
        }
    }

    override fun onScreenPaused() {
        updateZoom { zoom -> zoom.idle() }
    }

    override suspend fun trackZoom() {
        coroutineScope {
            launch { trackCameraZoom() }
            launch { trackControlSelection() }
            launch { trackPresets() }
            launch { trackKeyHold() }
            trackPanel()
        }
    }

    private fun onExpanded() {
        if (!state.isZoomAvailable()) return

        updateZoom(requestsControl = true) { zoom ->
            zoom.copy(
                isExpanded = true,
                interactionId = zoom.interactionId + 1,
            )
        }
    }

    private fun onRatioChanged(ratio: Float) {
        setRatio(
            ratio = ratio,
            expands = false,
        )
    }

    private fun onPresetSelected(ratio: Float) {
        animateRatio(
            ratio = ratio,
            expands = false,
        )
    }

    private fun onControlPressChanged(isPressed: Boolean) {
        if (isPressed == state.zoom.isControlPressed) return
        if (isPressed && !state.isZoomAvailable()) return

        if (isPressed) {
            zoomControl.stopZoomAnimation()
        }

        updateZoom(requestsControl = isPressed) { zoom ->
            zoom.copy(
                isControlPressed = isPressed,
                pendingPreset = when {
                    isPressed -> null
                    else -> zoom.pendingPreset
                },
                interactionId = zoom.interactionId + 1,
            )
        }
    }

    private fun onPreviewPinchStarted() {
        if (!state.isZoomAvailable() || state.isPreviewCovered) return

        zoomControl.stopZoomAnimation()

        updateZoom(requestsControl = true) { zoom ->
            zoom.copy(
                isExpanded = true,
                isPreviewPinching = true,
                pendingPreset = null,
                interactionId = zoom.interactionId + 1,
            )
        }
    }

    private fun onPreviewPinchScaleChanged(scaleFactor: Float) {
        if (!state.zoom.isPreviewPinching || !scaleFactor.isFinite() || scaleFactor <= 0f) return
        val ratio = state.zoom.value?.zoomRatio ?: return

        setRatio(
            ratio = ratio * scaleFactor.pow(PINCH_ZOOM_EXPONENT),
            expands = true,
        )
    }

    private fun onPreviewPinchFinished() {
        updateZoom { zoom -> zoom.copy(isPreviewPinching = false) }
    }

    private fun onShutterDragged(action: ZoomAction.ShutterDragged) {
        val shutterZoom = state.zoom.shutterZoom
        val zoom = state.zoom.value

        if (shutterZoom == null || zoom == null) return

        val moved = shutterZoom.move(
            offset = action.offset,
            upwardTravel = action.upwardTravel,
            downwardTravel = action.downwardTravel,
        )
        val ratio = moved.zoomRatio(zoom)

        updateZoom(requestsControl = true) { current ->
            current.copy(
                value = current.value?.copy(zoomRatio = ratio),
                shutterZoom = moved,
                pendingPreset = null,
                interactionId = current.interactionId + 1,
            )
        }
        setCameraRatio(ratio)
    }

    private fun onKeyPressed(key: ZoomKey) {
        val zoomsWithKey = !key.isVolumeKey ||
            state.settings.volumeKeyAction == VolumeKeyAction.ZOOM
        if (!zoomsWithKey || !state.isZoomAvailable()) return

        updateZoom(requestsControl = true) { zoom ->
            zoom.copy(keyPress = ZoomKeyPress(key = key))
        }
    }

    private fun onKeyLongPressed(key: ZoomKey) {
        if (state.zoom.keyPress?.key != key) return

        updateZoom { zoom ->
            zoom.copy(
                keyPress = ZoomKeyPress(
                    key = key,
                    isHeld = true,
                ),
            )
        }
    }

    private fun onKeyReleased(key: ZoomKey) {
        val press = state.zoom.keyPress
        if (press?.key != key) return

        updateZoom { zoom -> zoom.copy(keyPress = null) }
        if (!press.isHeld) {
            stepToNextStop(key.direction)
        }
    }

    private suspend fun trackControlSelection() {
        stateHolder.state
            .map { state -> state.requestedControl }
            .distinctUntilChanged()
            .collect { control ->
                if (control != PreviewControl.Zoom) {
                    finishPendingPreset()
                    updateZoom { zoom -> zoom.idle() }
                }
            }
    }

    private fun finishPendingPreset() {
        state.zoom.pendingPreset?.let { preset ->
            setCameraRatio(preset.ratio)
        }
    }

    private suspend fun trackCameraZoom() {
        merge(
            zoomControl.events.map { event -> event is CameraZoomEvent.Loaded },
            stateHolder.state
                .map { state -> state.previewContent }
                .distinctUntilChanged { previous, current ->
                    previous?.mode == current?.mode &&
                        previous?.lensFacing == current?.lensFacing
                }
                .map { true },
        ).collect { isNewCamera ->
            if (isSelectedCameraAttached()) {
                refreshZoom(isNewCamera = isNewCamera)
            }
        }
    }

    private suspend fun trackPresets() {
        stateHolder.state
            .map { state ->
                state.zoom.pendingPreset?.takeIf {
                    state.isZoomActive() && isSelectedCameraAttached()
                }
            }
            .distinctUntilChanged()
            .collectLatest { preset ->
                if (preset != null) {
                    try {
                        zoomControl.animateZoomRatio(preset.ratio)
                    } finally {
                        updateZoom { zoom ->
                            when (zoom.pendingPreset) {
                                preset -> zoom.copy(
                                    value = zoomControl.zoom ?: zoom.value,
                                    pendingPreset = null,
                                )
                                else -> zoom
                            }
                        }
                    }
                }
            }
    }

    private suspend fun trackKeyHold() {
        stateHolder.state
            .map { state -> state.zoom.heldKeyDirection() }
            .distinctUntilChanged()
            .collectLatest { direction ->
                if (direction != null) {
                    zoomWhileHeld(direction)
                }
            }
    }

    private suspend fun zoomWhileHeld(direction: ZoomDirection) {
        var ratio = state.zoom.value?.zoomRatio

        while (ratio != null) {
            ratio = stepHeldRatio(
                from = ratio,
                direction = direction,
            )
            delay(KEY_HOLD_STEP_INTERVAL)
        }
    }

    private suspend fun trackPanel() {
        stateHolder.state
            .map { state ->
                state.zoom.takeIf { zoom ->
                    state.isZoomActive() && zoom.isExpanded && !zoom.isBeingAdjusted()
                }
            }
            .distinctUntilChanged()
            .collectLatest { zoom ->
                if (zoom != null) {
                    delay(recommendedTimeouts.forControls(COLLAPSE_DELAY))
                    updateZoom { it.copy(isExpanded = false) }
                }
            }
    }

    private fun refreshZoom(isNewCamera: Boolean) {
        val zoom = zoomControl.zoom ?: return
        val lensFacing = zoomControl.lensFacing ?: return

        stateHolder.update { state ->
            val updated = state.copy(
                zoom = state.zoom.copy(
                    value = zoom,
                    lensFacing = lensFacing,
                    pendingPreset = when {
                        isNewCamera -> null
                        else -> state.zoom.pendingPreset
                    },
                ),
            )
            updated.copy(
                zoom = zoomAfterChange(
                    previous = state,
                    current = updated,
                ),
            )
        }
    }

    private fun setRatio(
        ratio: Float,
        expands: Boolean,
    ) {
        val requested = acceptRatio(ratio) ?: return

        updateZoom(requestsControl = true) { zoom ->
            zoom.copy(
                value = zoom.value?.copy(zoomRatio = requested),
                isExpanded = zoom.isExpanded || expands,
                shutterZoom = zoom.shutterZoom?.restartedAt(requested),
                pendingPreset = null,
                interactionId = zoom.interactionId + 1,
            )
        }
        setCameraRatio(requested)
    }

    // A jump in the zoom would show in the video being recorded.
    private fun setKeyRatio(ratio: Float) {
        when (state.previewContent?.isRecording) {
            true -> animateRatio(
                ratio = ratio,
                expands = true,
            )

            else -> setRatio(
                ratio = ratio,
                expands = true,
            )
        }
    }

    private fun animateRatio(
        ratio: Float,
        expands: Boolean,
    ) {
        val requested = acceptRatio(ratio) ?: return

        zoomControl.stopZoomAnimation()
        rememberForSelectedLens(requested)

        lastPresetId += 1
        updateZoom(requestsControl = true) { zoom ->
            zoom.copy(
                isExpanded = zoom.isExpanded || expands,
                pendingPreset = ZoomState.Preset(
                    ratio = requested,
                    requestId = lastPresetId,
                ),
                interactionId = zoom.interactionId + 1,
            )
        }
    }

    private fun setCameraRatio(ratio: Float) {
        state.previewContent?.lensFacing?.let { selectedLens ->
            zoomControl.setZoomRatio(
                zoomRatio = ratio,
                lensFacing = selectedLens,
            )
        }
    }

    private fun stepToNextStop(direction: ZoomDirection) {
        val zoom = state.zoom.value
        val lensFacing = state.previewContent?.lensFacing
        val stop = when {
            zoom == null || lensFacing == null || !state.isZoomAvailable() -> null
            else -> nextStop(
                zoom = zoom,
                lensFacing = lensFacing,
                direction = direction,
            )
        }

        if (stop != null) {
            setKeyRatio(stop)
        }
    }

    private fun stepHeldRatio(
        from: Float,
        direction: ZoomDirection,
    ): Float? {
        val factor = when (direction) {
            ZoomDirection.IN -> KEY_HOLD_STEP_FACTOR
            ZoomDirection.OUT -> 1f / KEY_HOLD_STEP_FACTOR
        }
        val ratio = acceptRatio(from * factor)?.takeIf { ratio -> ratio != from }

        if (ratio != null) {
            setRatio(
                ratio = ratio,
                expands = true,
            )
        }

        return ratio
    }

    private fun nextStop(
        zoom: CameraZoom,
        lensFacing: LensFacing,
        direction: ZoomDirection,
    ): Float? {
        val presets = zoomPresetsMapper.map(
            zoom = zoom,
            lensFacing = lensFacing,
        )
        val stops = presets + zoom.minZoomRatio + zoom.maxZoomRatio
        val current = targetRatio() ?: zoom.zoomRatio

        return when (direction) {
            ZoomDirection.IN -> stops.filter { stop -> stop > current }.minOrNull()
            ZoomDirection.OUT -> stops.filter { stop -> stop < current }.maxOrNull()
        }
    }

    private fun targetRatio(): Float? {
        return state.zoom.pendingPreset?.ratio ?: state.zoom.value?.zoomRatio
    }

    private fun acceptRatio(ratio: Float): Float? {
        val zoom = state.zoom.value

        return when {
            zoom == null || !state.isZoomAvailable() || !ratio.isFinite() -> null
            else -> ratio.coerceIn(
                minimumValue = zoom.minZoomRatio,
                maximumValue = zoom.maxZoomRatio,
            )
        }
    }

    private fun rememberForSelectedLens(ratio: Float) {
        state.previewContent?.lensFacing?.let { selectedLens ->
            zoomControl.rememberZoomRatio(
                zoomRatio = ratio,
                lensFacing = selectedLens,
            )
        }
    }

    private fun isSelectedCameraAttached(): Boolean {
        return zoomControl.zoom != null &&
            zoomControl.lensFacing == state.previewContent?.lensFacing
    }

    private fun updateZoom(
        requestsControl: Boolean = false,
        transform: (ZoomState) -> ZoomState,
    ) {
        stateHolder.update { state ->
            state.copy(
                requestedControl = when {
                    requestsControl -> PreviewControl.Zoom
                    else -> state.requestedControl
                },
                zoom = transform(state.zoom),
            )
        }
    }

    private companion object {
        private const val PINCH_ZOOM_EXPONENT = 2
        private val KEY_HOLD_STEP_INTERVAL = 16.milliseconds
        private val KEY_HOLD_DOUBLING_TIME = 1.seconds
        private val KEY_HOLD_STEP_FACTOR = 2f.pow(
            (KEY_HOLD_STEP_INTERVAL / KEY_HOLD_DOUBLING_TIME).toFloat(),
        )
        private val COLLAPSE_DELAY = 2.seconds
    }
}
