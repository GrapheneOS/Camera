package app.grapheneos.camera.ui.viewfinder.navigation

import android.content.Intent
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing

internal const val EXTRA_CAMERA_SHORTCUT = "app.grapheneos.camera.extra.SHORTCUT"

internal enum class CameraShortcut(
    val extraValue: String,
    val mode: CameraMode,
    val lensFacing: LensFacing,
) {
    TAKE_SELFIE(
        extraValue = "take_selfie",
        mode = CameraMode.PHOTO,
        lensFacing = LensFacing.FRONT,
    ),
    RECORD_VIDEO(
        extraValue = "record_video",
        mode = CameraMode.VIDEO,
        lensFacing = LensFacing.BACK,
    ),
}

internal fun cameraShortcutOf(intent: Intent?): CameraShortcut? {
    val extraValue = intent?.getStringExtra(EXTRA_CAMERA_SHORTCUT)

    return CameraShortcut.entries.firstOrNull { it.extraValue == extraValue }
}
