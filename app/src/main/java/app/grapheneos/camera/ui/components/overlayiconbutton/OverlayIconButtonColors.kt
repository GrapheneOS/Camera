package app.grapheneos.camera.ui.components.overlayiconbutton

import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import app.grapheneos.camera.ui.core.theme.cameraColors

@Immutable
internal data class OverlayIconButtonColors(
    val containerColor: Color,
    val contentColor: Color,
) {

    @Composable
    fun containerColor(enabled: Boolean): Color {
        val colors = iconButtonColors()

        return when {
            enabled -> colors.containerColor
            else -> colors.disabledContainerColor
        }
    }

    @Composable
    fun contentColor(enabled: Boolean): Color {
        val colors = iconButtonColors()

        return when {
            enabled -> colors.contentColor
            else -> colors.disabledContentColor
        }
    }

    @Composable
    private fun iconButtonColors(): IconButtonColors {
        return IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        )
    }

    companion object {
        @Composable
        @ReadOnlyComposable
        fun fromTheme(): OverlayIconButtonColors {
            val cameraColors = MaterialTheme.cameraColors

            return OverlayIconButtonColors(
                containerColor = cameraColors.overlayScrim,
                contentColor = cameraColors.overlay,
            )
        }
    }
}
