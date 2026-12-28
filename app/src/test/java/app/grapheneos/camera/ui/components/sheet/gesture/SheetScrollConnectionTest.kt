package app.grapheneos.camera.ui.components.sheet.gesture

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import app.grapheneos.camera.ui.components.sheet.SheetState
import app.grapheneos.camera.ui.components.sheet.model.SheetAnchor
import app.grapheneos.camera.ui.components.sheet.model.SheetLayout
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SheetScrollConnectionTest {

    private val sheetState = SheetState(
        settleVelocity = SETTLE_VELOCITY,
        initialAnchor = SheetAnchor.Open,
    ).apply {
        updateLayout(
            SheetLayout(
                closedTop = 2000f,
                openTop = 1600f,
                expandedTop = 400f,
                canExpand = true,
            ),
        )
    }
    private val settled = mutableListOf<SheetAnchor>()
    private val connection = SheetScrollConnection(
        sheetState = sheetState,
        position = sheetState::targetPosition,
        onDragStopped = { velocity -> settled += sheetState.release(velocity) },
    )

    @Test
    fun scrollUp_expandsTheSheetBeforeItsContentScrolls() {
        val consumed = preScroll(y = -300f)

        assertEquals(Offset(x = 0f, y = -300f), consumed)
        assertEquals(1.25f, sheetState.targetPosition())
    }

    @Test
    fun scrollUp_ofAnExpandedSheet_isLeftToItsContent() {
        sheetState.moveTo(SheetAnchor.Expanded)

        val consumed = preScroll(y = -300f)

        assertEquals(Offset.Zero, consumed)
        assertFalse(sheetState.isDragging)
    }

    @Test
    fun scrollDown_isFirstLeftToTheContent() {
        val consumed = preScroll(y = 100f)

        assertEquals(Offset.Zero, consumed)
        assertFalse(sheetState.isDragging)
    }

    @Test
    fun scrollDown_thatTheContentLeft_movesTheSheet() {
        val consumed = postScroll(y = 100f)

        assertEquals(Offset(x = 0f, y = 100f), consumed)
        assertEquals(0.75f, sheetState.targetPosition())
    }

    @Test
    fun scrollOfAFling_leavesTheSheetAlone() {
        val consumed = connection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(x = 0f, y = 100f),
            source = NestedScrollSource.SideEffect,
        )

        assertEquals(Offset.Zero, consumed)
        assertFalse(sheetState.isDragging)
    }

    @Test
    fun drag_ofAMovingSheet_startsWhereItIs() {
        val movingConnection = SheetScrollConnection(
            sheetState = sheetState,
            position = { 0.5f },
            onDragStopped = {},
        )

        movingConnection.onPreScroll(
            available = Offset(x = 0f, y = -100f),
            source = NestedScrollSource.UserInput,
        )

        assertEquals(0.75f, sheetState.targetPosition())
    }

    @Test
    fun fling_ofADraggedSheet_settlesItAndTakesTheVelocity() {
        runTest {
            postScroll(y = 100f)

            val consumed = connection.onPreFling(FLING_DOWN)

            assertEquals(FLING_DOWN, consumed)
            assertEquals(listOf(SheetAnchor.Closed), settled)
        }
    }

    @Test
    fun fling_ofTheContentAlone_isLeftToIt() {
        runTest {
            val consumed = connection.onPreFling(FLING_DOWN)

            assertEquals(Velocity.Zero, consumed)
            assertEquals(emptyList<SheetAnchor>(), settled)
        }
    }

    private fun preScroll(y: Float): Offset {
        return connection.onPreScroll(
            available = Offset(x = 0f, y = y),
            source = NestedScrollSource.UserInput,
        )
    }

    private fun postScroll(y: Float): Offset {
        return connection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(x = 0f, y = y),
            source = NestedScrollSource.UserInput,
        )
    }

    private companion object {
        const val SETTLE_VELOCITY = 300f

        val FLING_DOWN = Velocity(x = 0f, y = SETTLE_VELOCITY)
    }
}
