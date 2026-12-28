package app.grapheneos.camera.ui.components.sheet.gesture

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import app.grapheneos.camera.ui.components.sheet.SheetState

@Composable
internal fun rememberSheetScrollConnection(
    sheetState: SheetState,
    position: () -> Float,
    onDragStopped: (velocity: Float) -> Unit,
): NestedScrollConnection {
    val currentPosition by rememberUpdatedState(position)
    val currentOnDragStopped by rememberUpdatedState(onDragStopped)

    return remember(sheetState) {
        SheetScrollConnection(
            sheetState = sheetState,
            position = { currentPosition() },
            onDragStopped = { velocity -> currentOnDragStopped(velocity) },
        )
    }
}

internal class SheetScrollConnection(
    private val sheetState: SheetState,
    private val position: () -> Float,
    private val onDragStopped: (velocity: Float) -> Unit,
) : NestedScrollConnection {

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        return when {
            source == NestedScrollSource.UserInput && available.y < 0f -> drag(available)
            else -> Offset.Zero
        }
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        return when {
            source == NestedScrollSource.UserInput && available.y != 0f -> drag(available)
            else -> Offset.Zero
        }
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        return when {
            sheetState.isDragging -> {
                onDragStopped(available.y)
                available
            }
            else -> Velocity.Zero
        }
    }

    private fun drag(available: Offset): Offset {
        val isStarting = !sheetState.isDragging

        if (isStarting) {
            sheetState.startDrag(position())
        }

        val consumed = sheetState.drag(available.y)

        if (isStarting && consumed == 0f) {
            sheetState.cancelDrag()
        }

        return Offset(
            x = 0f,
            y = consumed,
        )
    }
}
