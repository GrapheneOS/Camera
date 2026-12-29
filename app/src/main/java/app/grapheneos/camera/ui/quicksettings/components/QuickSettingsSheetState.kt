package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import app.grapheneos.camera.ui.components.motion.SETTLE_SPEC
import app.grapheneos.camera.ui.components.motion.follow
import app.grapheneos.camera.ui.components.sheet.SheetState
import app.grapheneos.camera.ui.components.sheet.model.SheetAnchor
import app.grapheneos.camera.ui.components.sheet.model.SheetLayout
import kotlinx.coroutines.flow.first

private const val HIDDEN_POSITION = 0f
private const val OPEN_POSITION = 1f

@Stable
internal class QuickSettingsSheetState(
    settleVelocity: Float,
    minFlingDistance: Float,
    isShown: Boolean = false,
) {

    val sheet = SheetState(
        settleVelocity = settleVelocity,
        minFlingDistance = minFlingDistance,
        initialAnchor = anchorOf(isShown),
    )

    val isShown: Boolean
        get() = sheet.anchor == SheetAnchor.Open

    val isHidden by derivedStateOf { !sheet.isDragging && position.value == HIDDEN_POSITION }

    val dragState = DraggableState { delta -> drag(delta) }

    private val height: Float
        get() = sheet.heightAt(OPEN_POSITION)

    private var releaseVelocity = 0f
    private val position = Animatable(initialValue = sheet.targetPosition()).apply {
        updateBounds(
            lowerBound = HIDDEN_POSITION,
            upperBound = OPEN_POSITION,
        )
    }

    fun show(isShown: Boolean) {
        if (this.isShown != isShown) {
            releaseVelocity = 0f
        }
        sheet.moveTo(anchorOf(isShown))
    }

    fun drag(delta: Float) {
        if (!sheet.isDragging && canDrag(delta)) {
            sheet.startDrag(position = visibleFraction())
        }

        if (sheet.isDragging) {
            sheet.drag(delta)
        }
    }

    // A hidden sheet only opens: a swipe down over the preview switches the camera instead.
    private fun canDrag(delta: Float): Boolean {
        return delta < 0f || !isHidden
    }

    fun release(velocity: Float): Boolean {
        releaseVelocity = when (height) {
            0f -> 0f
            else -> -velocity / height
        }

        return sheet.release(velocity) == SheetAnchor.Open
    }

    // Measured from the bottom edge: a height that changes during a drag leaves the top in place.
    fun updateHeight(height: Float) {
        sheet.updateLayout(
            SheetLayout(
                closedTop = 0f,
                openTop = -height,
            ),
        )
    }

    fun offset(): Float {
        return hiddenFraction() * height
    }

    fun visibleFraction(): Float {
        return position.value
    }

    fun hiddenFraction(): Float {
        return OPEN_POSITION - visibleFraction()
    }

    suspend fun awaitShown() {
        snapshotFlow { visibleFraction() }
            .first { fraction -> fraction == OPEN_POSITION }
    }

    suspend fun animate() {
        position.follow(
            target = sheet::targetPosition,
            isAnimated = { !sheet.isDragging },
            animationSpec = SETTLE_SPEC,
            initialVelocity = ::takeReleaseVelocity,
        )
    }

    private fun takeReleaseVelocity(): Float {
        return releaseVelocity.also { releaseVelocity = 0f }
    }

    private fun anchorOf(isShown: Boolean): SheetAnchor {
        return when {
            isShown -> SheetAnchor.Open
            else -> SheetAnchor.Closed
        }
    }
}
