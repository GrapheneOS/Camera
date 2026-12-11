package app.grapheneos.camera.ui.components.progress

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RingDrawingTest {

    @Test
    fun determinate_empty_drawsNoProgress() {
        assertEquals(0f, maximumProgressAlpha(fraction = 0f), 0f)
    }

    @Test
    fun determinate_almostEmpty_leavesNoVisibleDot() {
        assertTrue(maximumProgressAlpha(fraction = ALMOST_EMPTY) <= 1f / 255)
    }

    @Test
    fun determinate_halfFilled_drawsOpaqueProgress() {
        assertEquals(1f, maximumProgressAlpha(fraction = 0.5f), 0f)
    }

    @Test
    fun determinate_halfFilled_keepsTheGapAtTheStart() {
        val pixels = render(fraction = 0.5f, trackColor = Color.White).toPixelMap()

        assertEquals(0f, pixels[SIZE / 2, STROKE_CENTER].alpha, 0f)
    }

    @Test
    fun determinate_almostEmpty_keepsTheTrackApartFromTheProgress() {
        val pixels = render(fraction = ALMOST_EMPTY, trackColor = Color.White).toPixelMap()

        assertEquals(0f, pixels[SIZE / 2, STROKE_CENTER].alpha, 0f)
    }

    @Test
    fun determinate_fullAndEmpty_leaveTheSameSingleGap() {
        val full = render(fraction = 1f, trackColor = Color.White).toPixelMap()
        val empty = render(fraction = 0f, trackColor = Color.White).toPixelMap()

        repeat(SIZE) { x ->
            repeat(SIZE) { y ->
                assertEquals(full[x, y].alpha, empty[x, y].alpha, 0.01f)
            }
        }
        assertEquals(0f, empty[SIZE / 2, STROKE_CENTER].alpha, 0f)
        assertTrue(empty[SIZE / 2 - BESIDE_THE_GAP, STROKE_CENTER].alpha > 0.9f)
        assertTrue(empty[SIZE / 2 + BESIDE_THE_GAP, STROKE_CENTER].alpha > 0.9f)
    }

    private fun maximumProgressAlpha(fraction: Float): Float {
        val pixels = render(fraction = fraction).toPixelMap()
        var maximum = 0f

        repeat(SIZE) { x ->
            repeat(SIZE) { y ->
                maximum = maxOf(maximum, pixels[x, y].alpha)
            }
        }

        return maximum
    }

    private fun render(
        fraction: Float,
        trackColor: Color = Color.Transparent,
    ): ImageBitmap {
        val bitmap = ImageBitmap(width = SIZE, height = SIZE)
        val size = Size(width = SIZE.toFloat(), height = SIZE.toFloat())
        val drawing = RingDrawing(
            ring = RingPath(size = size, strokeWidth = STROKE, cornerRadius = SIZE / 2f),
            stroke = Stroke(width = STROKE, cap = StrokeCap.Round),
            gap = STROKE,
            color = Color.White,
            trackColor = trackColor,
        )
        CanvasDrawScope().draw(
            density = Density(density = 1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(bitmap),
            size = size,
        ) {
            with(drawing) {
                drawProgress(
                    progress = RingProgress.Determinate(fraction = { fraction }),
                    head = 0f,
                    start = 0f,
                )
            }
        }

        return bitmap
    }

    private companion object {
        private const val SIZE = 100
        private const val STROKE = 8f
        private const val STROKE_CENTER = 4
        private const val BESIDE_THE_GAP = 7
        private const val ALMOST_EMPTY = 1f / 3_000
    }
}
