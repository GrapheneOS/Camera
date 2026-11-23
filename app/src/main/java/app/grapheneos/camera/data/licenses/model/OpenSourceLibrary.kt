package app.grapheneos.camera.data.licenses.model

import kotlinx.serialization.Serializable

@Serializable
data class OpenSourceLibrary(
    val name: String,
    val license: String,
    val coordinates: String? = null,
    val url: String? = null,
) {

    // Something copied into the app rather than depended on has no Maven coordinates.
    val id: String
        get() {
            return coordinates ?: name
        }
}
