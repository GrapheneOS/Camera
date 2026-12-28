package app.grapheneos.camera.ui.viewfinder.screen

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.testutil.cameraEntryPoint
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewfinderViewModelShortcutTest : ViewfinderViewModelTestBase() {

    @Test
    fun initialFrontLensInPhotoMode_setsModeAndLensFacing() {
        createViewModel(
            initialMode = CameraMode.PHOTO,
            initialLensFacing = LensFacing.FRONT,
        )

        assertEquals(CameraMode.PHOTO, stateHolder.state.value.mode)
        verify(exactly = 1) { cameraDelegate.setLensFacing(LensFacing.FRONT) }
    }

    @Test
    fun initialVideoModeWithBackLens_setsModeAndLensFacing() {
        createViewModel(
            initialMode = CameraMode.VIDEO,
            initialLensFacing = LensFacing.BACK,
        )

        assertEquals(CameraMode.VIDEO, stateHolder.state.value.mode)
        verify(exactly = 1) { cameraDelegate.setLensFacing(LensFacing.BACK) }
    }

    @Test
    fun videoOnlySession_ignoresInitialModeAndLensFacing() {
        every { modeDelegate.defaultMode } returns CameraMode.VIDEO

        createViewModel(
            entryPoint = cameraEntryPoint(
                isVideoOnlySession = true,
                requiresVideoModeOnly = true,
                showsCameraModeTabs = false,
            ),
            initialMode = CameraMode.PHOTO,
            initialLensFacing = LensFacing.FRONT,
        )

        assertEquals(CameraMode.VIDEO, stateHolder.state.value.mode)
        verify(exactly = 0) { cameraDelegate.setLensFacing(any()) }
    }
}
