package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor

private val MIN_INSET = 16.dp

internal val LocalQuickSettingsInset = staticCompositionLocalOf { MIN_INSET }

// Puts the control's center under an option or under the gap between two, with an inset between the
// minimum and the control's outer edge; when none fits, the last option lines up with that edge.
internal fun quickSettingsInset(alignedControl: ClosedRange<Dp>?): Dp {
    if (alignedControl == null) return MIN_INSET

    val outerEdge = alignedControl.start
    val center = (alignedControl.start + alignedControl.endInclusive) / 2
    val halfPitch = (QUICK_SETTINGS_OPTION_SIZE + QUICK_SETTINGS_OPTION_SPACING) / 2
    val centeredInset = center - QUICK_SETTINGS_OPTION_SIZE / 2
    val leastAlignedInset = when {
        centeredInset < MIN_INSET -> null
        else -> centeredInset - halfPitch * floor((centeredInset - MIN_INSET) / halfPitch)
    }

    return when {
        leastAlignedInset != null && leastAlignedInset <= outerEdge -> leastAlignedInset
        else -> maxOf(outerEdge, MIN_INSET)
    }
}
