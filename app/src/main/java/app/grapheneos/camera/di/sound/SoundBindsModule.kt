package app.grapheneos.camera.di.sound

import app.grapheneos.camera.data.sound.player.CameraSoundPlayer
import app.grapheneos.camera.data.sound.player.CameraSoundPlayerImpl
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSound
import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSoundImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SoundBindsModule {

    @Binds
    @Singleton
    abstract fun bindCameraSoundPlayer(
        impl: CameraSoundPlayerImpl,
    ): CameraSoundPlayer

    @Binds
    @Reusable
    abstract fun bindPlayRecordingStartSound(
        impl: PlayRecordingStartSoundImpl,
    ): PlayRecordingStartSound
}
