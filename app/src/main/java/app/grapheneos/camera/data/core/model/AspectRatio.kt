package app.grapheneos.camera.data.core.model

enum class AspectRatio(
    val width: Int,
    val height: Int,
) {
    RATIO_4_3(width = 4, height = 3),
    RATIO_16_9(width = 16, height = 9),
}
