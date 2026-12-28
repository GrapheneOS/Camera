package app.grapheneos.camera.ui.quicksettings.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickSettingsSheetStateTest {

    private val closedSheet = sheetState(isShown = false)
    private val openSheet = sheetState(isShown = true)

    @Test
    fun initialState_followsWhetherTheSheetIsShown() {
        assertFalse(closedSheet.isShown)
        assertTrue(closedSheet.isHidden)
        assertEquals(0f, closedSheet.visibleFraction())
        assertEquals(1f, closedSheet.hiddenFraction())
        assertEquals(HEIGHT, closedSheet.offset())
        assertTrue(openSheet.isShown)
        assertFalse(openSheet.isHidden)
        assertEquals(1f, openSheet.visibleFraction())
        assertEquals(0f, openSheet.hiddenFraction())
        assertEquals(0f, openSheet.offset())
    }

    @Test
    fun aHiddenSheet_isOnlyDraggedOpen() {
        closedSheet.drag(10f)

        assertFalse(closedSheet.sheet.isDragging)

        closedSheet.drag(-10f)
        openSheet.drag(10f)

        assertTrue(closedSheet.sheet.isDragging)
        assertTrue(openSheet.sheet.isDragging)
        assertFalse(closedSheet.isHidden)
    }

    @Test
    fun drag_movesTheSheetWithTheFingerWithinItsHeight() {
        closedSheet.drag(-100f)

        assertEquals(0.25f, closedSheet.sheet.targetPosition())

        closedSheet.drag(-500f)

        assertEquals(1f, closedSheet.sheet.targetPosition())
    }

    @Test
    fun drag_beforeLayout_movesNothing() {
        val unlaid = QuickSettingsSheetState(
            settleVelocity = SETTLE_VELOCITY,
            minFlingDistance = MIN_FLING_DISTANCE,
        )

        unlaid.drag(-100f)

        assertEquals(0f, unlaid.sheet.targetPosition())
    }

    @Test
    fun aHeightChangeWhileDragging_leavesTheEdgeUnderTheFinger() {
        closedSheet.drag(-100f)

        closedSheet.updateHeight(height = 2f * HEIGHT)

        assertEquals(0.125f, closedSheet.sheet.targetPosition())
    }

    @Test
    fun slowRelease_settlesOnTheNearerSide() {
        closedSheet.drag(-201f)

        assertTrue(closedSheet.release(velocity = 0f))
        assertFalse(closedSheet.sheet.isDragging)

        openSheet.drag(201f)

        assertFalse(openSheet.release(velocity = 0f))
    }

    @Test
    fun fling_settlesInItsDirectionPastTheMinimumFlingDistance() {
        closedSheet.drag(-MIN_FLING_DISTANCE)

        assertTrue(closedSheet.release(velocity = -SETTLE_VELOCITY))

        openSheet.drag(MIN_FLING_DISTANCE)

        assertFalse(openSheet.release(velocity = SETTLE_VELOCITY))
    }

    @Test
    fun fling_shorterThanTheMinimumFlingDistance_settlesOnTheNearerSide() {
        closedSheet.drag(-10f)

        assertFalse(closedSheet.release(velocity = -SETTLE_VELOCITY))

        openSheet.drag(10f)

        assertTrue(openSheet.release(velocity = SETTLE_VELOCITY))
    }

    @Test
    fun show_duringADrag_leavesItToTheRelease() {
        closedSheet.drag(-10f)
        closedSheet.show(true)

        assertFalse(closedSheet.isShown)
        assertFalse(closedSheet.release(velocity = 0f))

        closedSheet.show(true)

        assertTrue(closedSheet.isShown)
        assertEquals(1f, closedSheet.sheet.targetPosition())
    }

    private fun sheetState(isShown: Boolean): QuickSettingsSheetState {
        return QuickSettingsSheetState(
            settleVelocity = SETTLE_VELOCITY,
            minFlingDistance = MIN_FLING_DISTANCE,
            isShown = isShown,
        ).also { it.updateHeight(height = HEIGHT) }
    }

    private companion object {
        private const val HEIGHT = 400f
        private const val SETTLE_VELOCITY = 125f
        private const val MIN_FLING_DISTANCE = 25f
    }
}
