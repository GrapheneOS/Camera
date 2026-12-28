package app.grapheneos.camera.ui.components.sheet.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class SheetLayout(
    val closedTop: Float = 0f,
    val openTop: Float = 0f,
    val expandedTop: Float = 0f,
    val canExpand: Boolean = false,
) {

    /** Whether the expanded sheet is as high as it may get. */
    val expandsFully: Boolean
        get() = canExpand && expandedTop == 0f
}
