package app.grapheneos.camera.di.sound

import app.grapheneos.camera.domain.sound.usecase.PlayCameraSound
import app.grapheneos.camera.domain.sound.usecase.PlayCameraSoundImpl
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSound
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSoundImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
internal abstract class SoundViewModelBindsModule {

    @Binds
    @Reusable
    abstract fun bindPlayCameraSound(
        impl: PlayCameraSoundImpl,
    ): PlayCameraSound

    @Binds
    @Reusable
    abstract fun bindPlayRecordingStartSound(
        impl: PlayRecordingStartSoundImpl,
    ): PlayRecordingStartSound
}
