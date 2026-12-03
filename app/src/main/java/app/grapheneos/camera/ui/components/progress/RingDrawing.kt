package app.grapheneos.camera.ui.components.progress

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.grapheneos.camera.ui.components.progress.model.RingProgress

internal class RingDrawing(
    private val ring: RingPath,
    private val stroke: Stroke,
    private val gap: Float,
    private val color: Color,
    private val trackColor: Color,
) {

    private val scratch = Path()

    private val cap = when (stroke.cap) {
        StrokeCap.Butt -> 0f
        else -> stroke.width / 2
    }
    private val capsLength = cap * 2
    private val availableLength = (ring.length - gap).coerceAtLeast(0f)

    fun DrawScope.drawProgress(
        progress: RingProgress,
        head: Float,
        start: Float,
    ) {
        val offset = start * ring.length

        when (progress) {
            RingProgress.None -> Unit

            RingProgress.Indeterminate -> drawRingArc(
                start = offset + head * ring.length,
                sweep = INDETERMINATE_SWEEP * ring.length,
                color = color,
            )

            is RingProgress.Determinate -> drawDeterminate(
                offset = offset,
                fraction = progress.fraction().coerceIn(0f, 1f),
            )

            is RingProgress.Segmented -> drawSegments(
                offset = offset,
                segments = progress.segments,
                filledSegments = progress.fraction().coerceIn(0f, 1f) * progress.segments,
                gap = gap,
            )
        }
    }

    private fun DrawScope.drawDeterminate(
        offset: Float,
        fraction: Float,
    ) {
        val filledLength = availableLength * fraction
        val remainingLength = availableLength - filledLength
        val boundaryGap = minOf(gap, filledLength, remainingLength)
        val start = offset + gap / 2

        drawFadingArc(
            start = start + filledLength + boundaryGap / 2,
            length = remainingLength - boundaryGap / 2,
            color = trackColor,
        )
        drawFadingArc(
            start = start,
            length = filledLength - boundaryGap / 2,
            color = color,
        )
    }

    private fun DrawScope.drawFadingArc(
        start: Float,
        length: Float,
        color: Color,
    ) {
        if (length <= 0f) return

        val alpha = when {
            length < capsLength -> length / capsLength
            else -> 1f
        }
        val capRadius = minOf(cap, length / 2)
        drawRingArc(
            start = start + capRadius,
            sweep = (length - capsLength).coerceAtLeast(0f),
            color = color.copy(alpha = color.alpha * alpha),
            capRadius = capRadius,
        )
    }

    private fun DrawScope.drawSegments(
        offset: Float,
        segments: Int,
        filledSegments: Float,
        gap: Float,
    ) {
        val segmentLength = ring.length / segments
        val sweep = (segmentLength - gap - cap * 2).coerceAtLeast(0f)

        repeat(segments) { index ->
            val start = offset + segmentLength * index + gap / 2 + cap
            val fill = (filledSegments - index).coerceIn(0f, 1f)

            drawRingArc(
                start = start,
                sweep = sweep,
                color = trackColor,
            )
            if (fill > 0f) {
                val filled = SegmentFill.of(
                    fill = fill,
                    sweep = sweep,
                    cap = cap,
                )

                drawRingArc(
                    start = start,
                    sweep = filled.sweep,
                    color = color.copy(alpha = color.alpha * filled.alpha),
                )
            }
        }
    }

    private fun DrawScope.drawRingArc(
        start: Float,
        sweep: Float,
        color: Color,
        capRadius: Float = cap,
    ) {
        when {
            sweep > 0f -> {
                ring.segment(
                    start = start,
                    sweep = sweep,
                    destination = scratch,
                )
                drawPath(
                    path = scratch,
                    color = color,
                    style = stroke,
                )
            }

            capRadius > 0f -> drawCircle(
                color = color,
                radius = capRadius,
                center = ring.position(distance = start),
            )
        }
    }

    private companion object {
        private const val INDETERMINATE_SWEEP = 0.25f
    }
}
