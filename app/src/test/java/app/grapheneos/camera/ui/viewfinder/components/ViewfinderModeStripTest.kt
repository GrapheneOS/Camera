package app.grapheneos.camera.ui.viewfinder.components

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.core.theme.CameraTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderModeStripTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var modeTabs by mutableStateOf(MODE_TABS)
    private val actions = mutableListOf<ViewfinderAction>()

    @Test
    fun tappingAnotherMode_reportsTheReleaseAndThenTheSettle() {
        setContent()

        composeRule.onNodeWithText(label(R.string.video)).performClick()

        composeRule.runOnIdle {
            assertEquals(
                listOf(
                    CameraAction.ModeStrip.Released(CameraMode.VIDEO),
                    CameraAction.ModeStrip.Settled(CameraMode.VIDEO),
                ),
                actions,
            )
        }
    }

    @Test
    fun aTargetSetOffTheStrip_glidesThereAndReportsTheSettle() {
        setContent()

        modeTabs = MODE_TABS.copy(
            targetMode = CameraMode.VIDEO,
            selectionId = 1,
        )

        composeRule.runOnIdle {
            assertEquals(CameraAction.ModeStrip.Settled(CameraMode.VIDEO), actions.last())
        }
    }

    @Test
    fun aSwitchTakenBackMidGlide_bringsTheStripBackWithoutASettle() {
        setContent()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText(label(R.string.video)).performClick()
        modeTabs = MODE_TABS.copy(selectionId = 1)
        composeRule.mainClock.autoAdvance = true

        composeRule.runOnIdle {
            assertEquals(
                listOf(
                    CameraAction.ModeStrip.Released(CameraMode.VIDEO),
                    CameraAction.ModeStrip.Released(CameraMode.CAMERA),
                ),
                actions,
            )
        }
    }

    @Test
    fun aTargetTheModesNoLongerHave_isReportedSettledForTheSwitchToBeCancelled() {
        setContent()

        modeTabs = MODE_TABS.copy(
            modes = persistentListOf(CameraMode.CAMERA, CameraMode.VIDEO),
            targetMode = CameraMode.NIGHT,
            selectionId = 1,
        )

        composeRule.runOnIdle {
            assertEquals(listOf(CameraAction.ModeStrip.Settled(CameraMode.NIGHT)), actions)
        }
    }

    @Test
    fun aSwitchToAnotherGroup_showsItsModesAndReportsTheSettle() {
        setContent()

        modeTabs = MODE_TABS.copy(
            modes = persistentListOf(CameraMode.VIDEO),
            targetMode = CameraMode.VIDEO,
            selectionId = 1,
        )

        composeRule.onNodeWithText(label(R.string.video)).assertIsSelected()
        composeRule.runOnIdle {
            assertEquals(listOf(CameraAction.ModeStrip.Settled(CameraMode.VIDEO)), actions)
        }
    }

    @Test
    fun aCancelledDrag_reportsItsStartAndEnd() {
        setContent()

        composeRule.onNodeWithTag(TAG).performTouchInput {
            down(center)
            moveBy(delta = Offset(x = -width / 4f, y = 0f))
            cancel()
        }

        composeRule.runOnIdle {
            assertEquals(
                listOf(CameraAction.ModeStrip.Dragged, CameraAction.ModeStrip.TouchCancelled),
                actions,
            )
        }
    }

    private fun setContent() {
        composeRule.setContent {
            CameraTheme {
                ViewfinderModeStrip(
                    modeTabs = modeTabs,
                    contentColor = Color.White,
                    sheetFraction = { 0f },
                    onAction = { action -> actions += action },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TAG),
                )
            }
        }
    }

    private fun label(id: Int): String {
        return ApplicationProvider.getApplicationContext<Context>().getString(id)
    }

    private companion object {
        private const val TAG = "modeStrip"

        val MODE_TABS = ModeTabsUiModel(
            visible = true,
            modes = persistentListOf(CameraMode.NIGHT, CameraMode.CAMERA, CameraMode.VIDEO),
        )
    }
}
