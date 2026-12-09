package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_OFF_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_RESTART_ICON
import app.grapheneos.camera.ui.core.theme.CameraTheme
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class OverlayButtonRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var toggleChecked by mutableStateOf<Boolean?>(true)
    private var clicks = 0
    private val checkedChanges = mutableListOf<Boolean>()

    @Test
    fun theButtonsHaveIndependentActionsAndRoles() {
        setContent()

        composeRule.onNodeWithContentDescription(BUTTON)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()

        assertEquals(1, clicks)
        assertEquals(emptyList<Boolean>(), checkedChanges)

        composeRule.onNodeWithContentDescription(TOGGLE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOn()
            .performClick()

        assertEquals(listOf(false), checkedChanges)
        assertEquals(1, clicks)
    }

    @Test
    fun aRemovedToggle_goesAway() {
        setContent()

        toggleChecked = null

        composeRule.onNodeWithContentDescription(TOGGLE).assertDoesNotExist()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun trailingButtonsOfDifferentWidthsAppearAndLeaveTogether() {
        var showActions by mutableStateOf(false)
        val clickedActions = mutableListOf<String>()

        setActionRowContent(
            showActions = { showActions },
            onActionClick = { clickedActions += it },
        )

        val wideAction = composeRule.onNodeWithTag(WIDE_ACTION)
        val iconAction = composeRule.onNodeWithTag(ICON_ACTION)
        wideAction.assertDoesNotExist()
        iconAction.assertDoesNotExist()

        composeRule.runOnIdle { showActions = true }

        wideAction
            .assertWidthIsEqualTo(80.dp)
            .assertHeightIsEqualTo(48.dp)
            .performClick()
        iconAction
            .assertWidthIsEqualTo(48.dp)
            .assertHeightIsEqualTo(48.dp)
            .performClick()
        val gap = with(composeRule.density) { 3.dp.roundToPx() }.toFloat()
        assertEquals(
            gap,
            iconAction.fetchSemanticsNode().boundsInRoot.left -
                wideAction.fetchSemanticsNode().boundsInRoot.right,
            0f,
        )
        assertEquals(listOf(WIDE_ACTION, ICON_ACTION), clickedActions)

        val row = composeRule.onNodeWithTag(GROUP)
        val pixels = row.captureToImage().toPixelMap()
        val rowBounds = row.fetchSemanticsNode().boundsInRoot
        val middleBounds = wideAction.fetchSemanticsNode().boundsInRoot
        val lastBounds = iconAction.fetchSemanticsNode().boundsInRoot
        val inset = with(composeRule.density) { 5.dp.roundToPx() }
        val top = (middleBounds.top - rowBounds.top).roundToInt() + inset
        val middleStart = (middleBounds.left - rowBounds.left).roundToInt() + inset
        val middleEnd = (middleBounds.right - rowBounds.left).roundToInt() - 1 - inset
        val lastStart = (lastBounds.left - rowBounds.left).roundToInt() + inset
        val lastEnd = (lastBounds.right - rowBounds.left).roundToInt() - 1 - inset
        assertTrue(pixels[middleStart, top] != Color.White)
        assertTrue(pixels[middleEnd, top] != Color.White)
        assertTrue(pixels[lastStart, top] != Color.White)
        assertEquals(Color.White, pixels[lastEnd, top])

        composeRule.runOnIdle { showActions = false }

        wideAction.assertDoesNotExist()
        iconAction.assertDoesNotExist()
    }

    @Test
    fun showingTheToggleAgainDuringExit_keepsTheSettingsButtonInPlace() {
        setContent()

        val button = composeRule.onNodeWithContentDescription(BUTTON)
        val group = composeRule.onNodeWithTag(GROUP)
        val initialBounds = button.fetchSemanticsNode().boundsInRoot
        val expandedWidth = group.fetchSemanticsNode().boundsInRoot.width
        val clock = composeRule.mainClock

        clock.autoAdvance = false
        try {
            composeRule.runOnIdle { toggleChecked = null }
            clock.advanceTimeByFrame()
            composeRule.waitForIdle()
            clock.advanceTimeBy(64)
            composeRule.onNodeWithContentDescription(TOGGLE).assertIsNotEnabled()
            assertEquals(expandedWidth, group.fetchSemanticsNode().boundsInRoot.width, 0f)
            assertEquals(initialBounds, button.fetchSemanticsNode().boundsInRoot)

            composeRule.runOnIdle { toggleChecked = true }
        } finally {
            clock.autoAdvance = true
        }

        composeRule.onNodeWithContentDescription(TOGGLE).assertIsOn()
        assertEquals(initialBounds, button.fetchSemanticsNode().boundsInRoot)
        assertEquals(expandedWidth, group.fetchSemanticsNode().boundsInRoot.width, 0f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theToggle_growsFromTheJoinBeforeShowingTheIcon() {
        assertToggleGrowsFromTheJoin(layoutDirection = LayoutDirection.Ltr)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theToggle_growsFromTheJoinBeforeShowingTheIconInRtl() {
        assertToggleGrowsFromTheJoin(layoutDirection = LayoutDirection.Rtl)

        val button = composeRule.onNodeWithContentDescription(BUTTON).assertWidthIsEqualTo(48.dp)
        val toggle = composeRule.onNodeWithContentDescription(TOGGLE).assertWidthIsEqualTo(48.dp)
        assertTrue(
            toggle.fetchSemanticsNode().boundsInRoot.right <
                button.fetchSemanticsNode().boundsInRoot.left,
        )
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theToggle_keepsItsRoundedEndWhileLeaving() {
        setContent()

        val group = composeRule.onNodeWithTag(GROUP)
        val clock = composeRule.mainClock
        clock.autoAdvance = false
        val closingFrame = try {
            composeRule.runOnIdle { toggleChecked = null }
            clock.advanceTimeByFrame()
            composeRule.waitForIdle()
            clock.advanceTimeBy(64)
            group.captureToImage().toPixelMap()
        } finally {
            clock.autoAdvance = true
        }

        val toggleWidth = with(composeRule.density) { 48.dp.roundToPx() }
        val centerY = closingFrame.height / 2
        val painted = (closingFrame.width - toggleWidth until closingFrame.width).filter { x ->
            closingFrame[x, centerY] != Color.White
        }
        assertTrue("The toggle should still be shrinking", painted.size in 2 until toggleWidth)

        val centerX = (painted.first() + painted.last()) / 2
        val bottom = (centerY until closingFrame.height).last { y ->
            closingFrame[centerX, y] != Color.White
        }
        assertEquals(
            "The bottom corner should stay rounded",
            Color.White,
            closingFrame[painted.last(), bottom],
        )
    }

    private fun assertToggleGrowsFromTheJoin(layoutDirection: LayoutDirection) {
        toggleChecked = null
        setContent(layoutDirection = layoutDirection)

        val group = composeRule.onNodeWithTag(GROUP)
        val clock = composeRule.mainClock
        clock.autoAdvance = false
        val openingFrame = try {
            composeRule.runOnIdle { toggleChecked = true }
            clock.advanceTimeByFrame()
            composeRule.waitForIdle()
            clock.advanceTimeBy(96)
            group.captureToImage().toPixelMap()
        } finally {
            clock.autoAdvance = true
        }
        val openFrame = group.captureToImage().toPixelMap()

        assertEquals(openFrame.width, openingFrame.width)
        assertEquals(openFrame.height, openingFrame.height)
        with(composeRule.density) {
            val toggleSize = 48.dp.roundToPx()
            val toggleColumns = when (layoutDirection) {
                LayoutDirection.Ltr -> openingFrame.width - toggleSize until openingFrame.width
                LayoutDirection.Rtl -> 0 until toggleSize
            }
            val centerY = openingFrame.height / 2
            val painted = toggleColumns.filter { openingFrame[it, centerY] != Color.White }
            assertTrue(
                "The surface should be growing before the icon appears. Width: ${painted.size} px.",
                painted.size in 12.dp.roundToPx() until 36.dp.roundToPx(),
            )

            val innerEdge = when (layoutDirection) {
                LayoutDirection.Ltr -> painted.first()
                LayoutDirection.Rtl -> painted.last()
            }
            val join = when (layoutDirection) {
                LayoutDirection.Ltr -> toggleColumns.first
                LayoutDirection.Rtl -> toggleColumns.last
            }
            assertEquals("The surface should start at the join", join, innerEdge)

            val centerX = (painted.first() + painted.last()) / 2
            val paintedHeight = (0 until openingFrame.height).count { y ->
                openingFrame[centerX, y] != Color.White
            }
            assertTrue("The surface should grow in height too", paintedHeight in 1 until toggleSize)

            val bodyShade = openingFrame[centerX, centerY]
            assertTrue(
                "The icon should stay hidden until the surface can fit it",
                painted.drop(1).dropLast(1).all { openingFrame[it, centerY] == bodyShade },
            )
        }
    }

    private fun setActionRowContent(
        showActions: () -> Boolean,
        onActionClick: (String) -> Unit,
    ) {
        composeRule.setContent {
            CameraTheme {
                OverlayButtonRow(
                    trailingItems = when {
                        showActions() -> listOf(WIDE_ACTION, ICON_ACTION)
                        else -> emptyList()
                    },
                    modifier = Modifier
                        .testTag(GROUP)
                        .background(Color.White),
                    leadingButton = { shape ->
                        OverlayIconButton(
                            onClick = {},
                            icon = PREVIEW_RESTART_ICON,
                            shape = shape,
                        )
                    },
                ) { action, shape, _, isExiting ->
                    when (action) {
                        WIDE_ACTION -> FilledTonalButton(
                            onClick = { onActionClick(action) },
                            modifier = Modifier
                                .testTag(action)
                                .size(
                                    width = 80.dp,
                                    height = 48.dp,
                                ),
                            enabled = !isExiting,
                            shape = shape,
                        ) {
                            Text(text = "Action")
                        }

                        else -> OverlayIconButton(
                            onClick = { onActionClick(action) },
                            icon = PREVIEW_MIC_ICON,
                            modifier = Modifier.testTag(action),
                            enabled = !isExiting,
                            shape = shape,
                        )
                    }
                }
            }
        }
    }

    private fun setContent(layoutDirection: LayoutDirection = LayoutDirection.Ltr) {
        composeRule.setContent {
            CameraTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    val toggle = toggleChecked?.let { checked ->
                        AttachedToggle(
                            checked = checked,
                            icon = PREVIEW_MIC_OFF_ICON,
                            checkedIcon = PREVIEW_MIC_ICON,
                            contentDescription = TOGGLE,
                        )
                    }
                    OverlayButtonRow(
                        trailingItems = listOfNotNull(toggle),
                        modifier = Modifier
                            .testTag(GROUP)
                            .background(Color.White),
                        leadingButton = { shape ->
                            OverlayIconButton(
                                onClick = { clicks += 1 },
                                icon = PREVIEW_RESTART_ICON,
                                modifier = Modifier.semantics { contentDescription = BUTTON },
                                shape = shape,
                            )
                        },
                    ) { item, shape, revealProgress, isExiting ->
                        AttachedOverlayIconToggleButton(
                            toggle = item,
                            shape = shape,
                            revealProgress = revealProgress,
                            isExiting = isExiting,
                            onCheckedChange = { checkedChanges += it },
                        )
                    }
                }
            }
        }
    }

    private companion object {
        private const val GROUP = "Settings and audio"
        private const val BUTTON = "Settings"
        private const val TOGGLE = "Audio"
        private const val WIDE_ACTION = "Wide action"
        private const val ICON_ACTION = "Icon action"
    }
}
