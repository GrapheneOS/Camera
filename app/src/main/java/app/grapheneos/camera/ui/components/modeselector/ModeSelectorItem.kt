package app.grapheneos.camera.ui.components.modeselector

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.highlight.highlightedContent
import app.grapheneos.camera.ui.components.modeselector.gesture.ModeSelectorState
import app.grapheneos.camera.ui.components.motion.animatePressScale

internal val ITEM_PADDING = 22.dp
private val MIN_ITEM_HEIGHT = 32.dp
private val LABEL_VERTICAL_PADDING = 8.dp

private const val PRESSED_SCALE = 1.05f

@Composable
internal fun modeSelectorItemHeight(): Dp {
    val lineHeight = MaterialTheme.typography.labelLarge.lineHeight
    val labelHeight = with(LocalDensity.current) { lineHeight.toDp() }

    return maxOf(MIN_ITEM_HEIGHT, labelHeight + LABEL_VERTICAL_PADDING)
}

@Composable
internal fun ModeSelectorItem(
    label: String,
    index: Int,
    selected: Boolean,
    enabled: Boolean,
    height: Dp,
    state: ModeSelectorState,
    style: TextStyle,
    highlightColor: Color,
    highlightContentColor: Color,
    customActions: List<CustomAccessibilityAction>,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .height(height = height)
            .semantics {
                text = AnnotatedString(label)
                collectionItemInfo = CollectionItemInfo(
                    rowIndex = 0,
                    rowSpan = 1,
                    columnIndex = index,
                    columnSpan = 1,
                )
                this.customActions = customActions
            }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Tab,
                onClick = { state.select(index = index) },
            )
            .highlightedContent(
                highlightColor = highlightColor,
                highlightContentColor = highlightContentColor,
                highlightStart = {
                    state.geometry.highlightStartIn(
                        index = index,
                        position = state.position,
                        isRtl = layoutDirection == LayoutDirection.Rtl,
                    )
                },
                highlightWidth = { state.geometry.highlightWidth(position = state.position) },
            )
            .padding(horizontal = ITEM_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        ModeSelectorLabel(
            label = label,
            style = style,
            interactionSource = interactionSource,
        )
    }
}

@Composable
private fun ModeSelectorLabel(
    label: String,
    style: TextStyle,
    interactionSource: InteractionSource,
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale = animatePressScale(
        isPressed = isPressed || isFocused,
        pressedScale = PRESSED_SCALE,
    )

    BasicText(
        text = label,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clearAndSetSemantics {},
        style = style,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
    )
}
