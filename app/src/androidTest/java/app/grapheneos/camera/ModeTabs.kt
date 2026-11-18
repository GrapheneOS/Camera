package app.grapheneos.camera

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.viewfinder.components.cameraModeLabel

/**
 * Waits until [scenario]'s mode tabs exist. The strip is built only once the vendor extension
 * probes report back, well after the camera binds, so anything that acts on a tab -- or on the
 * fling handlers that read the tab model -- has to wait for both.
 */
fun <A : MainActivity> awaitModeTabs(scenario: ActivityScenario<A>) {
    waitUntil(scenario, "camera is bound") { cameraSession(it).camera != null }
    waitUntil(scenario, "mode tabs are built") {
        it.viewfinder.uiState.value.modeTabs.availableModes.isNotEmpty()
    }
}

internal fun ComposeTestRule.onModeTab(mode: CameraMode): SemanticsNodeInteraction {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val label = context.getString(cameraModeLabel(mode))
    val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    return onNode(hasText(label) and isTab)
}

internal fun ComposeTestRule.modeTabCenterInWindow(mode: CameraMode): Offset {
    return onModeTab(mode).fetchSemanticsNode().boundsInWindow.center
}
