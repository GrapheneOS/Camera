package app.grapheneos.camera.data.camera.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LensFeatures(
    val isZslSupported: Boolean = false,
    val isVideoStabilizationSupported: Boolean = false,
    val isHdrVideoSupported: Boolean = false,
    val isHighFrameRateSupported: Boolean = false,
    val isUltraHdrSupported: Boolean = false,
    val isHardwareLevelFullOrBetter: Boolean = false,
) : Parcelable
