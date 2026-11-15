package app.grapheneos.camera.ui.viewfinder.screen

import app.grapheneos.camera.ui.core.screen.ScreenEvents
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderInteractionsMapper
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class ViewfinderStateHolder(
    initial: ViewfinderState,
    interactionsMapper: ViewfinderInteractionsMapper,
) : StateHolder<ViewfinderState>(initial = initial) {

    private val _effects = ScreenEvents<Effect>()
    val effects: Flow<Effect> = _effects.flow

    private val _navigationEvents = ScreenEvents<NavEvent>()
    val navigationEvents: Flow<NavEvent> = _navigationEvents.flow

    val interactions: StateFlow<ViewfinderInteractions> = derive { state ->
        interactionsMapper.map(state)
    }

    fun postEffect(effect: Effect) {
        _effects.send(effect)
    }

    fun postNavEvent(event: NavEvent) {
        _navigationEvents.send(event)
    }
}
