package app.grapheneos.camera.ui.gallery.components.pager.gesture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.gallery.components.details.DetailsPanelState
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewerTransformInputTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val detailsState = DetailsPanelState(
        cornerRadius = 0f,
        settleVelocity = 0f,
        sidePanelWidth = 0f,
        isShown = true,
    ).apply { updateLayout(SCREEN) }
    private var touchSlop = 0f

    @Test
    fun draggingAMovingDetailsPanel_takesItWhereItIs() {
        setContent(detailsPosition = 0.5f)

        composeRule.onNodeWithTag(TAG).performTouchInput {
            down(center)
            moveBy(Offset(x = 0f, y = -touchSlop - 1f))
            moveBy(Offset(x = 0f, y = -40f))
        }

        composeRule.runOnIdle { assertEquals(0.75f, detailsState.sheet.targetPosition()) }
    }

    private fun setContent(detailsPosition: Float) {
        val gestures = ViewerGestures(
            transformState = ViewerTransformState(shrinkDistance = 1f),
            detailsState = detailsState,
            detailsPosition = { detailsPosition },
            minScalingSpan = 1f,
            hapticFeedback = mockk<HapticFeedback>(relaxed = true),
            onDetailsShownChange = {},
            onVideoHoldChange = {},
            onVideoSkip = {},
        )

        composeRule.setContent {
            touchSlop = LocalViewConfiguration.current.touchSlop
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .testTag(TAG)
                    .viewerGestureInput(
                        gestures = gestures,
                        holdsVideo = false,
                    ),
            )
        }
    }

    private companion object {
        const val TAG = "photo"
        val SCREEN = Size(width = 80f, height = 220f)
    }
}
