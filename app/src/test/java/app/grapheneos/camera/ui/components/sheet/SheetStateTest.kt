package app.grapheneos.camera.ui.components.sheet

import app.grapheneos.camera.ui.components.sheet.model.SheetAnchor
import app.grapheneos.camera.ui.components.sheet.model.SheetLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetStateTest {

    private val state = sheetState(initialAnchor = SheetAnchor.Closed)

    @Test
    fun initialAnchor_isWhereTheSheetRests() {
        assertFalse(state.isShown())
        assertTrue(sheetState(initialAnchor = SheetAnchor.Open).isShown())
    }

    @Test
    fun positions_placeTheSheetBelowTheScreenOpenAndAtTheTop() {
        assertEquals(CLOSED_TOP, state.topAt(position = 0f))
        assertEquals(OPEN_TOP, state.topAt(position = 1f))
        assertEquals(EXPANDED_TOP, state.topAt(position = 2f))
    }

    @Test
    fun height_isHowMuchOfTheSheetShows() {
        assertEquals(0f, state.heightAt(position = 0f))
        assertEquals(CLOSED_TOP - OPEN_TOP, state.heightAt(position = 1f))
        assertEquals(CLOSED_TOP - EXPANDED_TOP, state.heightAt(position = 2f))
    }

    @Test
    fun openingAndExpansion_splitThePosition() {
        assertEquals(0.5f, state.openingAt(position = 0.5f))
        assertEquals(1f, state.openingAt(position = 1.5f))
        assertEquals(0f, state.expansionAt(position = 1f))
        assertEquals(0.5f, state.expansionAt(position = 1.5f))
    }

    @Test
    fun moveTo_anchor_movesTheSheetThere() {
        state.moveTo(SheetAnchor.Expanded)

        assertEquals(2f, state.targetPosition())
    }

    @Test
    fun moveTo_whileDragging_leavesTheFingerInCharge() {
        state.startDrag(position = 0f)
        state.drag(panChange = -OPEN_TRAVEL / 2f)

        state.moveTo(SheetAnchor.Expanded)

        assertEquals(0.5f, state.targetPosition())
    }

    @Test
    fun collapse_leavesAnExpandedSheetOpen() {
        val expanded = sheetState(initialAnchor = SheetAnchor.Expanded)

        expanded.collapse()

        assertEquals(SheetAnchor.Open, expanded.anchor)
    }

    @Test
    fun collapse_leavesAClosedSheetClosed() {
        state.collapse()

        assertEquals(SheetAnchor.Closed, state.anchor)
    }

    @Test
    fun startDrag_ofAMovingSheet_takesItWhereItIs() {
        state.moveTo(SheetAnchor.Open)

        state.startDrag(position = 0.5f)

        assertEquals(0.5f, state.targetPosition())
    }

    @Test
    fun drag_movesTheSheetWithTheFinger() {
        state.startDrag(position = 0f)
        state.drag(panChange = -OPEN_TRAVEL / 2f)

        assertEquals(0.5f, state.targetPosition())
    }

    @Test
    fun drag_ofASheetThatCannotExpand_stopsWhenItIsOpen() {
        val short = sheetState(
            initialAnchor = SheetAnchor.Closed,
            canExpand = false,
        )
        short.startDrag(position = 0f)

        val consumed = short.drag(panChange = -CLOSED_TOP)

        assertEquals(1f, short.targetPosition())
        assertEquals(-OPEN_TRAVEL, consumed)
    }

    @Test
    fun drag_ofASheetThatCanExpand_stopsAtTheTop() {
        state.startDrag(position = 0f)
        state.drag(panChange = -CLOSED_TOP * 2f)

        assertEquals(2f, state.targetPosition())
    }

    @Test
    fun drag_ofAnExpandedSheetThatNoLongerCan_stillGoesBackUp() {
        val expanded = sheetState(
            initialAnchor = SheetAnchor.Expanded,
            canExpand = false,
        )
        expanded.startDrag(position = 2f)

        expanded.drag(panChange = 100f)
        expanded.drag(panChange = -100f)

        assertEquals(2f, expanded.targetPosition())
    }

    @Test
    fun release_afterAFlingUpFromClosed_opens() {
        state.startDrag(position = 0f)
        state.drag(panChange = -10f)

        assertEquals(SheetAnchor.Open, state.release(velocity = -SETTLE_VELOCITY))
        assertEquals(SheetAnchor.Open, state.anchor)
        assertFalse(state.isDragging)
    }

    @Test
    fun release_afterAFlingUpFromOpen_expands() {
        state.moveTo(SheetAnchor.Open)
        state.startDrag(position = 1f)
        state.drag(panChange = -10f)

        assertEquals(SheetAnchor.Expanded, state.release(velocity = -SETTLE_VELOCITY))
    }

    @Test
    fun release_afterAFlingDownFromExpanded_opens() {
        state.moveTo(SheetAnchor.Expanded)
        state.startDrag(position = 2f)
        state.drag(panChange = 10f)

        assertEquals(SheetAnchor.Open, state.release(velocity = SETTLE_VELOCITY))
    }

    @Test
    fun release_afterAFlingDownFromOpen_closes() {
        state.moveTo(SheetAnchor.Open)
        state.startDrag(position = 1f)
        state.drag(panChange = 10f)

        assertEquals(SheetAnchor.Closed, state.release(velocity = SETTLE_VELOCITY))
    }

    @Test
    fun release_withoutAFling_settlesOnTheNearestAnchor() {
        state.startDrag(position = 0f)
        state.drag(panChange = -OPEN_TRAVEL / 4f)

        assertEquals(SheetAnchor.Closed, state.release(velocity = 0f))

        state.startDrag(position = 0f)
        state.drag(panChange = -OPEN_TRAVEL * 3f / 4f)

        assertEquals(SheetAnchor.Open, state.release(velocity = 0f))
    }

    @Test
    fun release_afterAFlingShorterThanTheMinimum_settlesOnTheNearestAnchor() {
        val sheet = sheetState(
            initialAnchor = SheetAnchor.Closed,
            minFlingDistance = 25f,
        )
        sheet.startDrag(position = 0f)
        sheet.drag(panChange = -24f)

        assertEquals(SheetAnchor.Closed, sheet.release(velocity = -SETTLE_VELOCITY))

        sheet.startDrag(position = 0f)
        sheet.drag(panChange = -25f)

        assertEquals(SheetAnchor.Open, sheet.release(velocity = -SETTLE_VELOCITY))
    }

    @Test
    fun release_afterOpeningAndComingBack_closes() {
        state.startDrag(position = 0f)
        state.drag(panChange = -OPEN_TRAVEL / 2f)
        state.drag(panChange = OPEN_TRAVEL / 2f)

        assertEquals(SheetAnchor.Closed, state.release(velocity = -1f))
        assertFalse(state.isShown())
    }

    @Test
    fun cancelDrag_keepsTheSheetWhereItWas() {
        state.moveTo(SheetAnchor.Open)
        state.startDrag(position = 1f)

        state.cancelDrag()

        assertFalse(state.isDragging)
        assertEquals(SheetAnchor.Open, state.anchor)
    }

    private fun sheetState(
        initialAnchor: SheetAnchor,
        canExpand: Boolean = true,
        minFlingDistance: Float = 0f,
    ): SheetState {
        return SheetState(
            settleVelocity = SETTLE_VELOCITY,
            minFlingDistance = minFlingDistance,
            initialAnchor = initialAnchor,
        ).apply {
            updateLayout(
                SheetLayout(
                    closedTop = CLOSED_TOP,
                    openTop = OPEN_TOP,
                    expandedTop = EXPANDED_TOP,
                    canExpand = canExpand,
                ),
            )
        }
    }

    private companion object {
        const val SETTLE_VELOCITY = 300f
        const val CLOSED_TOP = 2000f
        const val OPEN_TOP = 1600f
        const val EXPANDED_TOP = 400f
        const val OPEN_TRAVEL = CLOSED_TOP - OPEN_TOP
    }
}
