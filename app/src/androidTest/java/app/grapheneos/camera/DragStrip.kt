package app.grapheneos.camera

import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ActivityScenario
import app.grapheneos.camera.ui.activities.MainActivity
import kotlin.math.sign

private const val STEPS = 13
private const val STEP_MS = 16L

/**
 * Drags [scenario]'s mode strip from [from], in window coordinates, by [byX] past the touch slop.
 * One event per main thread round trip, with a real pause between them, so the strip gets its
 * Choreographer frames as it would under a finger.
 *
 * [onLift] runs on the main thread in the same block as the gesture's last event. The strip
 * reports the release from a frame after it, so what the release starts shows only later.
 * Call from the test thread.
 */
fun <A : MainActivity> dragStrip(
    scenario: ActivityScenario<A>,
    from: Offset,
    byX: Float,
    onLift: (A) -> Unit = {},
) {
    require(byX != 0f) { "a drag that asks for no travel would prove nothing" }

    val events = ArrayList<MotionEvent>(STEPS + 3)
    val downTime = SystemClock.uptimeMillis()
    var eventTime = downTime

    // Through the activity rather than straight at the strip: touching the screen prefetches the
    // frame a mode switch blurs, from the activity's own dispatch.
    fun dispatch(action: Int, x: Float, then: (A) -> Unit = {}) {
        eventTime = maxOf(eventTime + 1, SystemClock.uptimeMillis())
        val event = MotionEvent.obtain(downTime, eventTime, action, x, from.y, 0)
        events += event
        scenario.onActivity { activity ->
            activity.dispatchTouchEvent(event)
            then(activity)
        }
    }

    var slopPx = 0f
    scenario.onActivity { activity ->
        slopPx = (ViewConfiguration.get(activity).scaledTouchSlop + 1).toFloat()
    }
    val slopX = from.x + sign(byX) * slopPx

    try {
        dispatch(MotionEvent.ACTION_DOWN, from.x)
        dispatch(MotionEvent.ACTION_MOVE, slopX)

        for (step in 1..STEPS) {
            Thread.sleep(STEP_MS)
            dispatch(MotionEvent.ACTION_MOVE, slopX + byX * step / STEPS)
        }

        dispatch(MotionEvent.ACTION_UP, slopX + byX) { activity -> onLift(activity) }
    } finally {
        scenario.onActivity { events.forEach { event -> event.recycle() } }
    }
}
