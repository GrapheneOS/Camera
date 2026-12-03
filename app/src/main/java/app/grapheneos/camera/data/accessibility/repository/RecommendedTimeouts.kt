package app.grapheneos.camera.data.accessibility.repository

import android.view.accessibility.AccessibilityManager
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal fun interface RecommendedTimeouts {

    fun forControls(timeout: Duration): Duration
}

internal class RecommendedTimeoutsImpl @Inject constructor(
    private val accessibilityManager: AccessibilityManager,
) : RecommendedTimeouts {

    override fun forControls(timeout: Duration): Duration {
        return accessibilityManager
            .getRecommendedTimeoutMillis(
                timeout.inWholeMilliseconds.toInt(),
                AccessibilityManager.FLAG_CONTENT_CONTROLS,
            )
            .milliseconds
    }
}
