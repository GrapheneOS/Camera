package app.grapheneos.camera.data.camera.model

data class ManualCapabilities(
    val isoRange: IntRange? = null,
    val exposureTimeRange: LongRange? = null,
    val whiteBalances: List<WhiteBalance> = emptyList(),
    val minimumFocusDistance: Float? = null,
)
