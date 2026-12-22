package app.grapheneos.camera.data.camera.session

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapper
import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.ExtensionKey
import app.grapheneos.camera.data.camera.repository.ExtensionAvailabilityRepository
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject

interface CameraExtensions {

    val isAvailable: Boolean

    /** [manager] is null where [provider] offers no extensions. */
    fun attach(
        provider: ProcessCameraProvider,
        manager: ExtensionsManager?,
    )

    fun forgetVerdicts()

    fun probeUnknown(
        isActive: () -> Boolean,
        onRestart: () -> Unit,
        onSettled: () -> Unit,
    )

    /** The [lensFacing] camera with [extensionMode] on, or null where the mode cannot be used. */
    fun selector(
        lensFacing: LensFacing,
        extensionMode: ExtensionMode,
    ): CameraSelector?

    fun onBindFailure(
        exception: RuntimeException,
        key: ExtensionKey,
    ): BindOutcome
}

internal class CameraExtensionsImpl @Inject constructor(
    private val extensionUsability: ExtensionUsability,
    private val extensionAvailabilityRepository: ExtensionAvailabilityRepository,
    private val cameraXConstantsMapper: CameraXConstantsMapper,
) : CameraExtensions {

    private var attachment: Attachment? = null

    override val isAvailable: Boolean
        get() {
            return attachment != null
        }

    override fun attach(
        provider: ProcessCameraProvider,
        manager: ExtensionsManager?,
    ) {
        attachment = manager?.let {
            Attachment(
                provider = provider,
                manager = it,
            )
        }
    }

    override fun forgetVerdicts() {
        extensionAvailabilityRepository.clear()
    }

    override fun probeUnknown(
        isActive: () -> Boolean,
        onRestart: () -> Unit,
        onSettled: () -> Unit,
    ) {
        val attached = attachment
        if (attached == null) {
            onSettled()
            return
        }

        extensionUsability.probeUnknown(
            provider = attached.provider,
            extensionsManager = attached.manager,
            isActive = isActive,
            onRestart = onRestart,
            onSettled = onSettled,
        )
    }

    override fun selector(
        lensFacing: LensFacing,
        extensionMode: ExtensionMode,
    ): CameraSelector? {
        val attached = attachment ?: return null

        return try {
            usableSelector(
                attached = attached,
                lensFacing = lensFacing,
                extensionMode = extensionMode,
            )
        } catch (exception: IllegalArgumentException) {
            Log.w(TAG, "Extension mode $extensionMode is not available on this camera", exception)
            null
        }
    }

    // A vendor extension can still fail to initialize at bind time even though the pre-flight
    // probe in selector() passed. Recording the failure stops the mode being offered, rather than
    // letting the exception kill the process or -- equally bad -- retrying the same doomed bind
    // on every resume.
    //
    // Only the vendor's known-permanent signatures mean "this mode is unusable here":
    // UnsupportedOperationException (a vendor extender that advertised the mode and then threw
    // from its own init -- Pixels: "Framework size list map not supported in pixel path") and
    // IllegalArgumentException (an extension bind always uses the same fixed pair of use cases,
    // so an invalid configuration is as permanent as any other vendor failure). Anything else is
    // a real bug and is rethrown rather than hidden behind a silent mode switch.
    override fun onBindFailure(
        exception: RuntimeException,
        key: ExtensionKey,
    ): BindOutcome {
        when (exception) {
            is UnsupportedOperationException, is IllegalArgumentException -> {
                val message = "Extension mode ${key.extensionMode} failed to bind; disabling it"
                Log.e(TAG, message, exception)
            }

            else -> throw exception
        }

        extensionAvailabilityRepository.record(key, usable = false)

        return BindOutcome.EXTENSION_UNUSABLE
    }

    private fun usableSelector(
        attached: Attachment,
        lensFacing: LensFacing,
        extensionMode: ExtensionMode,
    ): CameraSelector? {
        val selector = cameraSelectorFor(lensFacing)
        val isUsable = extensionUsability.isUsable(
            provider = attached.provider,
            extensionsManager = attached.manager,
            selector = selector,
            key = ExtensionKey(
                lensFacing = lensFacing,
                extensionMode = extensionMode,
            ),
        )

        return when {
            isUsable -> attached.manager.getExtensionEnabledCameraSelector(
                selector,
                cameraXConstantsMapper.map(extensionMode),
            )

            else -> null
        }
    }

    private class Attachment(
        val provider: ProcessCameraProvider,
        val manager: ExtensionsManager,
    )

    private companion object {
        private const val TAG = "CameraExtensions"
    }
}
