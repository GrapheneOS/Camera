package app.grapheneos.camera.di

import app.grapheneos.camera.di.sound.SoundViewModelBindsModule
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSoundImpl
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSound
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSoundImpl
import dagger.Module
import dagger.Provides
import dagger.Reusable
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.testing.TestInstallIn

@Module
@TestInstallIn(
    components = [ViewModelComponent::class],
    replaces = [SoundViewModelBindsModule::class],
)
internal object ReplaceableSoundModule {

    @Provides
    @Reusable
    fun providePlayCameraSound(
        impl: PlayCameraSoundImpl,
    ): PlayCameraSound {
        return impl
    }

    @Provides
    @Reusable
    fun providePlayRecordingStartSound(
        sound: PlayRecordingStartSoundImpl,
        replacement: RecordingStartSoundReplacement,
    ): PlayRecordingStartSound {
        return object : PlayRecordingStartSound {
            override suspend fun invoke() {
                val playing = replacement.sound ?: sound

                playing()
            }
        }
    }
}
