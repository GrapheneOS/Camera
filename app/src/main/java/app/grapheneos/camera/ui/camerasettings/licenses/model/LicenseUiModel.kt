package app.grapheneos.camera.ui.camerasettings.licenses.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class LicenseUiModel(
    val name: String,
    val text: String,
    val coordinates: String? = null,
    val url: String? = null,
)
