package app.grapheneos.camera.ui.camerasettings.licenses.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class LibraryUiModel(
    val id: String,
    val name: String,
    val coordinates: String? = null,
)
