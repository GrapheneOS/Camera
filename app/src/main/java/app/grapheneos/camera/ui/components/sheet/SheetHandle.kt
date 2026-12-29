package app.grapheneos.camera.ui.components.sheet

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.SETTLE_DP_SPEC
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import kotlinx.coroutines.launch

private val HANDLE_WIDTH = 32.dp
private val SCROLLED_HANDLE_WIDTH = 16.dp
private val HANDLE_HEIGHT = 4.dp
private val HANDLE_TOUCH_WIDTH = 64.dp
private val HANDLE_TOUCH_HEIGHT = 48.dp
private val TOP_PADDING = 16.dp
private val BOTTOM_PADDING = 8.dp

internal val SHEET_HANDLE_AREA_HEIGHT = TOP_PADDING + HANDLE_HEIGHT + BOTTOM_PADDING

@Composable
internal fun SheetHandle(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SheetHandleColors = SheetHandleColors.fromTheme(),
) {
    val isScrolled = scrollState.canScrollBackward
    val isClickable = enabled && isScrolled
    val coroutineScope = rememberCoroutineScope()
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
            .semantics {
                if (!isClickable) {
                    hideFromAccessibility()
                }
            }
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = isClickable,
                role = Role.Button,
                onClick = { coroutineScope.launch { scrollState.animateScrollTo(0) } },
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .padding(top = TOP_PADDING)
                .size(
                    width = width,
                    height = HANDLE_HEIGHT,
                )
                .background(
                    color = colors.handleColor,
                    shape = CircleShape,
                ),
        )
    }
}

@PreviewLightDark
@Composable
private fun SheetHandlePreview() {
    CameraPreviewColumn {
        SheetHandle(scrollState = rememberScrollState())
        SheetHandle(scrollState = rememberScrollState(initial = 1))
    }
}
