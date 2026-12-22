package app.grapheneos.camera.ui.components.zoom

import android.icu.text.DecimalFormat
import android.icu.text.DecimalFormatSymbols
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import java.math.RoundingMode
import java.util.Locale

/**
 * Tenths at most. From 1× they are cut rather than rounded, so a value never shows a stop it has
 * not reached. Below 1× they are rounded, so a camera's minimum reads as its nominal ratio, but
 * never up to 1×.
 */
@Immutable
internal class ZoomFormat(
    locale: Locale,
) {

    private val decimalFormat = DecimalFormat(PATTERN, DecimalFormatSymbols(locale)).apply {
        minimumIntegerDigits = 0
    }

    fun format(value: Float): String {
        val decimal = value.toBigDecimal()
        val tenths = when {
            value >= 1f -> decimal.setScale(1, RoundingMode.DOWN)
            else -> decimal.setScale(1, RoundingMode.HALF_UP).min(LARGEST_TENTH_BELOW_ONE)
        }

        return decimalFormat.format(tenths)
    }

    private companion object {
        private const val PATTERN = "#.#"
        private val LARGEST_TENTH_BELOW_ONE = "0.9".toBigDecimal()
    }
}

@Composable
internal fun rememberZoomFormat(): ZoomFormat {
    val locale = LocalLocale.current.platformLocale

    return remember(locale) { ZoomFormat(locale = locale) }
}
