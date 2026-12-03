package app.grapheneos.camera.ui.mediaviewer.components.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.intl.Locale
import app.grapheneos.camera.R
import java.text.NumberFormat

private const val SPEED_FRACTION_DIGITS = 2

@Composable
internal fun playbackSpeedLabel(speed: Float): String {
    val locale = Locale.current
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale.platformLocale).apply {
            maximumFractionDigits = SPEED_FRACTION_DIGITS
        }
    }

    return stringResource(R.string.playback_speed_value, format.format(speed))
}
