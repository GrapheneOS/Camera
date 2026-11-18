package app.grapheneos.camera.ui.viewfinder.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

// The microphone picks up the vibration motor.
@Composable
internal fun RecordingHaptics(
    isRecording: Boolean,
    content: @Composable () -> Unit,
) {
    val hapticFeedback = when {
        isRecording -> SilentHapticFeedback
        else -> LocalHapticFeedback.current
    }

    CompositionLocalProvider(
        LocalHapticFeedback provides hapticFeedback,
        content = content,
    )
}

private object SilentHapticFeedback : HapticFeedback {

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        // Nothing vibrates while a video records.
    }
}
