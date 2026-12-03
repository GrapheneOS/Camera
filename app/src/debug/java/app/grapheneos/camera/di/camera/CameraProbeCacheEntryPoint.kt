package app.grapheneos.camera.di.camera

import app.grapheneos.camera.data.camera.session.CameraProbeCache
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface CameraProbeCacheEntryPoint {
    fun cameraProbeCache(): CameraProbeCache
}
