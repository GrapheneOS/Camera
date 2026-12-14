package app.grapheneos.camera.ui.camerascreen

import android.view.KeyEvent
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction.ZoomKeyEvent
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction.VolumeKeyEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.input.VolumeKey
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CameraScreenKeyHandlerTest {

    private val viewfinderUiState = MutableStateFlow(ViewfinderUiState())
    private val viewfinder = mockk<ViewfinderScreenModel>(relaxed = true) {
        every { uiState } returns viewfinderUiState
    }
    private val previewOverlays = mockk<PreviewOverlaysScreenModel>(relaxed = true)
    private val handler = CameraScreenKeyHandlerImpl(
        viewfinder = viewfinder,
        previewOverlays = previewOverlays,
    )

    @Test
    fun aVolumeKey_goesToCaptureAndZoomOncePerPress() {
        assertTrue(handler.onKeyDown(keyDown(keyCode = KeyEvent.KEYCODE_VOLUME_UP)))
        assertTrue(
            handler.onKeyDown(
                keyDown(
                    keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                    repeatCount = 1,
                ),
            ),
        )

        verify(exactly = 1) { viewfinder.onAction(VolumeKeyEvent.Pressed(VolumeKey.UP)) }
        verify(exactly = 1) { previewOverlays.onAction(ZoomKeyEvent.Pressed(ZoomKey.VOLUME_UP)) }
    }

    @Test
    fun volumeKeys_withTheVolumeSetting_areLeftToTheSystem() {
        viewfinderUiState.value = ViewfinderUiState(handlesVolumeKeys = false)

        assertFalse(handler.onKeyDown(keyDown(keyCode = KeyEvent.KEYCODE_VOLUME_UP)))
        handler.onKeyUp(keyUp(keyCode = KeyEvent.KEYCODE_VOLUME_UP))

        verify(exactly = 0) { viewfinder.onAction(any()) }
    }

    @Test
    fun theEqualsKey_zoomsInOnlyWithCtrl() {
        assertFalse(handler.onKeyDown(keyDown(keyCode = KeyEvent.KEYCODE_EQUALS)))
        assertTrue(
            handler.onKeyDown(
                keyDown(
                    keyCode = KeyEvent.KEYCODE_EQUALS,
                    metaState = KeyEvent.META_CTRL_ON,
                ),
            ),
        )

        verify(exactly = 1) { previewOverlays.onAction(ZoomKeyEvent.Pressed(ZoomKey.ZOOM_IN)) }
    }

    @Test
    fun aShortcutKey_releasedAfterCtrl_stillEndsThePress() {
        handler.onKeyUp(keyUp(keyCode = KeyEvent.KEYCODE_MINUS))

        verify(exactly = 1) { previewOverlays.onAction(ZoomKeyEvent.Released(ZoomKey.ZOOM_OUT)) }
    }

    @Test
    fun aKeyCanceledByLostFocus_isNotAPress() {
        handler.onKeyUp(canceledKeyUp(keyCode = KeyEvent.KEYCODE_VOLUME_UP))
        handler.onKeyUp(canceledKeyUp(keyCode = KeyEvent.KEYCODE_CAMERA))

        verify(exactly = 1) { viewfinder.onAction(VolumeKeyEvent.Canceled(VolumeKey.UP)) }
        verify(exactly = 0) { viewfinder.onAction(CaptureAction.CaptureKeyPressed) }
        verify(exactly = 0) { viewfinder.onAction(ofType<VolumeKeyEvent.Released>()) }
    }

    @Test
    fun aKeyReleasedAfterALongPress_isReleased() {
        handler.onKeyUp(
            canceledKeyUp(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                flags = KeyEvent.FLAG_CANCELED_LONG_PRESS,
            ),
        )

        verify(exactly = 1) { viewfinder.onAction(VolumeKeyEvent.Released(VolumeKey.UP)) }
    }

    private fun keyDown(
        keyCode: Int,
        repeatCount: Int = 0,
        metaState: Int = 0,
    ): KeyEvent {
        return KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, repeatCount, metaState)
    }

    private fun keyUp(keyCode: Int): KeyEvent {
        return KeyEvent(KeyEvent.ACTION_UP, keyCode)
    }

    private fun canceledKeyUp(
        keyCode: Int,
        flags: Int = 0,
    ): KeyEvent {
        return KeyEvent.changeFlags(keyUp(keyCode), KeyEvent.FLAG_CANCELED or flags)
    }
}
