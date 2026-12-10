package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.pillselector.PillSelectorColors
import app.grapheneos.camera.ui.components.segmentedicontoggle.SegmentedIconToggle
import app.grapheneos.camera.ui.components.segmentedicontoggle.model.SegmentedIconToggleOption
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme

@Composable
internal fun ViewfinderModeGroupToggle(
    selected: ModeGroup,
    onSelected: (ModeGroup) -> Unit,
    modifier: Modifier = Modifier,
    buttonColors: OverlayIconButtonColors = OverlayIconButtonColors.fromTheme(),
    enabled: Boolean = true,
) {
    val options = ModeGroup.entries.map { group ->
        SegmentedIconToggleOption(
            icon = modeGroupIcon(group),
            contentDescription = stringResource(modeGroupLabel(group)),
        )
    }

    SegmentedIconToggle(
        options = options,
        selectedIndex = ModeGroup.entries.indexOf(selected),
        onOptionSelected = { index -> onSelected(ModeGroup.entries[index]) },
        modifier = modifier,
        enabled = enabled,
        colors = PillSelectorColors.fromTheme().copy(
            containerColor = buttonColors.containerColor,
            contentColor = buttonColors.contentColor,
        ),
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderModeGroupTogglePreview() {
    CameraPreviewTheme {
        ViewfinderModeGroupToggle(
            selected = ModeGroup.PHOTO,
            onSelected = {},
        )
    }
}
