package app.grapheneos.camera.ui.viewfinder.components

import android.content.Context
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.core.theme.CameraTheme
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ShutterRowUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderShutterRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val isAwaitingThumbnail = mutableStateOf(true)
    private val isProcessing = mutableStateOf(false)
    private val actions = mutableListOf<ViewfinderAction>()
    private val drags = mutableListOf<ShutterDrag>()

    private val shutter: SemanticsNodeInteraction
        get() {
            val context = ApplicationProvider.getApplicationContext<Context>()

            return composeRule.onNodeWithContentDescription(context.getString(R.string.capture))
        }

    private val gallery: SemanticsNodeInteraction
        get() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val description = context.getString(R.string.open_gallery)

            return composeRule.onNodeWithContentDescription(description)
        }

    @Test
    fun narrowShutterRow_keepsTheSideButtonsSymmetric() {
        composeRule.setContent {
            CameraTheme {
                ViewfinderShutterRow(
                    shutterRow = ShutterRowUiModel(
                        startButton = StartButtonUiModel.Gallery(),
                        endButton = EndButtonUiModel.LensSwitch(),
                    ),
                    lensFacing = LensFacing.BACK,
                    geometry = geometry(availableWidth = 180.dp),
                    onCaptureButtonClick = {},
                    onAction = {},
                    modifier = Modifier.width(180.dp),
                )
            }
        }

        val context = ApplicationProvider.getApplicationContext<Context>()
        val lensSwitchLabel = context.getString(R.string.flip_camera)
        val lensSwitch = composeRule.onNodeWithContentDescription(lensSwitchLabel)
        val start = gallery.fetchSemanticsNode().boundsInRoot
        val center = shutter.fetchSemanticsNode().boundsInRoot
        val end = lensSwitch.fetchSemanticsNode().boundsInRoot
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot

        assertTrue(start.left >= root.left)
        assertTrue(end.right <= root.right)
        assertTrue(start.right <= center.left)
        assertTrue(end.left >= center.right)
        assertEquals(start.width, end.width, 1f)
        assertEquals(center.center.x - start.center.x, end.center.x - center.center.x, 1f)
    }

    @Test
    fun aVerticalStart_keepsZoomingTowardTheLockAndStillLocks() {
        setHoldingShutterRow()

        val pressInRoot = holdShutter(belowCenter = 10f)
        shutter.performTouchInput {
            moveBy(Offset(x = 0f, y = -40f))
            moveBy(Offset(x = -1000f, y = -120f))
            up()
        }

        assertEquals(listOf(-20.dp, -80.dp), drags.map { drag -> drag.offsetY })
        assertEquals(pressInRoot.y / DENSITY, drags.last().pressY.value, 0.001f)
        assertEquals(
            listOf(CaptureAction.ShutterHold.Started, CaptureAction.ShutterHold.Locked),
            actions,
        )
    }

    @Test
    fun aDragToTheLock_locksWithoutReportingADrag() {
        setHoldingShutterRow()

        holdShutter()
        shutter.performTouchInput {
            moveBy(Offset(x = -1000f, y = 0f))
            up()
        }

        assertTrue(drags.isEmpty())
        assertEquals(CaptureAction.ShutterHold.Locked, actions.last())
    }

    @Test
    fun turningBackFromTheLock_zoomsWithoutTheDriftMadeTowardsIt() {
        setHoldingShutterRow()

        holdShutter()
        shutter.performTouchInput {
            moveBy(Offset(x = -100f, y = -30f))
        }
        val dragsTowardsTheLock = drags.toList()
        shutter.performTouchInput {
            moveBy(Offset(x = 100f, y = 0f))
            moveBy(Offset(x = 0f, y = -40f))
            up()
        }

        assertTrue(dragsTowardsTheLock.isEmpty())
        assertEquals(listOf(-20.dp), drags.map { drag -> drag.offsetY })
    }

    @Test
    fun aStartTowardTheLock_doesNotZoomOnTheWayUp() {
        setHoldingShutterRow()

        holdShutter()
        shutter.performTouchInput {
            moveBy(Offset(x = -60f, y = 0f))
            moveBy(Offset(x = 0f, y = -400f))
            up()
        }

        assertTrue(drags.isEmpty())
    }

    @Test
    fun aStartTowardTheLock_zoomsFromWhereItIsBackOnTheButton() {
        setHoldingShutterRow()

        holdShutter()
        shutter.performTouchInput {
            moveBy(Offset(x = -60f, y = 0f))
            moveBy(Offset(x = 0f, y = -400f))
            moveBy(Offset(x = 60f, y = 400f))
            moveBy(Offset(x = 0f, y = -40f))
            up()
        }

        assertEquals(listOf(-20.dp), drags.map { drag -> drag.offsetY })
    }

    @Test
    fun aHoldBackOnTheButton_keepsZoomingTowardTheLock() {
        setHoldingShutterRow()

        holdShutter()
        shutter.performTouchInput {
            moveBy(Offset(x = -60f, y = 0f))
            moveBy(Offset(x = 60f, y = 0f))
            moveBy(Offset(x = 0f, y = -40f))
            moveBy(Offset(x = -100f, y = -60f))
            up()
        }

        assertEquals(listOf(-20.dp, -50.dp), drags.map { drag -> drag.offsetY })
    }

    @Test
    fun aStartAwayFromTheLock_zooms() {
        setHoldingShutterRow()

        holdShutter()
        shutter.performTouchInput {
            moveBy(Offset(x = 60f, y = 0f))
            moveBy(Offset(x = 0f, y = -100f))
            up()
        }

        assertEquals(listOf(-50.dp), drags.map { drag -> drag.offsetY })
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

    @Test
    fun shutterProgress_forASlowCapture_showsLateAndHidesWithTheCapture() {
        isProcessing.value = true
        setShutterRow()

        composeRule.mainClock.advanceTimeBy(300)
        composeRule.mainClock.advanceTimeByFrame()
        shutter.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        composeRule.runOnIdle { isProcessing.value = false }
        composeRule.mainClock.advanceTimeBy(1000)

        shutter.assert(NO_PROGRESS)
    }

    private fun setHoldingShutterRow() {
        composeRule.setContent {
            CameraTheme {
                CompositionLocalProvider(LocalDensity provides Density(density = DENSITY)) {
                    BoxWithConstraints {
                        ViewfinderShutterRow(
                            shutterRow = ShutterRowUiModel(
                                captureButton = CaptureButtonUiModel(recordsOnHold = true),
                            ),
                            lensFacing = LensFacing.BACK,
                            geometry = geometry(availableWidth = maxWidth),
                            onCaptureButtonClick = {},
                            onAction = { actions += it },
                            onShutterDrag = { drags += it },
                        )
                    }
                }
            }
        }
    }

    private fun holdShutter(belowCenter: Float = 0f): Offset {
        val bounds = shutter.fetchSemanticsNode().boundsInRoot
        val press = Offset(
            x = bounds.width / 2f,
            y = bounds.height / 2f + belowCenter,
        )

        shutter.performTouchInput { down(press) }
        composeRule.mainClock.advanceTimeBy(HOLD_MILLIS)

        return press + bounds.topLeft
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
                        captureButton = CaptureButtonUiModel(isProcessing = isProcessing.value),
                    ),
                    lensFacing = LensFacing.BACK,
                    geometry = geometry(availableWidth = 411.dp),
                    onCaptureButtonClick = {},
                    onAction = {},
                )
            }
        }
    }

    private fun geometry(availableWidth: Dp): ShutterRowGeometry {
        return ShutterRowGeometry(
            availableWidth = availableWidth,
            shutterDiameter = CaptureButtonSize.Regular.diameter,
        )
    }

    private companion object {
        private const val DENSITY = 2f
        private const val HOLD_MILLIS = 2000L

        val NO_PROGRESS = SemanticsMatcher.keyNotDefined(SemanticsProperties.ProgressBarRangeInfo)
    }
}
