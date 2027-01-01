package app.grapheneos.camera.ui.previewoverlays.screen.delegate

import app.grapheneos.camera.data.camera.model.ManualCamera
import app.grapheneos.camera.data.camera.model.ManualCapabilities
import app.grapheneos.camera.data.camera.model.ManualSettings
import app.grapheneos.camera.data.camera.session.ManualControl
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.core.screen.StateHolder
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ManualAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualParameter
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewContentState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ManualDelegateTest {

    private val state = MutableStateFlow(
        PreviewOverlaysState(
            previewContent = PreviewContentState(
                mode = CameraMode.MANUAL,
                isPreviewStreaming = true,
            ),
            manual = ManualState(
                camera = ManualCamera(ManualCapabilities(minimumFocusDistance = 10f)),
            ),
        ),
    )
    private val stateHolder = mockk<StateHolder<PreviewOverlaysState>> {
        every { state } returns this@ManualDelegateTest.state
        every { update(any()) } answers {
            val transform = firstArg<(PreviewOverlaysState) -> PreviewOverlaysState>()
            this@ManualDelegateTest.state.value = transform(this@ManualDelegateTest.state.value)
        }
    }
    private val manualControl = mockk<ManualControl>()
    private val delegate = ManualDelegateImpl(
        manualControl = manualControl,
        exposureControl = mockk(),
        manualStopsMapper = mockk(),
        manualUiStateMapper = mockk(),
    ).apply { bind(stateHolder) }

    @Test
    fun toggleClicked_collapsesAndExpandsWithoutTouchingTheCamera() {
        delegate.onAction(ManualAction.ToggleClicked)
        assertTrue(state.value.manual.isCollapsed)

        delegate.onAction(ManualAction.ToggleClicked)
        assertFalse(state.value.manual.isCollapsed)

        verify(exactly = 0) { manualControl.setAutoExposure() }
    }

    @Test
    fun parameterSelected_twice_closesItsSlider() {
        every { manualControl.metered() } returns ManualSettings()

        delegate.onAction(ManualAction.ParameterSelected(ManualParameter.Focus))
        assertEquals(ManualParameter.Focus, state.value.manual.selected)

        delegate.onAction(ManualAction.ParameterSelected(ManualParameter.Focus))
        assertNull(state.value.manual.selected)
    }

    @Test
    fun actionsDuringTheCaptureFlash_areIgnored() {
        state.value = state.value.copy(isPreviewFlashVisible = true)

        delegate.onAction(ManualAction.ToggleClicked)

        assertFalse(state.value.manual.isCollapsed)
    }

    @Test
    fun toggleClicked_closesTheOpenSlider() {
        every { manualControl.metered() } returns ManualSettings()
        delegate.onAction(ManualAction.ParameterSelected(ManualParameter.Focus))

        delegate.onAction(ManualAction.ToggleClicked)

        assertNull(state.value.manual.selected)
    }
}
