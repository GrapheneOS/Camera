package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import app.grapheneos.camera.ui.components.overlayiconbutton.model.AttachedToggle
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_MIC_OFF_ICON
import app.grapheneos.camera.ui.core.preview.PREVIEW_RESTART_ICON
import app.grapheneos.camera.ui.core.theme.CameraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OverlayIconButtonGroupTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var toggleChecked by mutableStateOf<Boolean?>(true)
    private var clicks = 0
    private val checkedChanges = mutableListOf<Boolean>()

    @Test
    fun theButton_isAButtonThatOnlyClicks() {
        setContent()

        composeRule.onNodeWithContentDescription(BUTTON)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()

        assertEquals(1, clicks)
        assertEquals(emptyList<Boolean>(), checkedChanges)
    }

    @Test
    fun theToggle_isACheckboxThatReportsTheOppositeState() {
        setContent()

        composeRule.onNodeWithContentDescription(TOGGLE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOn()
            .performClick()

        assertEquals(listOf(false), checkedChanges)
        assertEquals(0, clicks)
    }

    @Test
    fun aRemovedToggle_goesAway() {
        setContent()

        toggleChecked = null

        composeRule.onNodeWithContentDescription(TOGGLE).assertDoesNotExist()
    }

    private fun setContent() {
        composeRule.setContent {
            CameraTheme {
                OverlayIconButtonGroup(
                    onClick = { clicks += 1 },
                    icon = PREVIEW_RESTART_ICON,
                    contentDescription = BUTTON,
                    toggle = toggleChecked?.let { checked ->
                        AttachedToggle(
                            checked = checked,
                            icon = PREVIEW_MIC_OFF_ICON,
                            checkedIcon = PREVIEW_MIC_ICON,
                            contentDescription = TOGGLE,
                        )
                    },
                    onToggleCheckedChange = { checkedChanges += it },
                )
            }
        }
    }

    private companion object {
        private const val BUTTON = "Settings"
        private const val TOGGLE = "Audio"
    }
}
