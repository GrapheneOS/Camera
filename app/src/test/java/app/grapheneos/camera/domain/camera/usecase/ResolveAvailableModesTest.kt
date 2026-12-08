package app.grapheneos.camera.domain.camera.usecase

import app.grapheneos.camera.data.camera.model.ExtensionKey
import app.grapheneos.camera.data.camera.repository.ExtensionAvailabilityRepositoryImpl
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ResolveAvailableModesTest {

    private val repository = ExtensionAvailabilityRepositoryImpl()

    @Test
    fun invoke_aColdCache_offersOnlyTheModesThatNeedNoExtension() {
        assertEquals(
            setOf(CameraMode.QR_SCAN, CameraMode.CAMERA, CameraMode.VIDEO),
            availableModes(allowsQrScanning = true, extensionsAvailable = true),
        )
    }

    @Test
    fun invoke_aLockedSession_withholdsQrScanning() {
        val modes = availableModes(allowsQrScanning = false, extensionsAvailable = true)

        assertFalse(CameraMode.QR_SCAN in modes)
        assertTrue(CameraMode.CAMERA in modes)
        assertTrue(CameraMode.VIDEO in modes)
    }

    @Test
    fun invoke_anExtensionUsableOnOneLens_offersThatMode() {
        repository.record(NIGHT_BACK, usable = true)

        assertTrue(
            CameraMode.NIGHT in availableModes(allowsQrScanning = true, extensionsAvailable = true),
        )
    }

    @Test
    fun invoke_anExtensionUnusableOnBothLenses_withholdsThatMode() {
        repository.record(NIGHT_FRONT, usable = false)
        repository.record(NIGHT_BACK, usable = false)

        assertFalse(
            CameraMode.NIGHT in availableModes(allowsQrScanning = true, extensionsAvailable = true),
        )
    }

    @Test
    fun invoke_noExtensionsManagerYet_withholdsEveryExtensionModeDespiteAWarmCache() {
        repository.record(NIGHT_FRONT, usable = true)
        repository.record(NIGHT_BACK, usable = true)

        assertEquals(
            setOf(CameraMode.QR_SCAN, CameraMode.CAMERA, CameraMode.VIDEO),
            availableModes(allowsQrScanning = true, extensionsAvailable = false),
        )
    }

    @Test
    fun invoke_aManualSensor_offersManualMode() {
        val modes = availableModes(
            allowsQrScanning = true,
            extensionsAvailable = true,
            manualSensorSupported = true,
        )

        assertTrue(CameraMode.MANUAL in modes)
    }

    private fun availableModes(
        allowsQrScanning: Boolean,
        extensionsAvailable: Boolean,
        manualSensorSupported: Boolean = false,
    ): Set<CameraMode> {
        val resolveAvailableModes = ResolveAvailableModesImpl(repository)

        return resolveAvailableModes(
            allowsQrScanning = allowsQrScanning,
            extensionsAvailable = extensionsAvailable,
            manualSensorSupported = manualSensorSupported,
        )
    }

    private companion object {
        val NIGHT_FRONT = ExtensionKey(
            lensFacing = LensFacing.FRONT,
            extensionMode = ExtensionMode.NIGHT,
        )

        val NIGHT_BACK = ExtensionKey(
            lensFacing = LensFacing.BACK,
            extensionMode = ExtensionMode.NIGHT,
        )
    }
}
