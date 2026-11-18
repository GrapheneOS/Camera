package app.grapheneos.camera.ui.viewfinder.screen

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Color
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureResultUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.PreviewUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.QrUiModel
import app.grapheneos.camera.util.setBlurBitmapCompat

internal class ViewfinderViewRenderer(
    private val activity: MainActivity,
) {

    private var renderedAspectRatio: AspectRatio? = null
    private var renderedSensorOrientationDegrees: Int? = null
    private var renderedKeepScreenOn = false
    private var renderedSelfIlluminating = false
    private var renderedLastFrameVisible: Boolean? = null
    private var renderedStreaming: Boolean? = null
    private var blursLastFrame = true
    private var renderedResultVisible = false
    private var renderedResultImage: Bitmap? = null

    fun render(state: ViewfinderUiState) {
        renderPreview(state)
        renderQr(state.qr)
        renderKeepScreenOn(state.keepScreenOn)
        renderSelfIllumination(state.isSelfIlluminating)
        renderSettingsPanelAvailability(state.isSettingsPanelAvailable)
    }

    private fun renderPreview(state: ViewfinderUiState) {
        val result = state.captureResult

        activity.previewView.visibility = visibleOrInvisible(!result.visible)

        renderBoundPreview(state.preview)
        renderCaptureResult(result)
        renderLastFrame(state.preview)
    }

    private fun renderCaptureResult(result: CaptureResultUiModel) {
        val isNewResult = result.visible &&
            (!renderedResultVisible || result.image !== renderedResultImage)
        renderedResultVisible = result.visible
        renderedResultImage = result.image

        if (!isNewResult) return

        // The captured image covers the preview until the camera streams again, so a retake does
        // not flash the empty preview the unbind leaves behind. It is taken down from there.
        activity.mainOverlay.setImageBitmap(result.image)
        activity.mainOverlay.visibility = View.VISIBLE
    }

    fun reapplyPreviewRatio() {
        val aspectRatio = renderedAspectRatio ?: return
        val sensorOrientationDegrees = renderedSensorOrientationDegrees ?: return

        activity.previewView.applyPreviewRatio(
            aspectRatio = aspectRatio,
            sensorOrientationDegrees = sensorOrientationDegrees,
        )
    }

    fun refreshLastFrame() {
        if (renderedLastFrameVisible == true) {
            showLastFrame()
        }
    }

    private fun renderLastFrame(preview: PreviewUiModel) {
        // A camera that stops streaming under a frame already up puts the still up again, now over
        // the frame held for the bind.
        val isUnchanged = preview.lastFrameVisible == renderedLastFrameVisible &&
            preview.isStreaming == renderedStreaming
        renderedLastFrameVisible = preview.lastFrameVisible
        renderedStreaming = preview.isStreaming
        blursLastFrame = preview.blursLastFrame

        when {
            isUnchanged -> Unit
            preview.lastFrameVisible -> showLastFrame()
            else -> hideLastFrame()
        }
    }

    // The blurred still that stands in for the preview whenever the camera is not streaming.
    private fun showLastFrame() {
        val lastFrame = activity.previewFrames.lastFrame
        if (lastFrame == null || !blursLastFrame) return

        // The still is of the camera being left behind, and the box under it takes the new camera's
        // aspect ratio partway through the switch. Cropping keeps it covering that box; the layout's
        // fitStart, which is there for the captured photo CaptureActivity shows in this same view,
        // would leave a bar down the side of the preview until the new camera streams.
        activity.mainOverlay.scaleType = ImageView.ScaleType.CENTER_CROP
        setBlurBitmapCompat(activity.mainOverlay, lastFrame)
        activity.mainOverlay.visibility = View.VISIBLE
    }

    private fun hideLastFrame() {
        activity.mainOverlay.visibility = View.INVISIBLE
    }

    private fun renderQr(qr: QrUiModel) {
        activity.qrOverlay.visibility = visibleOrInvisible(qr.overlayVisible)
        activity.qrScanToggles.visibility = visibleOrGone(qr.scanTogglesVisible)
    }

    private fun renderKeepScreenOn(keepScreenOn: Boolean) {
        if (keepScreenOn == renderedKeepScreenOn) return
        renderedKeepScreenOn = keepScreenOn

        when {
            keepScreenOn -> activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else -> activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun renderSelfIllumination(selfIlluminating: Boolean) {
        if (selfIlluminating == renderedSelfIlluminating) return
        renderedSelfIlluminating = selfIlluminating

        animateSelfIllumination(selfIlluminating)
        renderScreenBrightness(selfIlluminating)
    }

    private fun animateSelfIllumination(lit: Boolean) {
        val light = activity.getColor(R.color.self_illumination_light)

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SELF_ILLUMINATION_DURATION
            addUpdateListener { animator ->
                val fraction = when {
                    lit -> animator.animatedFraction
                    else -> 1f - animator.animatedFraction
                }
                val background = ColorUtils.blendARGB(Color.BLACK, light, fraction)

                activity.previewView.setBackgroundColor(background)
                activity.rootView.setBackgroundColor(background)
                activity.bottomOverlay.setBackgroundColor(background)
            }
            start()
        }
    }

    private fun renderSettingsPanelAvailability(available: Boolean) {
        activity.gestureHandler.isSettingsPanelAvailable = available
    }

    private fun renderScreenBrightness(lit: Boolean) {
        val attributes = activity.window.attributes
        attributes.screenBrightness = when {
            lit -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        activity.window.attributes = attributes
    }

    private fun renderBoundPreview(preview: PreviewUiModel) {
        val sensorOrientationDegrees = preview.sensorOrientationDegrees ?: return

        activity.previewView.setOnTouchListener(activity.gestureHandler)

        if (preview.aspectRatio != renderedAspectRatio ||
            sensorOrientationDegrees != renderedSensorOrientationDegrees
        ) {
            renderedAspectRatio = preview.aspectRatio
            renderedSensorOrientationDegrees = sensorOrientationDegrees

            activity.previewView.applyPreviewRatio(
                aspectRatio = preview.aspectRatio,
                sensorOrientationDegrees = sensorOrientationDegrees,
            )
        }
    }

    private fun visibleOrInvisible(visible: Boolean): Int {
        return when {
            visible -> View.VISIBLE
            else -> View.INVISIBLE
        }
    }

    private fun visibleOrGone(visible: Boolean): Int {
        return when {
            visible -> View.VISIBLE
            else -> View.GONE
        }
    }

    private companion object {
        private const val SELF_ILLUMINATION_DURATION = 300L
    }
}
