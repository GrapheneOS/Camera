package app.grapheneos.camera.ui.viewfinder.screen.model.state

sealed interface QuickVideoPhase {

    data class Held(
        val input: QuickVideoInput,
    ) : QuickVideoPhase

    data object Locked : QuickVideoPhase

    data object Released : QuickVideoPhase
}
