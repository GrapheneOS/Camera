package app.grapheneos.camera.ui.gallery.components.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.grapheneos.camera.ui.components.motion.CONTROLS_SPEC
import app.grapheneos.camera.ui.components.sheet.SHEET_CORNER_RADIUS
import app.grapheneos.camera.ui.components.sheet.SHEET_WINDOW_HEIGHT_TO_WIDTH
import app.grapheneos.camera.ui.components.sheet.SheetState
import app.grapheneos.camera.ui.components.sheet.animateSheetPositionAsState
import app.grapheneos.camera.ui.components.sheet.model.SheetAnchor
import app.grapheneos.camera.ui.components.sheet.model.SheetLayout
import app.grapheneos.camera.ui.core.gesture.SETTLE_VELOCITY
import kotlin.math.min

private const val EXPANDED_TOP = 0f

private val SIDE_PANEL_WIDTH = 360.dp

@Composable
internal fun rememberDetailsPanelState(isShown: Boolean): DetailsPanelState {
    val density = LocalDensity.current
    val cornerRadius = with(density) { SHEET_CORNER_RADIUS.toPx() }
    val settleVelocity = with(density) { SETTLE_VELOCITY.toPx() }
    val sidePanelWidth = with(density) { SIDE_PANEL_WIDTH.toPx() }

    return remember(cornerRadius, settleVelocity, sidePanelWidth) {
        DetailsPanelState(
            cornerRadius = cornerRadius,
            settleVelocity = settleVelocity,
            sidePanelWidth = sidePanelWidth,
            isShown = isShown,
        )
    }
}

@Composable
internal fun animateDetailsPositionAsState(
    detailsState: DetailsPanelState,
): State<Float> {
    return animateSheetPositionAsState(
        sheetState = detailsState.sheet,
        animationSpec = CONTROLS_SPEC,
    )
}

@Stable
internal class DetailsPanelState(
    private val cornerRadius: Float,
    settleVelocity: Float,
    private val sidePanelWidth: Float,
    isShown: Boolean = false,
) {

    val sheet = SheetState(
        settleVelocity = settleVelocity,
        initialAnchor = when {
            isShown -> SheetAnchor.Open
            else -> SheetAnchor.Closed
        },
    )

    private var containerSize by mutableStateOf(Size.Zero)
    private var contentHeight = 0f

    fun isLaidOut(): Boolean {
        return containerSize != Size.Zero
    }

    fun isSidePanel(): Boolean {
        return containerSize.width > containerSize.height
    }

    fun panelWidth(): Float {
        return min(sidePanelWidth, containerSize.width / 2f)
    }

    fun updateLayout(containerSize: Size) {
        this.containerSize = containerSize
        updateSheetLayout()

        if (isSidePanel()) {
            sheet.collapse()
        }
    }

    fun updateContentHeight(contentHeight: Float) {
        this.contentHeight = contentHeight
        updateSheetLayout()
    }

    fun show(isShown: Boolean) {
        sheet.moveTo(
            when {
                !isShown -> SheetAnchor.Closed
                sheet.anchor == SheetAnchor.Closed -> SheetAnchor.Open
                else -> sheet.anchor
            },
        )
    }

    fun panelOffsetAt(position: Float): Offset {
        return when {
            isSidePanel() -> Offset(
                x = panelWidth() * (1f - sheet.openingAt(position)),
                y = 0f,
            )
            else -> Offset(
                x = 0f,
                y = sheet.topAt(position),
            )
        }
    }

    fun photoShiftAt(position: Float): Offset {
        val opening = sheet.openingAt(position)

        return when {
            isSidePanel() -> Offset(
                x = lerp(
                    start = 0f,
                    stop = -panelWidth() / 2f,
                    fraction = opening,
                ),
                y = 0f,
            )
            else -> Offset(
                x = 0f,
                y = lerp(
                    start = 0f,
                    stop = (photoWindowHeight() - containerSize.height) / 2f,
                    fraction = opening,
                ),
            )
        }
    }

    fun backButtonVisibilityAt(position: Float): Float {
        return sheet.openingAt(position) * (1f - sheet.expansionAt(position))
    }

    private fun updateSheetLayout() {
        val isOverflowing = contentHeight > containerSize.height - openTop()

        sheet.updateLayout(
            SheetLayout(
                closedTop = containerSize.height,
                openTop = openTop(),
                expandedTop = EXPANDED_TOP,
                canExpand = isOverflowing && !isSidePanel(),
            ),
        )
    }

    private fun openTop(): Float {
        return when {
            isSidePanel() -> containerSize.height - panelWidth()
            else -> photoWindowHeight() - cornerRadius
        }
    }

    private fun photoWindowHeight(): Float {
        return containerSize.width * SHEET_WINDOW_HEIGHT_TO_WIDTH
    }
}
