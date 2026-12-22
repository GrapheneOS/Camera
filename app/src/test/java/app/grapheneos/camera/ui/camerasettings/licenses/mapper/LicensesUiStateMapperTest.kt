package app.grapheneos.camera.ui.camerasettings.licenses.mapper

import app.grapheneos.camera.data.licenses.model.OpenSourceLibrary
import app.grapheneos.camera.data.licenses.model.OpenSourceLicenses
import app.grapheneos.camera.ui.camerasettings.licenses.model.LibraryUiModel
import app.grapheneos.camera.ui.camerasettings.licenses.model.LicenseUiModel
import app.grapheneos.camera.ui.camerasettings.licenses.model.LicensesState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LicensesUiStateMapperTest {

    private val mapper = LicensesUiStateMapperImpl()

    private val licenses = OpenSourceLicenses(
        libraries = listOf(
            OpenSourceLibrary(
                name = "Camera Core",
                license = "Apache-2.0",
                coordinates = "androidx.camera:camera-core:1.6.2",
                url = "https://developer.android.com",
            ),
            OpenSourceLibrary(
                name = "Jakarta Dependency Injection",
                license = "jakarta.inject:jakarta.inject-api",
                coordinates = "jakarta.inject:jakarta.inject-api:2.0.1",
            ),
            OpenSourceLibrary(
                name = "Material Symbols",
                license = "Apache-2.0",
                url = "https://github.com/google/material-design-icons",
            ),
        ),
        licenses = mapOf(
            "Apache-2.0" to "Apache License",
            "jakarta.inject:jakarta.inject-api" to "Apache License\n\nNotices for Jakarta",
        ),
    )

    @Test
    fun libraries_areListedInTheirOrder() {
        val uiState = mapper.map(LicensesState(licenses = licenses))

        assertEquals(
            listOf(
                LibraryUiModel(
                    id = "androidx.camera:camera-core:1.6.2",
                    name = "Camera Core",
                    coordinates = "androidx.camera:camera-core:1.6.2",
                ),
                LibraryUiModel(
                    id = "jakarta.inject:jakarta.inject-api:2.0.1",
                    name = "Jakarta Dependency Injection",
                    coordinates = "jakarta.inject:jakarta.inject-api:2.0.1",
                ),
                LibraryUiModel(
                    id = "Material Symbols",
                    name = "Material Symbols",
                ),
            ),
            uiState.libraries,
        )
        assertNull(uiState.openLicense)
    }

    @Test
    fun openLibrary_showsItsLicenseText() {
        val uiState = mapper.map(
            LicensesState(
                licenses = licenses,
                openLibraryId = "jakarta.inject:jakarta.inject-api:2.0.1",
            ),
        )

        assertEquals(
            LicenseUiModel(
                name = "Jakarta Dependency Injection",
                text = "Apache License\n\nNotices for Jakarta",
                coordinates = "jakarta.inject:jakarta.inject-api:2.0.1",
            ),
            uiState.openLicense,
        )
    }

    @Test
    fun aLibraryWithoutCoordinates_opensByItsName() {
        val uiState = mapper.map(
            LicensesState(
                licenses = licenses,
                openLibraryId = "Material Symbols",
            ),
        )

        assertEquals(
            LicenseUiModel(
                name = "Material Symbols",
                text = "Apache License",
                url = "https://github.com/google/material-design-icons",
            ),
            uiState.openLicense,
        )
    }
}
