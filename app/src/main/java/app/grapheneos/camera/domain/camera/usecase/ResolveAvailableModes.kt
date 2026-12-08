package app.grapheneos.camera.domain.camera.usecase

import app.grapheneos.camera.data.camera.model.ExtensionKey
import app.grapheneos.camera.data.camera.repository.ExtensionAvailabilityRepository
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.ExtensionMode
import javax.inject.Inject

interface ResolveAvailableModes {

    // Extension verdicts are read straight from the cache because tab refreshes must never pay
    // for a vendor probe on the main thread (see loadTabs); an unprobed mode is left out of the
    // tabs for now, exactly like a transiently-failed probe always was, and comes back on the
    // refresh that follows its probe.
    operator fun invoke(
        allowsQrScanning: Boolean,
        extensionsAvailable: Boolean,
        manualSensorSupported: Boolean,
    ): Set<CameraMode>
}

internal class ResolveAvailableModesImpl @Inject constructor(
    private val extensionAvailabilityRepository: ExtensionAvailabilityRepository,
) : ResolveAvailableModes {

    override fun invoke(
        allowsQrScanning: Boolean,
        extensionsAvailable: Boolean,
        manualSensorSupported: Boolean,
    ): Set<CameraMode> {
        return CameraMode.entries.filter { mode ->
            when (mode) {
                CameraMode.CAMERA, CameraMode.VIDEO -> true
                CameraMode.QR_SCAN -> allowsQrScanning
                CameraMode.MANUAL -> manualSensorSupported
                else -> {
                    val extensionMode = checkNotNull(mode.extensionMode)
                    extensionsAvailable && isUsableOnEitherLens(extensionMode)
                }
            }
        }.toSet()
    }

    private fun isUsableOnEitherLens(extensionMode: ExtensionMode): Boolean {
        return ExtensionKey.onBothLenses(extensionMode).any { key ->
            extensionAvailabilityRepository.verdict(key) == true
        }
    }
}
