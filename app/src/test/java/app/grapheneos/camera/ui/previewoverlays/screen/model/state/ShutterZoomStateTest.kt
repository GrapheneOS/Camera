package app.grapheneos.camera.ui.previewoverlays.screen.model.state

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.data.camera.model.CameraZoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShutterZoomStateTest {

    private val zoom = CameraZoom(
        zoomRatio = 4f,
        linearZoom = 0f,
        minZoomRatio = 0.5f,
        maxZoomRatio = 64f,
    )

    @Test
    fun thePreviewCenter_isTheMaximumZoom() {
        assertEquals(64f, move(offset = -240.dp).zoomRatio(zoom), 0f)
    }

    @Test
    fun theBottom_isTheCameraMinimumIncludingWideAngle() {
        assertEquals(0.5f, move(offset = 80.dp).zoomRatio(zoom), 0f)
    }

    @Test
    fun returningToThePress_afterEitherEndpointGivesOne() {
        val above = move(offset = -240.dp)
        val below = move(offset = 80.dp)

        assertEquals(1f, move(offset = 0.dp, state = above).zoomRatio(zoom), 0f)
        assertEquals(1f, move(offset = 0.dp, state = below).zoomRatio(zoom), 0f)
    }

    @Test
    fun returningAfterHalfTheTravel_movesTheStartHalfwayToOneInLogSpace() {
        val above = move(offset = -120.dp)
        val below = move(offset = 40.dp)

        assertEquals(2f, move(offset = 0.dp, state = above).zoomRatio(zoom), 0f)
        assertEquals(2f, move(offset = 0.dp, state = below).zoomRatio(zoom), 0f)
    }

    @Test
    fun movingWithinTheTravelAlreadyReached_doesNotRecalibrate() {
        val reached = move(offset = -120.dp)
        var state = reached
        repeat(10) {
            state = move(offset = 0.dp, state = state)
            state = move(offset = 20.dp, state = state)
            state = move(offset = -120.dp, state = state)
        }

        assertEquals(reached, state)
    }

    @Test
    fun reachingEitherEndpoint_calibratesBothDirections() {
        listOf(-240.dp, 80.dp).forEach { endpoint ->
            val calibrated = move(offset = endpoint)

            assertEquals(8f, move(offset = -120.dp, state = calibrated).zoomRatio(zoom), 0f)
            assertEquals(0.5f, move(offset = 80.dp, state = calibrated).zoomRatio(zoom), 0f)
            assertEquals(64f, move(offset = -240.dp, state = calibrated).zoomRatio(zoom), 0f)
        }
    }

    @Test
    fun movement_neverReversesTheZoomDirection() {
        val path = (0 downTo -120) + (-120..40) + (40 downTo -240) + (-240..80) + (80 downTo -240)

        listOf(0.5f, 1f, 4f, 32f, 64f).forEach { initialRatio ->
            var state = ShutterZoomState(initialRatio = initialRatio)
            path.forEach { offset ->
                val moved = move(offset = offset.dp, state = state)
                val change = moved.zoomRatio(zoom) - state.zoomRatio(zoom)

                when {
                    moved.offset < state.offset -> assertTrue(change >= 0f)
                    moved.offset > state.offset -> assertTrue(change <= 0f)
                }
                state = moved
            }
        }
    }

    @Test
    fun thePosition_interpolatesInLogarithmicZoomSpace() {
        val above = move(offset = -120.dp)
        val below = move(offset = 40.dp)

        assertEquals(16f, above.zoomRatio(zoom), 0f)
        assertEquals(1f, below.zoomRatio(zoom.copy(minZoomRatio = 0.25f)), 0f)
    }

    @Test
    fun movementPastAnEndpoint_saturatesWithoutShiftingTheScale() {
        val pastMaximum = move(offset = -1000.dp)
        val pastMinimum = move(offset = 1000.dp)

        assertEquals(64f, pastMaximum.zoomRatio(zoom), 0f)
        assertEquals(0.5f, pastMinimum.zoomRatio(zoom), 0f)
        assertTrue(move(offset = -239.dp, state = pastMaximum).zoomRatio(zoom) < 64f)
        assertTrue(move(offset = 79.dp, state = pastMinimum).zoomRatio(zoom) > 0.5f)
        assertEquals(1f, move(offset = 0.dp, state = pastMaximum).zoomRatio(zoom), 0f)
    }

    @Test
    fun aShortDownwardTravel_stillReachesTheCameraMinimum() {
        val moved = START.move(
            offset = 20.dp,
            upwardTravel = UPWARD_TRAVEL,
            downwardTravel = 20.dp,
        )

        assertEquals(0.5f, moved.zoomRatio(zoom), 0f)
    }

    @Test
    fun startingAtOne_canStillZoomOutToHalf() {
        val moved = move(offset = 80.dp, state = ShutterZoomState(initialRatio = 1f))

        assertEquals(0.5f, moved.zoomRatio(zoom), 0f)
        assertEquals(1f, move(offset = 0.dp, state = moved).zoomRatio(zoom), 0f)
    }

    @Test
    fun aWideAngleStart_isKeptUntilMovedThenAdaptsToOne() {
        val start = ShutterZoomState(initialRatio = 0.5f)
        val moved = move(offset = -240.dp, state = start)

        assertEquals(0.5f, move(offset = 0.dp, state = start).zoomRatio(zoom), 0f)
        assertEquals(64f, moved.zoomRatio(zoom), 0f)
        assertEquals(1f, move(offset = 0.dp, state = moved).zoomRatio(zoom), 0f)
    }

    @Test
    fun startingAtTheMaximum_canStillZoomOut() {
        val moved = move(offset = 80.dp, state = ShutterZoomState(initialRatio = 64f))

        assertEquals(0.5f, moved.zoomRatio(zoom), 0f)
        assertEquals(1f, move(offset = 0.dp, state = moved).zoomRatio(zoom), 0f)
    }

    @Test
    fun noTravelInADirection_keepsTheInitialZoom() {
        listOf(-80.dp, 80.dp).forEach { offset ->
            val moved = START.move(
                offset = offset,
                upwardTravel = 0.dp,
                downwardTravel = -20.dp,
            )

            assertEquals(4f, moved.zoomRatio(zoom), 0f)
        }
    }

    @Test
    fun aRestart_continuesFromItsZoomAndKeepsBothEndpoints() {
        val restarted = move(offset = -120.dp).restartedAt(ratio = 2f)

        assertEquals(2f, move(offset = -120.dp, state = restarted).zoomRatio(zoom), 0f)
        assertEquals(64f, move(offset = -240.dp, state = restarted).zoomRatio(zoom), 0f)
        assertEquals(0.5f, move(offset = 80.dp, state = restarted).zoomRatio(zoom), 0f)
    }

    @Test
    fun theCameraMinimum_isUsedInsteadOfAFixedLowerBound() {
        val restricted = zoom.copy(minZoomRatio = 2f)
        val moved = move(offset = 80.dp)

        assertEquals(2f, moved.zoomRatio(restricted), 0f)
        assertEquals(2f, move(offset = 0.dp, state = moved).zoomRatio(restricted), 0f)
    }

    private fun move(
        offset: Dp,
        state: ShutterZoomState = START,
    ): ShutterZoomState {
        return state.move(
            offset = offset,
            upwardTravel = UPWARD_TRAVEL,
            downwardTravel = DOWNWARD_TRAVEL,
        )
    }

    private companion object {
        private val UPWARD_TRAVEL = 240.dp
        private val DOWNWARD_TRAVEL = 80.dp
        private val START = ShutterZoomState(initialRatio = 4f)
    }
}
