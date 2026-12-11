package app.grapheneos.camera.data.camera.mapper

import app.grapheneos.camera.data.camera.model.CameraAdjustments
import app.grapheneos.camera.data.camera.model.LensAdjustments
import app.grapheneos.camera.data.camera.store.CameraAdjustmentPrefs
import app.grapheneos.camera.data.camera.store.StoredCameraAdjustments
import app.grapheneos.camera.data.camera.store.StoredLensAdjustments
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.store.storedModeName
import javax.inject.Inject

internal interface CameraAdjustmentsMapper {

    fun map(prefs: CameraAdjustmentPrefs): CameraAdjustments

    fun map(adjustments: CameraAdjustments): CameraAdjustmentPrefs
}

internal class CameraAdjustmentsMapperImpl @Inject constructor() : CameraAdjustmentsMapper {

    override fun map(prefs: CameraAdjustmentPrefs): CameraAdjustments {
        val byExtensionMode = CameraMode.entries.flatMap { mode ->
            val stored = prefs.modes[storedModeName(mode)] ?: StoredCameraAdjustments()

            LensFacing.entries.mapNotNull { lensFacing ->
                val slot = ModeSlot(
                    mode = mode,
                    lensFacing = lensFacing,
                )

                stored.lens(lensFacing)?.let { lens -> slot to adjustmentsOf(lens) }
            }
        }
        val byLens = LensFacing.entries.mapNotNull { lensFacing ->
            prefs.lenses.lens(lensFacing)?.let { lens -> lensFacing to adjustmentsOf(lens) }
        }

        return CameraAdjustments(
            byLens = byLens.toMap(),
            byExtensionMode = byExtensionMode.toMap(),
        )
    }

    override fun map(adjustments: CameraAdjustments): CameraAdjustmentPrefs {
        val extensionModes = adjustments.byExtensionMode.keys.map { slot -> slot.mode }.toSet()

        return CameraAdjustmentPrefs(
            lenses = stored { lensFacing -> adjustments.byLens[lensFacing] },
            modes = extensionModes.associate { mode ->
                storedModeName(mode) to stored { lensFacing ->
                    val slot = ModeSlot(
                        mode = mode,
                        lensFacing = lensFacing,
                    )

                    adjustments.byExtensionMode[slot]
                }
            },
        )
    }

    private fun stored(lens: (LensFacing) -> LensAdjustments?): StoredCameraAdjustments {
        return StoredCameraAdjustments(
            front = lens(LensFacing.FRONT)?.let { adjustments -> stored(adjustments) },
            back = lens(LensFacing.BACK)?.let { adjustments -> stored(adjustments) },
        )
    }

    private fun stored(adjustments: LensAdjustments): StoredLensAdjustments {
        return StoredLensAdjustments(isExposureAdjustable = adjustments.isExposureAdjustable)
    }

    private fun adjustmentsOf(stored: StoredLensAdjustments): LensAdjustments {
        return LensAdjustments(isExposureAdjustable = stored.isExposureAdjustable)
    }
}
