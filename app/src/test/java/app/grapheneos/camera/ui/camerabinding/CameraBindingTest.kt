package app.grapheneos.camera.ui.camerabinding

import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.PreviewTarget
import app.grapheneos.camera.data.camera.session.CameraSession
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CameraBindingTest {

    private val session = mockk<CameraSession>(relaxed = true)
    private val settings = mockk<CameraBindSettings>()
    private val client = mockk<CameraBinding.Client>(relaxed = true) {
        every { extensionMode } returns ExtensionMode.NIGHT
        every { preferredLensFacing } returns LensFacing.BACK
        every { prepareBind() } returns settings
    }
    private val target = mockk<PreviewTarget>()

    private var lensFacing = LensFacing.BACK
    private var onProviderReady: (() -> Unit)? = null
    private var onProviderUnavailable: (() -> Unit)? = null

    @Before
    fun setUp() {
        every {
            session.initialize(extensionMode = any(), onReady = any(), onUnavailable = any())
        } answers {
            onProviderReady = secondArg()
            onProviderUnavailable = thirdArg()
        }
        every { session.isBound } returns false
        every { session.isActive } returns true
        every { session.lensFacing } answers { lensFacing }
        every { session.lensFacing = any() } answers { lensFacing = firstArg() }
        every {
            session.isLensFacingSupported(lensFacing = any(), extensionMode = any())
        } returns true
        every { session.bind(any()) } returns BindOutcome.BOUND
    }

    @Test
    fun screen_isLentToTheSessionUntilItIsDestroyed() {
        createAttachedBinding().onScreenDestroyed()

        verifyOrder {
            session.setPreviewTarget(target)
            session.setPreviewTarget(null)
        }
    }

    @Test
    fun start_asksTheSessionForAProviderForTheClientsMode() {
        createAttachedBinding().start(forced = true)

        verify(exactly = 1) {
            session.initialize(
                extensionMode = ExtensionMode.NIGHT,
                onReady = any(),
                onUnavailable = any(),
            )
        }
        verify(exactly = 0) { session.bind(any()) }
    }

    @Test
    fun start_withoutAProvider_tellsTheClient() {
        createAttachedBinding().start(forced = true)
        onProviderUnavailable?.invoke()

        verify(exactly = 1) { client.onCameraUnavailable() }
        verify(exactly = 0) { session.bind(any()) }
    }

    @Test
    fun providerReady_bindsAsForcedAsTheStartAsked() {
        every { session.isBound } returns true
        val binding = createAttachedBinding()

        binding.start(forced = false)
        onProviderReady?.invoke()
        verify(exactly = 0) { client.prepareBind() }

        binding.start(forced = true)
        onProviderReady?.invoke()
        verify(exactly = 1) { session.bind(settings) }
    }

    @Test
    fun providerReady_withoutABoundCamera_bindsWithoutBeingForced() {
        createAttachedBinding().start(forced = false)
        onProviderReady?.invoke()

        verify(exactly = 1) { session.bind(settings) }
    }

    @Test
    fun rebind_withoutACameraProvider_bindsNothing() {
        every { session.cameraProvider } returns null

        createAttachedBinding().rebind()

        verify(exactly = 0) { client.prepareBind() }
        verify(exactly = 0) { session.bind(any()) }
    }

    @Test
    fun rebind_withoutAScreen_leavesTheClientAndTheCameraAlone() {
        every { session.isActive } returns false

        createAttachedBinding().rebind()

        verify(exactly = 0) { client.prepareBind() }
        verify(exactly = 0) { session.bind(any()) }
    }

    @Test
    fun rebind_whenTheClientRefuses_leavesTheLensAndTheCamera() {
        every { client.prepareBind() } returns null

        createAttachedBinding().rebind()

        verify(exactly = 0) { session.selectLensFacing(any()) }
        verify(exactly = 0) { session.bind(any()) }
    }

    @Test
    fun rebind_whenThePreferredLensIsUnsupported_takesTheOtherOne() {
        every {
            session.isLensFacingSupported(
                lensFacing = LensFacing.BACK,
                extensionMode = ExtensionMode.NIGHT,
            )
        } returns false

        createAttachedBinding().rebind()

        verify(exactly = 1) { session.selectLensFacing(LensFacing.FRONT) }
        verify(exactly = 1) { client.onLensSelected(LensFacing.FRONT) }
    }

    @Test
    fun rebind_bindsWhatTheClientAsksForAndHandsBackTheOutcome() {
        every { client.preferredLensFacing } returns LensFacing.FRONT
        every { session.bind(settings) } returns BindOutcome.EXTENSION_UNUSABLE

        createAttachedBinding().rebind()

        verifyOrder {
            client.prepareBind()
            session.selectLensFacing(LensFacing.FRONT)
            client.onLensSelected(LensFacing.FRONT)
            session.bind(settings)
            client.onBindOutcome(BindOutcome.EXTENSION_UNUSABLE)
        }
    }

    @Test
    fun switchLens_toASupportedLens_rebindsWithIt() {
        every { client.preferredLensFacing } answers { lensFacing }

        val switched = createAttachedBinding().switchLens()

        assertTrue(switched)
        verify(exactly = 1) { session.selectLensFacing(LensFacing.FRONT) }
        verify(exactly = 1) { session.bind(settings) }
    }

    @Test
    fun switchLens_toAnUnsupportedLens_keepsTheCurrentOne() {
        every {
            session.isLensFacingSupported(
                lensFacing = LensFacing.FRONT,
                extensionMode = ExtensionMode.NIGHT,
            )
        } returns false

        val switched = createAttachedBinding().switchLens()

        assertFalse(switched)
        assertEquals(LensFacing.BACK, lensFacing)
        verify(exactly = 0) { session.bind(any()) }
    }

    @Test
    fun previewRotation_reachesTheSession() {
        createAttachedBinding().setPreviewRotation(DeviceOrientation.DEGREES_90)

        verify(exactly = 1) { session.setPreviewRotation(DeviceOrientation.DEGREES_90) }
    }

    private fun createAttachedBinding(): CameraBinding {
        val binding = CameraBindingFactoryImpl(session = session).create(client)
        binding.onScreenCreated(target)

        return binding
    }
}
