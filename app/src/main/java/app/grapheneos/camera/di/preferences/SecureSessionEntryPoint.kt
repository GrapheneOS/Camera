package app.grapheneos.camera.di.preferences

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SecureSessionEntryPoint {
    fun secureSessionPreferences(): SecureSessionPreferences
}
