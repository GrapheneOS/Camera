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
internal fun CrossfadeIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val rotation = LocalContentRotation.current

    AnimatedContent(
        targetState = icon,
        modifier = modifier.graphicsLayer { rotationZ = rotation() },
        transitionSpec = { crossfade() },
        contentAlignment = Alignment.Center,
    ) { shownIcon ->
        Icon(
            imageVector = shownIcon,
            contentDescription = null,
            tint = tint,
        )
    }
}
