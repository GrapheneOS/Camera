package app.grapheneos.camera.ui.viewfinder.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.components.squarebutton.SquareMarkButton
import app.grapheneos.camera.ui.components.squarebutton.model.SquareButtonMark

@Composable
internal fun ShutterRowIconButton(
    icon: ImageVector,
    @StringRes description: Int,
    colors: SquareButtonColors,
    onClick: () -> Unit,
) {
    val label = stringResource(description)

    SquareMarkButton(
        onClick = onClick,
        mark = SquareButtonMark.Icon(icon = icon),
        modifier = Modifier.semantics { contentDescription = label },
        colors = colors,
    )
}
