package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.ui.components.capturebutton.CaptureButton
import app.grapheneos.camera.ui.components.capturebutton.model.CaptureButtonSize
import app.grapheneos.camera.ui.components.lensswitchbutton.LensSwitchButton
import app.grapheneos.camera.ui.components.shuttercore.model.ShutterCore
import app.grapheneos.camera.ui.components.squarebutton.SquareButtonColors
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.EndButtonUiModel

@Composable
internal fun ShutterRowEndButton(
    button: EndButtonUiModel,
    lensFacing: LensFacing,
    colors: SquareButtonColors,
    onAction: (ViewfinderAction) -> Unit,
) {
    when (button) {
        is EndButtonUiModel.LensSwitch -> {
            val description = stringResource(R.string.flip_camera)

            LensSwitchButton(
                flipped = lensFacing == LensFacing.FRONT,
                onClick = { onAction(CameraAction.LensSwitchClicked) },
                icon = ImageVector.vectorResource(R.drawable.flip_camera),
                modifier = Modifier.semantics { contentDescription = description },
                enabled = button.enabled,
                colors = colors,
            )
        }

        EndButtonUiModel.Snapshot -> {
            val description = stringResource(R.string.capture)

            CaptureButton(
                onClick = { onAction(CaptureAction.ShutterClicked) },
                core = ShutterCore.Disc,
                modifier = Modifier.semantics { contentDescription = description },
                size = CaptureButtonSize.Small,
                colors = captureButtonColors(colors),
            )
        }

        EndButtonUiModel.PlayResult -> ShutterRowIconButton(
            icon = Icons.Rounded.PlayArrow,
            description = R.string.play_preview,
            colors = colors,
            onClick = { onAction(CaptureAction.PlayResultClicked) },
        )
    }
}
