package app.grapheneos.camera.ui.viewfinder.screen

import android.content.res.Configuration
import android.view.Surface
import androidx.camera.view.PreviewView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.updateLayoutParams
import app.grapheneos.camera.data.core.model.AspectRatio

fun PreviewView.applyPreviewRatio(
    aspectRatio: AspectRatio,
    sensorOrientationDegrees: Int,
) {
    val displayRotationDegrees = when (display?.rotation ?: Surface.ROTATION_0) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }

    // Only whether the preview is sideways matters, and that is the same whether the display
    // rotation is added to the sensor orientation (front lens) or subtracted from it (rear lens).
    val rotation = sensorOrientationDegrees + displayRotationDegrees
    val portraitWindow = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    updateLayoutParams<ConstraintLayout.LayoutParams> {
        val ratio = when {
            rotation % 180 == 0 -> "${aspectRatio.width}:${aspectRatio.height}"
            else -> "${aspectRatio.height}:${aspectRatio.width}"
        }
        // The overlay covers any excess height. Constraining both axes in portrait would narrow
        // the preview before the overlay can cover it.
        dimensionRatio = when {
            portraitWindow -> "H,$ratio"
            else -> ratio
        }
        bottomToBottom = when {
            portraitWindow -> ConstraintLayout.LayoutParams.UNSET
            else -> ConstraintLayout.LayoutParams.PARENT_ID
        }
    }
}
