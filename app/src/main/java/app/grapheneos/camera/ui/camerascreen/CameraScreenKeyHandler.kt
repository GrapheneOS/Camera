package app.grapheneos.camera.ui.camerascreen

import android.content.Context
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.FocusAction
import app.grapheneos.camera.ui.previewoverlays.screen.model.PreviewOverlaysAction.ZoomAction.ZoomKeyEvent
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction.VolumeKeyEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.input.VolumeKey

internal interface CameraScreenKeyHandler {

    fun onKeyDown(event: KeyEvent): Boolean

    fun onKeyLongPress(event: KeyEvent): Boolean

    fun onKeyUp(event: KeyEvent)

    fun keyboardShortcuts(context: Context): KeyboardShortcutGroup
}

internal class CameraScreenKeyHandlerImpl(
    private val viewfinder: ViewfinderScreenModel,
    private val previewOverlays: PreviewOverlaysScreenModel,
) : CameraScreenKeyHandler {

    override fun onKeyDown(event: KeyEvent): Boolean {
        val zoomKey = zoomKeyOf(event)

        if (zoomKey == null || !handles(event)) {
            return false
        }

        val volumeKey = volumeKeyOf(event)

        if (event.repeatCount == 0) {
            // Without tracking, the platform never calls onKeyLongPress.
            event.startTracking()
            if (volumeKey != null) {
                viewfinder.onAction(VolumeKeyEvent.Pressed(volumeKey))
            }
            previewOverlays.onAction(ZoomKeyEvent.Pressed(zoomKey))
        }

        return true
    }

    override fun onKeyLongPress(event: KeyEvent): Boolean {
        val zoomKey = zoomKeyOf(event)

        if (zoomKey == null || !handles(event)) {
            return false
        }

        val volumeKey = volumeKeyOf(event)

        if (volumeKey != null) {
            viewfinder.onAction(VolumeKeyEvent.LongPressed(volumeKey))
        }

        previewOverlays.onAction(ZoomKeyEvent.LongPressed(zoomKey))
        return true
    }

    override fun onKeyUp(event: KeyEvent) {
        val zoomKey = zoomKeyOf(event)
        val volumeKey = volumeKeyOf(event)
        // A handled long press also marks the release as canceled, but only losing the window's
        // focus while the key is down cancels the press itself.
        val isFocusLost = event.isCanceled &&
            event.flags and KeyEvent.FLAG_CANCELED_LONG_PRESS == 0

        when {
            isFocusLost -> Unit
            event.keyCode == KeyEvent.KEYCODE_CAMERA -> {
                viewfinder.onAction(CaptureAction.CaptureKeyPressed)
            }
            event.keyCode == KeyEvent.KEYCODE_FOCUS -> {
                previewOverlays.onAction(FocusAction.FocusKeyPressed)
            }
        }
        if (volumeKey != null && handlesVolumeKeys()) {
            viewfinder.onAction(
                when {
                    isFocusLost -> VolumeKeyEvent.Canceled(volumeKey)
                    else -> VolumeKeyEvent.Released(volumeKey)
                },
            )
        }
        // Not checked with handles(event): Ctrl may already be up when the key is released.
        if (zoomKey != null) {
            previewOverlays.onAction(ZoomKeyEvent.Released(zoomKey))
        }
    }

    override fun keyboardShortcuts(context: Context): KeyboardShortcutGroup {
        return KeyboardShortcutGroup(
            context.getString(R.string.zoom_keyboard_shortcuts),
            listOf(
                KeyboardShortcutInfo(
                    context.getString(R.string.zoom_in),
                    KeyEvent.KEYCODE_EQUALS,
                    KeyEvent.META_CTRL_ON,
                ),
                KeyboardShortcutInfo(
                    context.getString(R.string.zoom_out),
                    KeyEvent.KEYCODE_MINUS,
                    KeyEvent.META_CTRL_ON,
                ),
            ),
        )
    }

    private fun handles(event: KeyEvent): Boolean {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> handlesVolumeKeys()
            KeyEvent.KEYCODE_VOLUME_DOWN -> handlesVolumeKeys()

            KeyEvent.KEYCODE_ZOOM_IN -> true
            KeyEvent.KEYCODE_ZOOM_OUT -> true

            else -> event.isCtrlPressed
        }
    }

    private fun handlesVolumeKeys(): Boolean {
        return viewfinder.uiState.value.handlesVolumeKeys
    }

    private fun volumeKeyOf(event: KeyEvent): VolumeKey? {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> VolumeKey.UP
            KeyEvent.KEYCODE_VOLUME_DOWN -> VolumeKey.DOWN
            else -> null
        }
    }

    private fun zoomKeyOf(event: KeyEvent): ZoomKey? {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> ZoomKey.VOLUME_UP
            KeyEvent.KEYCODE_VOLUME_DOWN -> ZoomKey.VOLUME_DOWN

            KeyEvent.KEYCODE_ZOOM_IN -> ZoomKey.ZOOM_IN
            KeyEvent.KEYCODE_EQUALS -> ZoomKey.ZOOM_IN
            KeyEvent.KEYCODE_PLUS -> ZoomKey.ZOOM_IN
            KeyEvent.KEYCODE_NUMPAD_ADD -> ZoomKey.ZOOM_IN

            KeyEvent.KEYCODE_ZOOM_OUT -> ZoomKey.ZOOM_OUT
            KeyEvent.KEYCODE_MINUS -> ZoomKey.ZOOM_OUT
            KeyEvent.KEYCODE_NUMPAD_SUBTRACT -> ZoomKey.ZOOM_OUT

            else -> null
        }
    }
}
