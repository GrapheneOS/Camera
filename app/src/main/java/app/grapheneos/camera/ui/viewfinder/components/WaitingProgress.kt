package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.grapheneos.camera.ui.components.progress.model.RingProgress
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private val WAITING_INDICATOR_DELAY = 200.milliseconds

@Composable
internal fun rememberWaitingProgress(isWaiting: Boolean): RingProgress {
    var showsProgress by remember(isWaiting) { mutableStateOf(false) }

    LaunchedEffect(isWaiting) {
        if (isWaiting) {
            delay(WAITING_INDICATOR_DELAY)
            showsProgress = true
        }
    }

    return when {
        showsProgress -> RingProgress.Indeterminate
        else -> RingProgress.None
    }
}
