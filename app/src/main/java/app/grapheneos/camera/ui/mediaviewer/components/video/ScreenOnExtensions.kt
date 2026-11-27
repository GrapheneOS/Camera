package app.grapheneos.camera.ui.mediaviewer.components.video

import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn

internal fun Modifier.keepScreenOnWhen(condition: Boolean): Modifier {
    return when {
        condition -> keepScreenOn()
        else -> this
    }
}
