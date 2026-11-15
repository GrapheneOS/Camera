package app.grapheneos.camera.ui.viewfinder.components

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.core.theme.CameraTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderShutterRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val isAwaitingThumbnail = mutableStateOf(true)

    private val gallery: SemanticsNodeInteraction
        get() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val description = context.getString(R.string.open_gallery)

            return composeRule.onNodeWithContentDescription(description)
        }

    @Test
    fun galleryProgress_forAQuickSave_neverShows() {
        setShutterRow()

        composeRule.mainClock.advanceTimeBy(100)
        gallery.assert(NO_PROGRESS)
        composeRule.runOnIdle { isAwaitingThumbnail.value = false }
        composeRule.mainClock.advanceTimeBy(300)

        gallery.assert(NO_PROGRESS)
    }

    @Test
    fun galleryProgress_forASlowSave_showsLateAndHidesWithTheSave() {
        setShutterRow()

        composeRule.mainClock.advanceTimeBy(300)
        composeRule.mainClock.advanceTimeByFrame()
        gallery.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        composeRule.runOnIdle { isAwaitingThumbnail.value = false }
        composeRule.mainClock.advanceTimeByFrame()

        gallery.assert(NO_PROGRESS)
    }

    @Test
    fun galleryProgress_forTheNextSave_waitsAgain() {
        setShutterRow()

        composeRule.mainClock.advanceTimeBy(300)
        composeRule.runOnIdle { isAwaitingThumbnail.value = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.runOnIdle { isAwaitingThumbnail.value = true }
        composeRule.mainClock.advanceTimeByFrame()

        gallery.assert(NO_PROGRESS)
    }

    private fun setShutterRow() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CameraTheme {
                ViewfinderShutterRow(
                    shutterRow = ShutterRowUiModel(
                        startButton = StartButtonUiModel.Gallery(
                            isAwaitingThumbnail = isAwaitingThumbnail.value,
                        ),
                    ),
                    lensFacing = LensFacing.BACK,
                    onCaptureButtonClick = {},
                    onAction = {},
                )
            }
        }
    }

    private companion object {
        val NO_PROGRESS = SemanticsMatcher.keyNotDefined(SemanticsProperties.ProgressBarRangeInfo)
    }
}
