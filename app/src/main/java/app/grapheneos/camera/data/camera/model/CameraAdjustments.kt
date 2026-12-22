package app.grapheneos.camera.data.camera.model

import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot

data class CameraAdjustments(
    val byLens: Map<LensFacing, LensAdjustments> = emptyMap(),
    val byExtensionMode: Map<ModeSlot, LensAdjustments> = emptyMap(),
) {

    fun of(slot: ModeSlot): LensAdjustments {
        return byExtensionMode[slot] ?: byLens[slot.lensFacing] ?: LensAdjustments()
    }

    fun withCamera(
        slot: ModeSlot,
        adjustments: LensAdjustments,
    ): CameraAdjustments {
        return when (slot.mode.extensionMode) {
            null -> copy(byLens = byLens + (slot.lensFacing to adjustments))
            else -> copy(byExtensionMode = byExtensionMode + (slot to adjustments))
        }
    }
}
