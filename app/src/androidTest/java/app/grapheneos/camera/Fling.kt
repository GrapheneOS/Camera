package app.grapheneos.camera

import android.os.SystemClock
import android.view.MotionEvent
import app.grapheneos.camera.ui.activities.MainActivity

private const val STEPS = 6
private const val STEP_MS = 10L
private const val STEP_PX = 80f
private const val TRAVEL_PX = STEPS * STEP_PX

/**
 * Flings [activity]'s preview leftwards, the direction that reaches onSwipeLeft(). The swipe
 * handlers are private and onFling() only fires above a velocity threshold, so feeding the
 * activity's own detector a synthetic gesture is the way in. Call on the main thread.
 */
fun flingLeft(activity: MainActivity) = fling(activity, startX = TRAVEL_PX, stepPx = -STEP_PX)

/**
 * Flings [activity]'s preview rightwards, the direction that reaches onSwipeRight() -- the one that
 * moves towards the earlier tabs, and so the only way out of the last mode in the strip. See
 * [flingLeft] for why the gesture is synthesized. Call on the main thread.
 */
fun flingRight(activity: MainActivity) = fling(activity, startX = 0f, stepPx = STEP_PX)

/**
 * Flings [activity]'s preview downwards through the preview's own touch listener, unlike the
 * sideways flings: a vertical drag there may be taken by the settings panel, which the detector
 * alone never sees. Call on the main thread.
 */
fun flingDown(activity: MainActivity) {
    val preview = activity.previewView
    val events = flingEvents(
        startX = preview.width / 2f,
        startY = 0f,
        stepX = 0f,
        stepY = STEP_PX,
    )

    try {
        events.forEach { event -> preview.dispatchTouchEvent(event) }
    } finally {
        events.forEach { event -> event.recycle() }
    }
}

private fun fling(activity: MainActivity, startX: Float, stepPx: Float) {
    val events = flingEvents(
        startX = startX,
        startY = 0f,
        stepX = stepPx,
        stepY = 0f,
    )

    try {
        events.forEach { activity.gestureDetector.onTouchEvent(it) }
    } finally {
        events.forEach { it.recycle() }
    }
}

private fun flingEvents(
    startX: Float,
    startY: Float,
    stepX: Float,
    stepY: Float,
): List<MotionEvent> {
    val downTime = SystemClock.uptimeMillis()
    val events = ArrayList<MotionEvent>(STEPS + 1)

    // Uniform motion: every sample covers the same distance in the same time, so the detector
    // measures one constant velocity, well clear of both its own threshold and onFling()'s.
    events += MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, startX, startY, 0)
    for (step in 1..STEPS) {
        val action = when (step) {
            STEPS -> MotionEvent.ACTION_UP
            else -> MotionEvent.ACTION_MOVE
        }
        events += MotionEvent.obtain(
            downTime,
            downTime + step * STEP_MS,
            action,
            startX + step * stepX,
            startY + step * stepY,
            0,
        )
    }

    return events
}
