package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraSelector
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapperImpl
import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.ExtensionKey
import app.grapheneos.camera.data.camera.repository.ExtensionAvailabilityRepository
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CameraExtensionsTest {

    private val provider = mockk<ProcessCameraProvider>()
    private val extended = mockk<CameraSelector>()

    private val extensionsManager = mockk<ExtensionsManager> {
        every {
            getExtensionEnabledCameraSelector(cameraSelectorFor(LensFacing.BACK), any())
        } returns extended
    }

    private val extensionUsability = mockk<ExtensionUsability>(relaxed = true)
    private val extensionAvailabilityRepository = mockk<ExtensionAvailabilityRepository>(
        relaxed = true,
    )

    private val extensions = CameraExtensionsImpl(
        extensionUsability = extensionUsability,
        extensionAvailabilityRepository = extensionAvailabilityRepository,
        cameraXConstantsMapper = CameraXConstantsMapperImpl(),
    )

    @Test
    fun selector_beforeAttaching_isNone() {
        assertNull(selector())
    }

    @Test
    fun selector_ofAUsableMode_turnsTheExtensionOn() {
        every { extensionUsability.isUsable(any(), any(), any(), any()) } returns true
        extensions.attach(provider = provider, manager = extensionsManager)

        assertSame(extended, selector())
    }

    @Test
    fun selector_ofAnUnusableMode_isNone() {
        every { extensionUsability.isUsable(any(), any(), any(), any()) } returns false
        extensions.attach(provider = provider, manager = extensionsManager)

        assertNull(selector())
    }

    @Test
    fun selector_thatTheVendorRejects_isNone() {
        every { extensionUsability.isUsable(any(), any(), any(), any()) } returns true
        every {
            extensionsManager.getExtensionEnabledCameraSelector(any(), any())
        } throws IllegalArgumentException("no extension for this camera")
        extensions.attach(provider = provider, manager = extensionsManager)

        assertNull(selector())
    }

    @Test
    fun aProviderWithoutExtensions_leavesNoneAvailable() {
        extensions.attach(provider = provider, manager = extensionsManager)
        extensions.attach(provider = provider, manager = null)

        assertFalse(extensions.isAvailable)
        assertNull(selector())
    }

    @Test
    fun aVendorFailureToBind_disablesTheMode() {
        val outcome = extensions.onBindFailure(
            exception = UnsupportedOperationException("not in pixel path"),
            key = KEY,
        )

        assertEquals(BindOutcome.EXTENSION_UNUSABLE, outcome)
        verify(exactly = 1) {
            extensionAvailabilityRepository.record(key = KEY, usable = false)
        }
    }

    @Test(expected = IllegalStateException::class)
    fun anyOtherFailureToBind_isRethrown() {
        extensions.onBindFailure(exception = IllegalStateException("a bug"), key = KEY)
    }

    private fun selector(): CameraSelector? {
        return extensions.selector(
            lensFacing = KEY.lensFacing,
            extensionMode = KEY.extensionMode,
        )
    }

    private companion object {
        val KEY = ExtensionKey(
            lensFacing = LensFacing.BACK,
            extensionMode = ExtensionMode.NIGHT,
        )
    }
}
