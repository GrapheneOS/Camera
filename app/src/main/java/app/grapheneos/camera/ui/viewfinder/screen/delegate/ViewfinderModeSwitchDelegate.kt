package app.grapheneos.camera.ui.viewfinder.screen.delegate

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import javax.inject.Inject

interface ViewfinderModeSwitchDelegate {

    fun bind(stateHolder: ViewfinderStateHolder)

    fun selectAdjacentMode(offset: Int)
    fun selectGroup(group: ModeGroup)
    fun onStripDragged()
    fun onStripTouchCancelled()
    fun onStripReleased(mode: CameraMode)

    fun followCamera()
    fun cancelSwitch()

    fun onPreviewStreaming(streaming: Boolean)
}

internal class ViewfinderModeSwitchDelegateImpl @Inject constructor() :
    ViewfinderModeSwitchDelegate {

    private lateinit var stateHolder: ViewfinderStateHolder

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private val interactions: ViewfinderInteractions
        get() = stateHolder.interactions.value

    override fun bind(stateHolder: ViewfinderStateHolder) {
        this.stateHolder = stateHolder
    }

    override fun selectAdjacentMode(offset: Int) {
        val modes = state.stripModes()
        val index = modes.indexOf(state.modeStripTarget()).takeIf { it >= 0 } ?: return
        val mode = modes.getOrNull(index + offset) ?: return

        onStripReleased(mode)
    }

    override fun selectGroup(group: ModeGroup) {
        if (state.stripGroup() == group) return

        onStripReleased(groupMode(group))
    }

    override fun onStripDragged() {
        stateHolder.update { state ->
            state.copy(modeStrip = state.modeStrip.copy(isDragged = true))
        }
    }

    override fun onStripTouchCancelled() {
        stateHolder.update { state ->
            state.copy(modeStrip = state.modeStrip.copy(isDragged = false))
        }
    }

    override fun onStripReleased(mode: CameraMode) {
        when {
            // The strip is untouchable during a recording but not while its start sound still
            // plays, and rebinding the camera there starts the queued recording on a dead recorder.
            // The touch may already have dragged the strip, so put it back on the camera's mode.
            !interactions.canSwitchMode -> followCamera()
            // Nothing rebinds for the mode the camera is in, and the strip reports no settle on it.
            mode == state.mode -> cancelSwitch()
            else -> headTo(mode)
        }
    }

    override fun followCamera() {
        stateHolder.update { state ->
            state.copy(modeStrip = state.modeStrip.movedTo(pendingMode = null))
        }
    }

    override fun cancelSwitch() {
        stateHolder.update { state ->
            // A frame raised for a switch the strip has just taken back, over a camera that never
            // stopped streaming: nothing is left to rebind and take it down.
            val isLastFrameShown = state.preview.isLastFrameShown && !state.preview.isStreaming

            state.copy(
                modeStrip = state.modeStrip
                    .movedTo(pendingMode = null)
                    .copy(isSwitchPending = false),
                preview = state.preview.copy(isLastFrameShown = isLastFrameShown),
            )
        }
    }

    override fun onPreviewStreaming(streaming: Boolean) {
        stateHolder.update { state ->
            state.copy(
                modeStrip = state.modeStrip.copy(
                    isSwitchPending = state.modeStrip.isSwitchPending && !streaming,
                ),
                preview = state.preview.copy(
                    isStreaming = streaming,
                    isLastFrameShown = !streaming,
                ),
            )
        }
    }

    private fun groupMode(group: ModeGroup): CameraMode {
        val lastPhotoMode = state.lastPhotoMode.takeIf { it in state.session.availableModes }

        return when (group) {
            ModeGroup.PHOTO -> lastPhotoMode ?: CameraMode.CAMERA
            ModeGroup.VIDEO -> CameraMode.VIDEO
        }
    }

    // Blurred while the strip is still gliding, not once the camera has gone: the rebind holds the
    // main thread for half a second, so a frame left to the stream state would only reach the
    // screen after the wait it is there to explain.
    private fun headTo(mode: CameraMode) {
        stateHolder.update { state ->
            state.copy(
                modeStrip = state.modeStrip
                    .movedTo(pendingMode = mode)
                    .copy(isSwitchPending = true),
                preview = state.preview.copy(isLastFrameShown = true),
            )
        }
    }
}
