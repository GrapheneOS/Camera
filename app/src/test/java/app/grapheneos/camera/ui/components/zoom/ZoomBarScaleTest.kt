package app.grapheneos.camera.ui.components.zoom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomBarScaleTest {

    private val scale = ZoomBarScale(
        valueRange = 0.5f..10f,
        stops = listOf(1f, 2f, 5f, 10f),
    )

    @Test
    fun markTicks_giveEachSpanFiveTicksPerOctaveRounded() {
        assertEquals(listOf(0, 5, 10, 17, 22), scale.markTicks)
        assertEquals(22, scale.lastTick)
    }

    @Test
    fun position_putsEveryStopExactlyOnItsTick() {
        assertEquals(10f, scale.position(value = 2f))
        assertEquals(17f, scale.position(value = 5f))
        assertEquals(22f, scale.position(value = 10f))
    }

    @Test
    fun marks_includeEveryStopAndBothEndsOfTheRange() {
        val minimum = 0.5304938f
        val scale = ZoomBarScale(
            valueRange = minimum..8f,
            stops = listOf(minimum, 1f, 2f),
        )

        assertEquals(listOf(minimum, 1f, 2f, 8f), scale.marks)
        assertEquals(0, scale.markTicks.first())
        assertTrue(scale.isMajor(tick = 0))
        assertTrue(scale.isMajor(tick = scale.lastTick))
    }

    @Test
    fun marks_labelTenXWithoutAddingADragStop() {
        val scale = ZoomBarScale(
            valueRange = 0.5f..30f,
            stops = listOf(0.5f, 1f, 2f, 5f),
        )
        val tenXPosition = scale.position(value = 10f)

        assertEquals(listOf(0.5f, 1f, 2f, 5f, 10f, 30f), scale.marks)
        assertTrue(scale.isMajor(tick = tenXPosition.toInt()))
        assertFalse(scale.isStop(position = tenXPosition))
        assertNull(scale.firstStop(from = tenXPosition - 1f, to = tenXPosition + 1f))
    }

    @Test
    fun tenXStop_remainsADragStop() {
        val scale = ZoomBarScale(
            valueRange = 0.5f..30f,
            stops = listOf(0.5f, 1f, 2f, 3f, 10f),
        )
        val tenXPosition = scale.position(value = 10f)

        assertEquals(listOf(0.5f, 1f, 2f, 3f, 10f, 30f), scale.marks)
        assertTrue(scale.isStop(position = tenXPosition))
        assertEquals(tenXPosition, scale.firstStop(from = tenXPosition - 1f, to = tenXPosition))
    }

    @Test
    fun marks_leaveRoomForTheStopBeforeTenX() {
        val scale = ZoomBarScale(
            valueRange = 0.5f..30f,
            stops = listOf(0.5f, 1f, 2f, 7f),
        )

        assertEquals(listOf(0.5f, 1f, 2f, 7f, 30f), scale.marks)
    }

    @Test
    fun marks_leaveRoomForTheMaximumLabel() {
        val scale = ZoomBarScale(
            valueRange = 0.5f..12f,
            stops = listOf(0.5f, 1f, 2f, 5f),
        )

        assertEquals(listOf(0.5f, 1f, 2f, 5f, 12f), scale.marks)
    }

    @Test
    fun rangeStart_isALabeledStopTwoTicksBeforeTheNextMark() {
        val scale = ZoomBarScale(
            valueRange = 0.97f..10f,
            stops = listOf(1f, 2f),
        )

        assertEquals(listOf(0.97f, 1f, 2f, 10f), scale.marks)
        assertEquals(listOf(0, 2), scale.markTicks.take(2))
        assertTrue(scale.isMajor(tick = 0))
        assertTrue(scale.isStop(position = 0f))
    }

    @Test
    fun ticks_areEvenWithinASpan() {
        val ratio = scale.value(position = 11f) / scale.value(position = 10f)

        assertEquals(ratio, scale.value(position = 17f) / scale.value(position = 16f), TOLERANCE)
    }

    @Test
    fun value_isTheInverseOfPosition() {
        assertEquals(2.7f, scale.value(position = scale.position(value = 2.7f)), TOLERANCE)
        assertEquals(7.3f, scale.value(position = scale.position(value = 7.3f)), TOLERANCE)
    }

    @Test
    fun position_andValue_clampToTheRange() {
        assertEquals(0f, scale.position(value = 0.1f))
        assertEquals(22f, scale.position(value = 30f))
        assertEquals(10f, scale.value(position = 40f))
    }

    @Test
    fun isMajor_onlyOnMarks() {
        assertTrue(scale.isMajor(tick = 17))
        assertFalse(scale.isMajor(tick = 16))
    }

    @Test
    fun position_andValue_areExactOnStops() {
        assertEquals(17f, scale.position(value = 5f))
        assertEquals(5f, scale.value(position = 17f))
    }

    @Test
    fun isStop_onlyExactlyOnAStop() {
        assertTrue(scale.isStop(position = 17f))
        assertFalse(scale.isStop(position = 16.9f))
        assertFalse(scale.isStop(position = 16f))
    }

    @Test
    fun firstStop_inBothDirections() {
        assertEquals(17f, scale.firstStop(from = 16.6f, to = 17f))
        assertEquals(17f, scale.firstStop(from = 17.4f, to = 17f))
        assertEquals(10f, scale.firstStop(from = 9f, to = 19f))
        assertEquals(17f, scale.firstStop(from = 19f, to = 9f))
    }

    @Test
    fun firstStop_leavesOutTheStopItStartsOn() {
        assertNull(scale.firstStop(from = 17f, to = 17.4f))
        assertNull(scale.firstStop(from = 18f, to = 19f))
    }

    @Test(expected = IllegalArgumentException::class)
    fun scale_withStopsOutOfOrder_isRejected() {
        ZoomBarScale(
            valueRange = 0.5f..8f,
            stops = listOf(2f, 1f),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun scale_withAStopOutsideTheRange_isRejected() {
        ZoomBarScale(
            valueRange = 1f..8f,
            stops = listOf(0.5f, 1f),
        )
    }

    private companion object {
        private const val TOLERANCE = 0.0001f
    }
}
