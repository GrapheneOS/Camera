package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.capturebutton.CaptureButtonColors
import app.grapheneos.camera.ui.components.capturebutton.gesture.rememberCaptureButtonHoldState
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonDirection
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonHoldEnd
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonTarget
import app.grapheneos.camera.ui.viewfinder.components.gesture.ShutterDrag
import app.grapheneos.camera.ui.viewfinder.components.gesture.rememberShutterDragTracker
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.CaptureButtonUiModel

@Composable
internal fun ShutterRowCenterButton(
    captureButton: CaptureButtonUiModel,
    lockDistance: Dp,
    colors: CaptureButtonColors,
    onCaptureButtonClick: () -> Unit,
    onAction: (ViewfinderAction) -> Unit,
    onShutterDrag: (ShutterDrag) -> Unit,
) {
    if (!captureButton.visible) return

    val recordsOnHold = captureButton.recordsOnHold
    val lockTarget = rememberLockTarget(distance = lockDistance)
    val holdState = rememberCaptureButtonHoldState()
    val interactionSource = remember { MutableInteractionSource() }
    val dragTracker = rememberShutterDragTracker(
        holdState = holdState,
        lockTarget = lockTarget,
        interactionSource = interactionSource,
    )

    ViewfinderCaptureButton(
        captureButton = captureButton,
        onClick = onCaptureButtonClick,
        modifier = Modifier.onGloballyPositioned { coordinates ->
            dragTracker.onPositioned(coordinates)
        },
        onHoldStart = {
            onAction(CaptureAction.ShutterHold.Started)
        }.takeIf { recordsOnHold },
        onHoldDrag = { delta ->
            dragTracker.drag(delta)?.let(onShutterDrag)
        },
        onHoldEnd = { end ->
            onAction(holdEndAction(end))
        },
        holdTargets = when {
            recordsOnHold -> listOf(lockTarget)
            else -> emptyList()
        },
        holdState = holdState,
        colors = colors,
        interactionSource = interactionSource,
    )
}

private fun holdEndAction(end: CaptureButtonHoldEnd): ViewfinderAction {
    return when (end) {
        is CaptureButtonHoldEnd.Committed -> CaptureAction.ShutterHold.Locked
        is CaptureButtonHoldEnd.Released -> CaptureAction.ShutterHold.Released
        is CaptureButtonHoldEnd.Cancelled -> CaptureAction.ShutterHold.Released
    }
}

@Composable
private fun rememberLockTarget(distance: Dp): CaptureButtonTarget {
    val label = stringResource(R.string.lock_recording)

    return remember(distance, label) {
        CaptureButtonTarget(
            direction = CaptureButtonDirection.Start,
            distance = distance,
            icon = Icons.Rounded.Lock,
            accessibilityLabel = label,
        )
    }
}
