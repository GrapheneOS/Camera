package app.grapheneos.camera.data.camera.session

import androidx.annotation.VisibleForTesting
import androidx.camera.lifecycle.ProcessCameraProvider
import app.grapheneos.camera.data.camera.model.CameraProbeKey
import javax.inject.Inject

/** What the camera answered to a probe, for as long as the camera stack that answered lasts. */
interface CameraProbeCache {

    @get:VisibleForTesting
    val probedKeys: List<CameraProbeKey<*>>

    fun isProbedThrough(provider: ProcessCameraProvider): Boolean

    fun adopt(provider: ProcessCameraProvider)

    fun <V : Any> getOrProbe(
        key: CameraProbeKey<V>,
        probe: () -> V,
    ): V

    operator fun <V : Any> set(
        key: CameraProbeKey<V>,
        verdict: V,
    )

    @VisibleForTesting
    fun clear()
}

internal class CameraProbeCacheImpl @Inject constructor() : CameraProbeCache {

    // A cache hit and a repeated probe reach the same verdict, so this is the only thing that
    // tells them apart from the outside.
    override val probedKeys = mutableListOf<CameraProbeKey<*>>()

    private val verdicts = HashMap<CameraProbeKey<*>, Any>()

    // The provider the verdicts above were probed through. A different instance means the
    // camera stack was reinitialized and none of them describe it anymore.
    private var probedProvider: ProcessCameraProvider? = null

    override fun isProbedThrough(provider: ProcessCameraProvider): Boolean {
        return probedProvider === provider
    }

    override fun adopt(provider: ProcessCameraProvider) {
        verdicts.clear()
        probedKeys.clear()
        probedProvider = provider
    }

    // Only set() and this store a verdict, each under a key whose type parameter is the
    // verdict's type.
    @Suppress("UNCHECKED_CAST")
    override fun <V : Any> getOrProbe(
        key: CameraProbeKey<V>,
        probe: () -> V,
    ): V {
        return verdicts.getOrPut(key) {
            probedKeys += key
            probe()
        } as V
    }

    override fun <V : Any> set(
        key: CameraProbeKey<V>,
        verdict: V,
    ) {
        verdicts[key] = verdict
    }

    override fun clear() {
        verdicts.clear()
        probedKeys.clear()
    }
}
