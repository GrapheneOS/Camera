package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraInfo
import androidx.camera.core.ImageCapture
import androidx.camera.core.SessionConfig
import androidx.camera.core.UseCase
import app.grapheneos.camera.data.camera.model.FeatureGroupRequest
import app.grapheneos.camera.data.camera.model.InVideoSnapshotSupport
import app.grapheneos.camera.data.camera.model.PhotoBindSettings
import app.grapheneos.camera.data.camera.model.SnapshotProbeKey
import app.grapheneos.camera.data.camera.model.VideoBindSettings
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject

interface SnapshotSupportProbe {

    /** Null when the camera could not be asked at all. */
    fun support(
        cameraInfo: CameraInfo?,
        lensFacing: LensFacing,
        video: VideoBindSettings,
        photo: PhotoBindSettings,
        featureGroup: FeatureGroupRequest,
        useCases: List<UseCase>,
        snapshotUseCase: ImageCapture,
    ): InVideoSnapshotSupport?
}

internal class SnapshotSupportProbeImpl @Inject constructor(
    private val inVideoSnapshotSupportResolver: InVideoSnapshotSupportResolver,
    private val cameraProbeCache: CameraProbeCache,
) : SnapshotSupportProbe {

    // Not every camera can run video, photo and preview at once. Ask before binding rather
    // than binding and retrying without the photo use case when it throws: an
    // IllegalArgumentException from bindToLifecycle() carries no indication of which
    // constraint was violated, so the retry could not tell "this camera can't do video plus
    // photo" apart from any other misconfiguration, and would answer both by silently
    // dropping in-video snapshots. A genuine bug then looked like a missing feature. This
    // asks the specific question, and leaves unexpected exceptions to surface as failures.
    //
    // Asking costs 80-140 ms, because the camera service resolves the whole feature group to
    // answer it, so the verdict is cached (CameraProbeCache) and every entry into video mode
    // after the first is free.
    override fun support(
        cameraInfo: CameraInfo?,
        lensFacing: LensFacing,
        video: VideoBindSettings,
        photo: PhotoBindSettings,
        featureGroup: FeatureGroupRequest,
        useCases: List<UseCase>,
        snapshotUseCase: ImageCapture,
    ): InVideoSnapshotSupport? {
        if (cameraInfo == null) return null

        val requested = featureGroup as? FeatureGroupRequest.Requested
        val key = SnapshotProbeKey(
            lensFacing = lensFacing,
            videoQuality = video.quality,
            usesFeatureGroup = requested != null,
            hdrVideo = requested?.hdr == true,
            highFrameRate = requested?.highFrameRate == true,
            captureMode = photo.captureMode,
            selectHighestResolution = photo.selectHighestResolution,
        )

        return cameraProbeCache.getOrProbe(key) {
            inVideoSnapshotSupportResolver.resolve(
                featuresByPriority = featureGroup.chosenFeatures(),
                probe = { withSnapshots, features ->
                    val probedUseCases = when {
                        withSnapshots -> useCases
                        else -> useCases - snapshotUseCase
                    }

                    cameraInfo.isSessionConfigSupported(
                        SessionConfig(
                            useCases = probedUseCases,
                            requiredFeatureGroup = features,
                        )
                    )
                },
            )
        }
    }
}
