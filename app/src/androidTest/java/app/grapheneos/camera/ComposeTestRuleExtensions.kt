package app.grapheneos.camera

import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry

internal fun ComposeTestRule.onNodeWithContentDescription(
    @StringRes descriptionId: Int,
): SemanticsNodeInteraction {
    val context = InstrumentationRegistry.getInstrumentation().targetContext

    return onNodeWithContentDescription(context.getString(descriptionId))
}
