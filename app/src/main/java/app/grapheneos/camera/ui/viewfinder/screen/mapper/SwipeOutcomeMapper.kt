package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeDirection
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeOutcome
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import javax.inject.Inject

interface SwipeOutcomeMapper {

    fun map(
        direction: SwipeDirection,
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): SwipeOutcome?
}

internal class SwipeOutcomeMapperImpl @Inject constructor() : SwipeOutcomeMapper {

    override fun map(
        direction: SwipeDirection,
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): SwipeOutcome? {
        return when (direction) {
            SwipeDirection.UP -> showQrFormats(state)

            SwipeDirection.DOWN -> switchLens(
                state = state,
                interactions = interactions,
            )

            SwipeDirection.LEFT -> selectAdjacentMode(
                state = state,
                interactions = interactions,
                offset = 1,
            )

            SwipeDirection.RIGHT -> selectAdjacentMode(
                state = state,
                interactions = interactions,
                offset = -1,
            )
        }
    }

    private fun showQrFormats(state: ViewfinderState): SwipeOutcome? {
        return when {
            state.isQrMode() && !state.settings.scanAllCodes -> SwipeOutcome.ShowQrFormats
            else -> null
        }
    }

    private fun switchLens(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
    ): SwipeOutcome? {
        return when {
            !interactions.canSwitchLens || state.modeStrip.isSwitchPending -> null
            else -> SwipeOutcome.SwitchLens
        }
    }

    private fun selectAdjacentMode(
        state: ViewfinderState,
        interactions: ViewfinderInteractions,
        offset: Int,
    ): SwipeOutcome? {
        return when {
            state.isSettingsPanelOpen -> null
            !state.showsCameraModeTabs || !interactions.canSwitchMode -> null
            else -> SwipeOutcome.SelectAdjacentMode(offset = offset)
        }
    }
}
