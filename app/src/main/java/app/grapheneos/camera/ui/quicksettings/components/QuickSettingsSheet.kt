package app.grapheneos.camera.ui.quicksettings.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.motion.SETTLE_DP_SPEC
import app.grapheneos.camera.ui.quicksettings.components.gesture.quickSettingsSheetDrag
import app.grapheneos.camera.ui.quicksettings.components.gesture.rememberSheetNestedScrollConnection
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val TOP_ALPHA = 0.7f

private val CONTENT_FADE = 48.dp
private val HANDLE_WIDTH = 32.dp
private val SCROLLED_HANDLE_WIDTH = 16.dp
private val HANDLE_HEIGHT = 4.dp
private val HANDLE_TOP_PADDING = 16.dp
private val HANDLE_BOTTOM_PADDING = 8.dp
private val HANDLE_AREA_HEIGHT = HANDLE_TOP_PADDING + HANDLE_HEIGHT + HANDLE_BOTTOM_PADDING
private val HANDLE_TOUCH_WIDTH = 64.dp
private val HANDLE_TOUCH_HEIGHT = 48.dp

/**
 * The tail doesn't take touches. The bottom [solidHeight] of the sheet is opaque to
 * hide the preview's edge, and the content fades out before it reaches the tail.
 */
@Composable
internal fun QuickSettingsSheet(
    state: QuickSettingsSheetState,
    solidHeight: Dp,
    tailHeight: Dp,
    onSettle: (isShown: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (enabled: Boolean) -> Unit,
) {
    val color = MaterialTheme.colorScheme.surfaceContainer
    val shape = MaterialTheme.shapes.extraLarge.copy(
        bottomStart = ZeroCornerSize,
        bottomEnd = ZeroCornerSize,
    )
    val solidHeightPx = with(LocalDensity.current) { solidHeight.toPx() }
    val brush = remember(color, solidHeightPx) {
        SolidBottomGradient(
            topColor = color.copy(alpha = TOP_ALPHA),
            color = color,
            solidHeight = solidHeightPx,
        )
    }

    LaunchedEffect(state) {
        state.animate()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .sheetOffset(state = state),
    ) {
        SheetBody(
            state = state,
            onSettle = onSettle,
            modifier = Modifier
                .weight(weight = 1f, fill = false)
                .clip(shape = shape)
                .background(brush = brush),
            content = content,
        )
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = tailHeight)
                .background(color = color),
        )
    }
}

@Composable
private fun SheetBody(
    state: QuickSettingsSheetState,
    onSettle: (isShown: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (enabled: Boolean) -> Unit,
) {
    val enabled = state.isShown || state.isDragging
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val coroutineScope = rememberCoroutineScope()
    val nestedScrollConnection = rememberSheetNestedScrollConnection(
        state = state,
        onSettle = onSettle,
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(connection = nestedScrollConnection)
            .quickSettingsSheetDrag(
                state = state,
                onSettle = onSettle,
                enabled = enabled,
            ),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(modifier = Modifier.fadeAboveTail(state = state)) {
            Column(
                modifier = Modifier
                    .verticalScroll(
                        state = scrollState,
                        enabled = enabled,
                    )
                    .padding(top = HANDLE_AREA_HEIGHT),
            ) {
                content(enabled)
            }
            SheetHandle(
                isScrolled = isScrolled,
                onClick = { coroutineScope.launch { scrollState.animateScrollTo(0) } },
                modifier = Modifier.align(Alignment.TopCenter),
                enabled = enabled && isScrolled,
            )
        }
    }
}

@Composable
private fun SheetHandle(
    isScrolled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val width by animateDpAsState(
        targetValue = when {
            isScrolled -> SCROLLED_HANDLE_WIDTH
            else -> HANDLE_WIDTH
        },
        animationSpec = SETTLE_DP_SPEC,
    )

    Box(
        modifier = modifier
            .size(
                width = HANDLE_TOUCH_WIDTH,
                height = HANDLE_TOUCH_HEIGHT,
            )
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                onClickLabel = stringResource(R.string.quick_settings_scroll_to_top),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .padding(top = HANDLE_TOP_PADDING)
                .size(
                    width = width,
                    height = HANDLE_HEIGHT,
                )
                .background(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = MaterialTheme.shapes.extraSmall,
                ),
        )
    }
}

private fun Modifier.sheetOffset(state: QuickSettingsSheetState): Modifier {
    val semantics = when {
        state.isHidden -> Modifier.clearAndSetSemantics {}
        else -> Modifier
    }

    return this
        .then(semantics)
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            state.updateHeight(height = placeable.height.toFloat())

            layout(width = placeable.width, height = placeable.height) {
                placeable.place(x = 0, y = state.offset().roundToInt())
            }
        }
}

private fun Modifier.fadeAboveTail(state: QuickSettingsSheetState): Modifier {
    return this
        .graphicsLayer {
            alpha = state.visibleFraction()
            compositingStrategy = CompositingStrategy.Offscreen
        }
        .drawWithContent {
            val offset = state.offset()
            val fadeEnd = size.height - offset

            drawContent()
            if (offset > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black, Color.Transparent),
                        startY = fadeEnd - minOf(CONTENT_FADE.toPx(), offset),
                        endY = fadeEnd,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}
