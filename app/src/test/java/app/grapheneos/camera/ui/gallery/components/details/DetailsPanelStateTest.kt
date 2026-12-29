package app.grapheneos.camera.ui.gallery.components.details

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import app.grapheneos.camera.ui.components.sheet.model.SheetAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailsPanelStateTest {

    private val state = panelState(isShown = false)

    @Test
    fun initialState_followsWhetherTheDetailsAreShown() {
        assertFalse(state.sheet.isShown())
        assertTrue(panelState(isShown = true).sheet.isShown())
    }

    @Test
    fun beforeLayout_nothingIsLaidOut() {
        val unlaid = DetailsPanelState(
            cornerRadius = CORNER_RADIUS,
            settleVelocity = SETTLE_VELOCITY,
            sidePanelWidth = SIDE_PANEL_WIDTH,
        )

        assertFalse(unlaid.isLaidOut())
        assertTrue(state.isLaidOut())
    }

    @Test
    fun positions_placeThePanelBelowTheScreenUnderTheWindowAndAtTheTop() {
        assertEquals(SCREEN.height, state.sheet.topAt(position = 0f))
        assertEquals(OPEN_TOP, state.sheet.topAt(position = 1f))
        assertEquals(0f, state.sheet.topAt(position = 2f))
    }

    @Test
    fun photoShift_centersThePhotoInTheWindowAndStaysWhileExpanding() {
        val centered = 675f / 2f - SCREEN.height / 2f

        assertEquals(Offset.Zero, state.photoShiftAt(position = 0f))
        assertEquals(Offset(x = 0f, y = centered), state.photoShiftAt(position = 1f))
        assertEquals(Offset(x = 0f, y = centered), state.photoShiftAt(position = 2f))
    }

    @Test
    fun backButton_fadesInWhileOpeningAndOutWhileExpanding() {
        assertEquals(0f, state.backButtonVisibilityAt(position = 0f))
        assertEquals(1f, state.backButtonVisibilityAt(position = 1f))
        assertEquals(0.5f, state.backButtonVisibilityAt(position = 1.5f))
        assertEquals(0f, state.backButtonVisibilityAt(position = 2f))
    }

    @Test
    fun drag_ofContentThatFits_stopsAtTheOpenPanel() {
        state.sheet.startDrag(position = 0f)

        val consumed = state.sheet.drag(panChange = -SCREEN.height)

        assertEquals(1f, state.sheet.targetPosition())
        assertEquals(-OPEN_TRAVEL, consumed)
    }

    @Test
    fun drag_ofContentThatDoesNotFit_expandsToTheTop() {
        state.updateContentHeight(SCREEN.height)
        state.sheet.startDrag(position = 0f)
        state.sheet.drag(panChange = -SCREEN.height * 2f)

        assertEquals(2f, state.sheet.targetPosition())
    }

    @Test
    fun show_whileDragging_leavesTheFingerInCharge() {
        state.sheet.startDrag(position = 0f)
        state.sheet.drag(panChange = -10f)

        val dragged = state.sheet.targetPosition()

        state.show(isShown = false)

        assertEquals(dragged, state.sheet.targetPosition())
    }

    @Test
    fun show_keepsAnExpandedPanelExpandedAndClosesIt() {
        expand()

        state.show(isShown = true)
        assertEquals(SheetAnchor.Expanded, state.sheet.anchor)
        state.show(isShown = false)

        assertEquals(SheetAnchor.Closed, state.sheet.anchor)
    }

    @Test
    fun shorterContent_leavesAnExpandedPanelWhereItIs() {
        expand()

        state.updateContentHeight(0f)

        assertEquals(SheetAnchor.Expanded, state.sheet.anchor)
        assertEquals(2f, state.sheet.targetPosition())
    }

    @Test
    fun inLandscape_thePanelSlidesInFromTheEndAndMovesThePhotoAside() {
        state.updateLayout(LANDSCAPE)

        assertTrue(state.isSidePanel())
        assertEquals(Offset(x = SIDE_PANEL_WIDTH, y = 0f), state.panelOffsetAt(position = 0f))
        assertEquals(Offset.Zero, state.panelOffsetAt(position = 1f))
        assertEquals(Offset(x = -SIDE_PANEL_WIDTH / 2f, y = 0f), state.photoShiftAt(position = 1f))
    }

    @Test
    fun inLandscape_aSwipeUpAsLongAsThePanelIsWide_opensIt() {
        state.updateLayout(LANDSCAPE)
        state.sheet.startDrag(position = 0f)
        state.sheet.drag(panChange = -SIDE_PANEL_WIDTH / 2f)

        assertEquals(0.5f, state.sheet.targetPosition())
    }

    @Test
    fun inLandscape_thePanelNeverExpands() {
        state.updateLayout(LANDSCAPE)
        state.updateContentHeight(LANDSCAPE.height * 2f)
        state.sheet.startDrag(position = 0f)
        state.sheet.drag(panChange = -LANDSCAPE.height)

        assertEquals(1f, state.sheet.targetPosition())
    }

    @Test
    fun rotatingAnExpandedPanel_leavesItOpen() {
        expand()

        state.updateLayout(LANDSCAPE)

        assertEquals(SheetAnchor.Open, state.sheet.anchor)
    }

    @Test
    fun inANarrowLandscapeWindow_thePanelTakesAtMostHalfTheWidth() {
        state.updateLayout(Size(width = 500f, height = 400f))

        assertEquals(250f, state.panelWidth())
    }

    private fun expand() {
        state.updateContentHeight(SCREEN.height)
        state.show(isShown = true)
        state.sheet.startDrag(position = 1f)
        state.sheet.drag(panChange = -SCREEN.height)
        state.sheet.release(velocity = 0f)
    }

    private fun panelState(isShown: Boolean): DetailsPanelState {
        return DetailsPanelState(
            cornerRadius = CORNER_RADIUS,
            settleVelocity = SETTLE_VELOCITY,
            sidePanelWidth = SIDE_PANEL_WIDTH,
            isShown = isShown,
        ).apply {
            updateLayout(SCREEN)
        }
    }

    private companion object {
        const val CORNER_RADIUS = 60f
        const val SETTLE_VELOCITY = 300f
        const val SIDE_PANEL_WIDTH = 600f
        const val OPEN_TOP = 675f - CORNER_RADIUS
        val SCREEN = Size(width = 900f, height = 2000f)
        val LANDSCAPE = Size(width = 2000f, height = 900f)
        val OPEN_TRAVEL = SCREEN.height - OPEN_TOP
    }
}
