package app.grapheneos.camera.ui.components.sheet

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import app.grapheneos.camera.ui.core.theme.CameraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetHandleTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var scrollState by mutableStateOf(ScrollState(initial = SCROLLED))
    private var enabled by mutableStateOf(true)

    @Test
    fun sheetHandle_clicked_scrollsTheContentToTheTop() {
        setContent()

        handle().performClick()

        composeRule.runOnIdle { assertEquals(0, scrollState.value) }
    }

    @Test
    fun sheetHandle_disabled_ignoresClicks() {
        enabled = false
        setContent()

        handle()
            .assertIsNotEnabled()
            .performClick()

        composeRule.runOnIdle { assertEquals(SCROLLED, scrollState.value) }
    }

    @Test
    fun sheetHandle_overContentAtTheTop_isHiddenFromAccessibility() {
        setContent()
        handle().assert(SemanticsMatcher.keyNotDefined(HIDDEN))

        scrollState = ScrollState(initial = 0)

        handle().assert(SemanticsMatcher.keyIsDefined(HIDDEN))
    }

    private fun setContent() {
        composeRule.setContent {
            CameraTheme {
                SheetHandle(
                    scrollState = scrollState,
                    modifier = Modifier.semantics { contentDescription = DESCRIPTION },
                    enabled = enabled,
                )
            }
        }
    }

    private fun handle(): SemanticsNodeInteraction {
        return composeRule.onNodeWithContentDescription(DESCRIPTION)
    }

    private companion object {
        private const val DESCRIPTION = "Scroll to top"
        private const val SCROLLED = 100
        private val HIDDEN = SemanticsProperties.HideFromAccessibility
    }
}
