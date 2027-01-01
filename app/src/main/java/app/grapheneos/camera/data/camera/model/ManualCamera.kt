package app.grapheneos.camera.data.camera.model

data class ManualCamera(
    val capabilities: ManualCapabilities,
    val settings: ManualSettings = ManualSettings(),
)
