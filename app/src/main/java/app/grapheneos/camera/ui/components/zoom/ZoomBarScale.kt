package app.grapheneos.camera.ui.components.zoom

import androidx.compose.runtime.Immutable
import app.grapheneos.camera.ui.components.ruler.RulerScale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Both ends of [valueRange] and every stop get a labeled mark, and so does 10× where it has room.
 * Each span between marks gets a whole number of evenly spaced ticks, about five per octave (a
 * doubling) and at least two, so every mark falls exactly on a tick.
 */
@Immutable
internal data class ZoomBarScale(
    val valueRange: ClosedFloatingPointRange<Float>,
    val stops: List<Float>,
) : RulerScale {

    override val lastTick: Int

    val marks: List<Float>
    val markTicks: List<Int>

    private val ticksPerOctave: FloatArray
    private val majorTicks: BooleanArray
    private val stopTicks: BooleanArray

    init {
        require(valueRange.start > 0f && valueRange.endInclusive > valueRange.start) {
            "valueRange must be positive and not empty, was $valueRange"
        }
        require(stops.all { stop -> stop in valueRange }) {
            "stops must be inside $valueRange, were $stops"
        }
        require(stops.zipWithNext().all { (previous, next) -> previous < next }) {
            "stops must be ascending, were $stops"
        }

        val rangeStops = (listOf(valueRange.start) + stops + valueRange.endInclusive).distinct()
        marks = when {
            hasRoomForTenX(labels = rangeStops) -> (rangeStops + TEN_X_MARK).sorted()
            else -> rangeStops
        }

        val spanOctaves = marks.zipWithNext { from, to -> log2(to / from) }
        val spanTicks = spanOctaves.map { octaves ->
            max(MIN_TICKS_BETWEEN_MARKS, (octaves * TICKS_PER_OCTAVE).roundToInt())
        }
        ticksPerOctave = FloatArray(spanTicks.size) { span -> spanTicks[span] / spanOctaves[span] }
        markTicks = spanTicks.runningFold(0) { tick, ticksInSpan -> tick + ticksInSpan }
        lastTick = markTicks.last()

        val rangeStopTicks = markTicks.filterIndexed { index, _ -> marks[index] in rangeStops }
        majorTicks = BooleanArray(lastTick + 1) { tick -> tick in markTicks }
        stopTicks = BooleanArray(lastTick + 1) { tick -> tick in rangeStopTicks }
    }

    override fun isMajor(tick: Int): Boolean {
        return majorTicks[tick]
    }

    override fun position(value: Float): Float {
        val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
        val span = spanOf { index -> clamped <= marks[index + 1] }

        return when (clamped) {
            marks[span + 1] -> markTicks[span + 1].toFloat()
            else -> markTicks[span] + log2(clamped / marks[span]) * ticksPerOctave[span]
        }
    }

    override fun value(position: Float): Float {
        val clamped = position.coerceIn(0f, lastTick.toFloat())
        val span = spanOf { index -> clamped <= markTicks[index + 1] }

        return when (clamped) {
            markTicks[span + 1].toFloat() -> marks[span + 1]
            else -> marks[span] * 2f.pow((clamped - markTicks[span]) / ticksPerOctave[span])
        }
    }

    fun isStop(position: Float): Boolean {
        val tick = position.toInt()

        return tick.toFloat() == position && stopTicks[tick]
    }

    fun firstStop(
        from: Float,
        to: Float,
    ): Float? {
        val ticks = when {
            to > from -> floor(from).toInt() + 1..floor(to).toInt()
            else -> ceil(from).toInt() - 1 downTo ceil(to).toInt()
        }

        return ticks.firstOrNull { tick -> stopTicks[tick] }?.toFloat()
    }

    private inline fun spanOf(isInSpan: (index: Int) -> Boolean): Int {
        val lastSpan = ticksPerOctave.lastIndex

        for (index in 0 until lastSpan) {
            if (isInSpan(index)) return index
        }
        return lastSpan
    }

    private fun hasRoomForTenX(labels: List<Float>): Boolean {
        return TEN_X_MARK in valueRange && labels.all { label ->
            abs(log2(TEN_X_MARK / label)) * TICKS_PER_OCTAVE >= MIN_LABEL_SPACING_TICKS
        }
    }

    private companion object {
        private const val TICKS_PER_OCTAVE = 5f
        private const val TEN_X_MARK = 10f
        private const val MIN_TICKS_BETWEEN_MARKS = 2
        private const val MIN_LABEL_SPACING_TICKS = 3f
    }
}
