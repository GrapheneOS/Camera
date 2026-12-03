package app.grapheneos.camera.ui.components.zoom

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.core.theme.CameraTheme
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ZoomControlTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableFloatStateOf(1f)
    private var expanded by mutableStateOf(false)
    private var enabled by mutableStateOf(true)
    private var stops by mutableStateOf(listOf(0.5f, 1f, 2f))
    private var touchSlop = 0f
    private var longPressTimeoutMillis = 0L
    private var isPressed = false
    private lateinit var inputModeManager: InputModeManager
    private var expansions = 0
    private var finishes = 0
    private val interactionSource = MutableInteractionSource()
    private val changes = mutableListOf<Float>()
    private val stopClicks = mutableListOf<Float>()

    @Test
    fun zoomControl_presetCountChanges_animateThePillWidth() {
        setContent()
        val node = composeRule.onNodeWithTag(TAG)
        val initialWidth = node.fetchSemanticsNode().boundsInRoot.width
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle { stops = listOf(1f, 2f) }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(64)
        val intermediateWidth = node.fetchSemanticsNode().boundsInRoot.width
        composeRule.mainClock.advanceTimeBy(1000)
        val finalWidth = node.fetchSemanticsNode().boundsInRoot.width

        assertTrue(
            "Width must keep shrinking: $initialWidth > $intermediateWidth > $finalWidth",
            finalWidth < intermediateWidth && intermediateWidth < initialWidth,
        )
        composeRule.onNodeWithContentDescription("1×").assertIsSelected()
    }

    @Test
    fun zoomControl_collapsedStopTapped_reportsTheStop() {
        setContent()

        composeRule.onNodeWithContentDescription("2×").performClick()

        assertEquals(listOf(2f), stopClicks)
        assertEquals(0, expansions)
    }

    @Test
    fun zoomControl_swipedOnTheStops_expandsAndKeepsZoomingWithTheSameTouch() {
        setContent()

        swipe()

        composeRule.runOnIdle {
            assertEquals(1, expansions)
            assertTrue(expanded)
            assertTrue(changes.isNotEmpty())
            assertTrue(changes.zipWithNext().all { (previous, next) -> next > previous })
            assertEquals(1, finishes)
            assertEquals(emptyList<Float>(), stopClicks)
        }
    }

    @Test
    fun zoomControl_longPressedOnTheStops_expandsWithoutSelectingAStop() {
        setContent()

        longPress()
        composeRule.onNodeWithTag(TAG).performTouchInput { up() }

        composeRule.runOnIdle {
            assertEquals(1, expansions)
            assertTrue(expanded)
            assertEquals(emptyList<Float>(), stopClicks)
        }
    }

    @Test
    fun zoomControl_draggedAfterALongPress_keepsZoomingWithTheSameTouch() {
        setContent()

        longPress()
        composeRule.onNodeWithTag(TAG).performTouchInput {
            moveBy(Offset(x = -touchSlop, y = 0f))
            repeat(DRAG_MOVES) {
                moveBy(Offset(x = -SWIPE_TICKS * TICK_SPACING.toPx() / DRAG_MOVES, y = 0f))
            }
            up()
        }

        composeRule.runOnIdle {
            assertEquals(1, expansions)
            assertTrue(changes.isNotEmpty())
            assertEquals(1, finishes)
        }
    }

    @Test
    fun zoomControl_heldAfterExpanding_staysPressedUntilReleased() {
        setContent()

        longPress()
        composeRule.runOnIdle { assertTrue(isPressed) }
        composeRule.onNodeWithTag(TAG).performTouchInput { up() }

        composeRule.runOnIdle { assertFalse(isPressed) }
    }

    @Test
    fun zoomControl_tapped_endsItsPress() {
        setContent()

        composeRule.onNodeWithContentDescription("2×").performClick()

        composeRule.runOnIdle { assertFalse(isPressed) }
    }

    @Test
    fun zoomControl_expanded_isASliderInsteadOfStops() {
        expanded = true
        setContent()

        slider().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1×"))
        composeRule.onNodeWithContentDescription("2×").assertDoesNotExist()
    }

    @Test
    fun zoomControl_expandAction_expandsTheStops() {
        setContent()

        performCustomAction(
            node = composeRule.onNodeWithContentDescription("1×"),
            label = EXPAND_LABEL,
        )

        composeRule.runOnIdle { assertEquals(1, expansions) }
    }

    @Test
    fun zoomControl_stepActions_moveOneTickCollapsedOrExpanded() {
        setContent()

        performCustomAction(
            node = composeRule.onNodeWithContentDescription("1×"),
            label = ZOOM_IN_LABEL,
        )
        composeRule.runOnIdle { expanded = true }
        performCustomAction(
            node = slider(),
            label = ZOOM_OUT_LABEL,
        )

        composeRule.runOnIdle {
            assertEquals(2, changes.size)
            assertEquals(ONE_TICK_ABOVE_1X, changes[0])
            assertEquals(1f, changes[1], ROUND_TRIP_TOLERANCE)
        }
    }

    @Test
    fun zoomControl_expandedRange_countsTicksOfTheBar() {
        expanded = true
        setContent()

        slider().assertRangeInfoEquals(
            ProgressBarRangeInfo(
                current = 5f,
                range = 0f..20f,
                steps = 19,
            ),
        )
        slider().performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
            setProgress(6f)
        }

        composeRule.runOnIdle { assertEquals(ONE_TICK_ABOVE_1X, changes.single()) }
    }

    @Test
    fun zoomControl_arrowKeyOnAStop_expandsAndMovesOneTickWithFocusOnTheBar() {
        setContent()

        pressKeyOnFocusedStop(key = Key.DirectionRight)

        composeRule.runOnIdle {
            assertEquals(1, expansions)
            assertEquals(ONE_TICK_ABOVE_1X, changes.single())
        }
        slider().assertIsFocused()
    }

    @Test
    fun zoomControl_collapsedWithFocusOnTheBar_focusesTheSelectedStop() {
        setContent()
        pressKeyOnFocusedStop(key = Key.DirectionRight)

        composeRule.runOnIdle { expanded = false }

        composeRule.onNode(isSelected()).assertIsFocused()
    }

    @Test
    fun zoomControl_expandedWithoutFocus_leavesFocusAlone() {
        setContent()

        swipe()

        slider().assertIsNotFocused()
    }

    @Test
    fun zoomControl_disabled_ignoresSwipes() {
        enabled = false
        setContent()

        swipe()

        composeRule.runOnIdle {
            assertEquals(0, expansions)
            assertEquals(emptyList<Float>(), changes)
        }
    }

    private fun slider(): SemanticsNodeInteraction {
        return composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
        )
    }

    private fun performCustomAction(
        node: SemanticsNodeInteraction,
        label: String,
    ) {
        node.fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .single { action -> action.label == label }
            .action()
    }

    private fun pressKeyOnFocusedStop(key: Key) {
        val stop = composeRule.onNodeWithContentDescription("1×")

        composeRule.runOnIdle { inputModeManager.requestInputMode(InputMode.Keyboard) }
        stop.requestFocus()
        stop.performKeyInput { pressKey(key) }
    }

    private fun longPress() {
        composeRule.onNodeWithTag(TAG).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(longPressTimeoutMillis + AFTER_LONG_PRESS_MILLIS)
    }

    private fun swipe() {
        composeRule.onNodeWithTag(TAG).performTouchInput {
            val tickSpacing = TICK_SPACING.toPx()

            down(center)
            moveBy(Offset(x = -touchSlop, y = 0f))
            repeat(DRAG_MOVES) {
                moveBy(Offset(x = -SWIPE_TICKS * tickSpacing / DRAG_MOVES, y = 0f))
            }
            up()
        }
    }

    private fun setContent() {
        composeRule.setContent {
            touchSlop = LocalViewConfiguration.current.touchSlop
            longPressTimeoutMillis = LocalViewConfiguration.current.longPressTimeoutMillis
            isPressed = interactionSource.collectIsPressedAsState().value
            inputModeManager = LocalInputModeManager.current
            CameraTheme {
                ZoomControl(
                    value = value,
                    onValueChange = { newValue ->
                        changes += newValue
                        value = newValue
                    },
                    valueRange = 0.5f..8f,
                    stops = stops,
                    valueSuffix = "×",
                    expanded = expanded,
                    onExpand = {
                        expansions += 1
                        expanded = true
                    },
                    onStopClick = { stop -> stopClicks += stop },
                    expandLabel = EXPAND_LABEL,
                    zoomInLabel = ZOOM_IN_LABEL,
                    zoomOutLabel = ZOOM_OUT_LABEL,
                    modifier = Modifier.testTag(TAG),
                    enabled = enabled,
                    onValueChangeFinished = { finishes += 1 },
                    interactionSource = interactionSource,
                )
            }
        }
    }

    private companion object {
        private const val TAG = "zoomControl"
        private const val EXPAND_LABEL = "Adjust zoom"
        private const val ZOOM_IN_LABEL = "Zoom in"
        private const val ZOOM_OUT_LABEL = "Zoom out"
        private const val DRAG_MOVES = 20
        private const val SWIPE_TICKS = 3f
        private const val AFTER_LONG_PRESS_MILLIS = 100L
        private const val ROUND_TRIP_TOLERANCE = 0.0001f
        private const val TICKS_PER_OCTAVE = 5f
        private val TICK_SPACING = 8.dp
        private val ONE_TICK_ABOVE_1X = 2f.pow(1f / TICKS_PER_OCTAVE)
    }
}
