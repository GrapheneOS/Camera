package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme

@Composable
internal fun ViewfinderCancelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val description = stringResource(R.string.cancel)

    OverlayIconButton(
        onClick = onClick,
        icon = Icons.Rounded.Close,
        modifier = modifier.semantics { contentDescription = description },
        enabled = enabled,
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderCancelButtonPreview() {
    CameraPreviewTheme {
        ViewfinderCancelButton(onClick = {})
    }
}
