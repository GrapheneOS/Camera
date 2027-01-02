package app.grapheneos.camera.data.camera.model

data class ManualSettings(
    val iso: Int? = null,
    val exposureTimeNanos: Long? = null,
    val whiteBalance: WhiteBalance = WhiteBalance.AUTO,
    val focusDistance: Float? = null,
) {
    fun isManualExposure(): Boolean {
        return iso != null && exposureTimeNanos != null
    }
}
