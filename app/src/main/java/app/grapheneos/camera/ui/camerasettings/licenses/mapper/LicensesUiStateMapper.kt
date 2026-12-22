package app.grapheneos.camera.ui.camerasettings.licenses.mapper

import app.grapheneos.camera.ui.camerasettings.licenses.model.LibraryUiModel
import app.grapheneos.camera.ui.camerasettings.licenses.model.LicenseUiModel
import app.grapheneos.camera.ui.camerasettings.licenses.model.LicensesState
import app.grapheneos.camera.ui.camerasettings.licenses.model.LicensesUiState
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList

internal interface LicensesUiStateMapper {
    fun map(state: LicensesState): LicensesUiState
}

internal class LicensesUiStateMapperImpl @Inject constructor() : LicensesUiStateMapper {

    override fun map(state: LicensesState): LicensesUiState {
        val licenses = state.licenses
        val openLibrary = licenses.libraries.find { it.id == state.openLibraryId }

        return LicensesUiState(
            libraries = licenses.libraries
                .map {
                    LibraryUiModel(
                        id = it.id,
                        name = it.name,
                        coordinates = it.coordinates,
                    )
                }
                .toImmutableList(),
            openLicense = openLibrary?.let { library ->
                LicenseUiModel(
                    name = library.name,
                    text = licenses.licenses[library.license].orEmpty(),
                    coordinates = library.coordinates,
                    url = library.url,
                )
            },
        )
    }
}
