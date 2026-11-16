package app.grapheneos.camera.data.camera.model

import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.VideoQuality

// Every setting that reaches a probed SessionConfig has to appear in the key, as with
// SnapshotProbeKey.
data class QuickVideoProbeKey(
    val lensFacing: LensFacing,
    val extensionMode: ExtensionMode?,
    val videoQuality: VideoQuality,
    val aspectRatio: AspectRatio,
    val captureMode: CaptureMode,
    val selectHighestResolution: Boolean,
    val ultraHdr: Boolean,
) : CameraProbeKey<QuickVideoSupport>
