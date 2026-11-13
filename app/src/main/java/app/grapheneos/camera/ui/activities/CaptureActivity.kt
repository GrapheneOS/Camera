package app.grapheneos.camera.ui.activities

import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.ViewGroup.MarginLayoutParams
import app.grapheneos.camera.util.getParcelableExtra

open class CaptureActivity : MainActivity() {

    override val outputUri: Uri?
        get() {
            return getParcelableExtra(intent, MediaStore.EXTRA_OUTPUT)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Remove the margin so that that the previewView can take some more space
        (previewView.layoutParams as MarginLayoutParams).let {
            it.setMargins(it.leftMargin, it.topMargin, it.rightMargin, 0)
        }

        // Bring the three buttons a bit down in the UI
        (threeButtons.layoutParams as MarginLayoutParams).let {
            it.setMargins(it.leftMargin, it.topMargin, it.rightMargin, 0)
        }
    }
}
