package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import app.grapheneos.camera.ui.components.motion.LocalContentRotation
import app.grapheneos.camera.ui.components.motion.crossfade

@Composable
internal fun CrossfadeToggleIcon(
    checked: Boolean,
    icon: ImageVector,
    checkedIcon: ImageVector,
    modifier: Modifier = Modifier,
    contentColor: Color = LocalContentColor.current,
    checkedContentColor: Color = contentColor,
) {
    val rotation = LocalContentRotation.current

    fun iconForState(shownChecked: Boolean): ImageVector {
        return when {
            shownChecked -> checkedIcon
            else -> icon
        }
    }

    AnimatedContent(
        targetState = checked,
        modifier = modifier.graphicsLayer { rotationZ = rotation() },
        transitionSpec = { crossfade() },
        contentAlignment = Alignment.Center,
        contentKey = { shownChecked -> iconForState(shownChecked) },
    ) { shownChecked ->
        Icon(
            imageVector = iconForState(shownChecked),
            contentDescription = null,
            tint = when {
                shownChecked -> checkedContentColor
                else -> contentColor
            },
        )
    }
}
