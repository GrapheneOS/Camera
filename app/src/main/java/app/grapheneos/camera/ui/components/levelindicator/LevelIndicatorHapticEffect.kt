package app.grapheneos.camera.ui.components.levelindicator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
internal fun LevelIndicatorHapticEffect(
    motion: LevelIndicatorMotion,
) {
    fun currentZone(): LevelZone {
        return LevelZone.of(
            mode = motion.mode,
            roll = motion.roll,
            pitch = motion.pitch,
        )
    }

    val currentHapticFeedback = rememberUpdatedState(LocalHapticFeedback.current)

    LaunchedEffect(motion) {
        val tracker = LevelHapticTracker(initialZone = currentZone())

        snapshotFlow { currentZone() }.collect { zone ->
            if (tracker.reachesLevel(zone = zone)) {
                currentHapticFeedback.value.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        }
    }
}
