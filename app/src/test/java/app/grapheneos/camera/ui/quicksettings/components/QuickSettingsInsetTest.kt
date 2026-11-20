package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickSettingsInsetTest {

    @Test
    fun inset_putsAnOptionUnderTheControlsCenterWhenThatKeepsTheMinimum() {
        assertEquals(20.dp, insetAround(center = 88.dp))
    }

    @Test
    fun inset_putsAGapUnderTheControlsCenterWhenAnOptionWouldNeedAWiderInset() {
        assertEquals(29.25.dp, insetAround(center = 73.25.dp))
    }

    @Test
    fun inset_linesTheLastOptionUpWithTheControlsEdgeWhenNoAlignedInsetFitsInside() {
        assertEquals(31.75.dp, insetAround(center = 59.75.dp))
    }

    @Test
    fun inset_neverGoesBelowTheMinimum() {
        assertEquals(16.dp, insetAround(center = 36.dp))
        assertEquals(16.dp, insetAround(center = 30.dp))
    }

    @Test
    fun inset_staysWithinTheControlsEdgeAndAlignsWhereverItCan() {
        var center = 28.dp

        while (center <= 200.dp) {
            val control = controlAround(center = center)
            val inset = quickSettingsInset(alignedControl = control)
            val halfPitches = (center - 20.dp - inset) / 24.dp
            val edgeInset = maxOf(control.start, 16.dp)

            assertTrue(inset >= 16.dp && inset <= edgeInset)
            assertTrue(halfPitches % 1f == 0f || inset == edgeInset)
            center += 0.25.dp
        }
    }

    @Test
    fun inset_withoutAControl_isTheMinimum() {
        assertEquals(16.dp, quickSettingsInset(alignedControl = null))
    }

    private fun insetAround(center: Dp): Dp {
        return quickSettingsInset(alignedControl = controlAround(center = center))
    }

    private fun controlAround(center: Dp): ClosedRange<Dp> {
        return center - 28.dp..center + 28.dp
    }
}
