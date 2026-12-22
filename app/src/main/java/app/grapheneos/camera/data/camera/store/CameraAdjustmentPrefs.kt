package app.grapheneos.camera.data.camera.store

import androidx.datastore.core.Serializer
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.store.JsonPreferenceSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CameraAdjustmentPrefs(
    @SerialName("lenses")
    val lenses: StoredCameraAdjustments = StoredCameraAdjustments(),
    @SerialName("modes")
    val modes: Map<String, StoredCameraAdjustments> = emptyMap(),
)

@Serializable
internal data class StoredCameraAdjustments(
    @SerialName("front")
    val front: StoredLensAdjustments? = null,
    @SerialName("back")
    val back: StoredLensAdjustments? = null,
) {

    fun lens(lensFacing: LensFacing): StoredLensAdjustments? {
        return when (lensFacing) {
            LensFacing.FRONT -> front
            LensFacing.BACK -> back
        }
    }
}

@Serializable
internal data class StoredLensAdjustments(
    @SerialName("exposure_adjustable")
    val isExposureAdjustable: Boolean = false,
)

internal val cameraAdjustmentPrefsSerializer: Serializer<CameraAdjustmentPrefs> =
    JsonPreferenceSerializer(
        serializer = CameraAdjustmentPrefs.serializer(),
        defaultValue = CameraAdjustmentPrefs(),
    )
