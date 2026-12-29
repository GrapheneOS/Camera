package app.grapheneos.camera.ui.components.sheet

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

@Immutable
internal data class SheetHandleColors(
    val handleColor: Color,
) {

    companion object {
        @Composable
        @ReadOnlyComposable
        fun fromTheme(): SheetHandleColors {
            return SheetHandleColors(
                handleColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
