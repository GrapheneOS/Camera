package app.grapheneos.camera.ui.viewfinder.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.util.AttributeSet
import android.view.animation.AlphaAnimation
import android.view.animation.LinearInterpolator
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.widget.AppCompatImageButton
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonKind
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel

class CaptureButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : AppCompatImageButton(context, attrs) {

    private var rendered: CaptureButtonUiModel? = null

    fun render(state: CaptureButtonUiModel) {
        val previous = rendered
        rendered = state

        visibility = when {
            state.visible && state.kind != CaptureButtonKind.Confirm -> VISIBLE
            else -> INVISIBLE
        }

        setBackgroundResource(background(state.kind))

        // The drawable must stay the same one the recording's corner-radius animation is holding
        // on to: replacing it, even with the same resource, would cut that animation short.
        val icon = icon(state.kind)
        if (previous == null || icon != icon(previous.kind)) {
            setImageResource(icon)
        }

        contentDescription = context.getString(description(state.kind))

        if (state.enabled != previous?.enabled) {
            renderEnabled(state.enabled)
        }

        val isRecording = isRecording(state.kind)
        if (previous != null && isRecording != isRecording(previous.kind)) {
            animateCorners(recording = isRecording)
        }
    }

    @DrawableRes
    private fun background(kind: CaptureButtonKind): Int {
        return when (kind) {
            is CaptureButtonKind.Torch -> android.R.color.transparent
            else -> R.drawable.cbutton_bg
        }
    }

    @DrawableRes
    private fun icon(kind: CaptureButtonKind): Int {
        return when (kind) {
            is CaptureButtonKind.Torch -> when {
                kind.isOn -> R.drawable.torch_on_button
                else -> R.drawable.torch_off_button
            }

            is CaptureButtonKind.Video -> R.drawable.recording
            else -> R.drawable.camera_shutter
        }
    }

    @StringRes
    private fun description(kind: CaptureButtonKind): Int {
        return when (kind) {
            is CaptureButtonKind.Torch -> when {
                kind.isOn -> R.string.turn_torch_off
                else -> R.string.turn_torch_on
            }

            is CaptureButtonKind.Video -> when {
                kind.isRecording -> R.string.stop_recording
                else -> R.string.start_recording
            }

            is CaptureButtonKind.SelfTimer -> R.string.cancel_timer
            CaptureButtonKind.Photo, CaptureButtonKind.Confirm -> R.string.capture
        }
    }

    private fun isRecording(kind: CaptureButtonKind): Boolean {
        return kind is CaptureButtonKind.Video && kind.isRecording
    }

    private fun renderEnabled(enabled: Boolean) {
        isEnabled = enabled

        val targetAlpha = when {
            enabled -> ENABLED_ALPHA
            else -> DISABLED_ALPHA
        }
        val animation = AlphaAnimation(alpha, targetAlpha)
        animation.duration = FADE_DURATION
        animation.interpolator = LinearInterpolator()
        animation.fillAfter = true

        startAnimation(animation)
    }

    // If no shape can be dug out, skip the cosmetic animation rather than crash
    private fun animateCorners(recording: Boolean) {
        val shape = findGradientDrawable(drawable) ?: return
        val density = resources.displayMetrics.density
        val corners = when {
            recording -> IDLE_CORNER_DP to RECORDING_CORNER_DP
            else -> RECORDING_CORNER_DP to IDLE_CORNER_DP
        }

        val animator = ValueAnimator.ofFloat(
            corners.first * density,
            corners.second * density,
        )
        animator.setDuration(CORNER_DURATION)
            .addUpdateListener { animation ->
                shape.cornerRadius = animation.animatedValue as Float
            }
        animator.start()
    }

    // Skinned devices wrap the capture button shape in selectors and layer-lists
    private fun findGradientDrawable(drawable: Drawable?): GradientDrawable? {
        return when (drawable) {
            is GradientDrawable -> drawable
            is StateListDrawable -> findGradientDrawable(drawable.current)

            is LayerDrawable -> {
                (0 until drawable.numberOfLayers)
                    .firstNotNullOfOrNull { findGradientDrawable(drawable.getDrawable(it)) }
            }

            else -> null
        }
    }

    private companion object {
        private const val FADE_DURATION = 200L
        private const val ENABLED_ALPHA = 1f
        private const val DISABLED_ALPHA = 0.6f
        private const val CORNER_DURATION = 300L
        private const val IDLE_CORNER_DP = 16f
        private const val RECORDING_CORNER_DP = 8f
    }
}
