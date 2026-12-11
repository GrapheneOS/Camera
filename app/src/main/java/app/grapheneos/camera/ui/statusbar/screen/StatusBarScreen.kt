package app.grapheneos.camera.ui.statusbar.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.statusbar.components.StatusBar

@Composable
internal fun StatusBarScreen(
    screenModel: StatusBarScreenModel,
    enabled: Boolean,
    onItemClick: (QuickSetting) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()

    StatusBar(
        items = uiState.items,
        enabled = enabled,
        onItemClick = onItemClick,
        modifier = modifier,
    )
}
