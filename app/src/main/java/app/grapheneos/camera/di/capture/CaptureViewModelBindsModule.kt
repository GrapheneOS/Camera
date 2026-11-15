package app.grapheneos.camera.di.capture

import app.grapheneos.camera.domain.capture.coordinator.PictureTaker
import app.grapheneos.camera.domain.capture.coordinator.PictureTakerImpl
import app.grapheneos.camera.domain.capture.coordinator.SelfTimer
import app.grapheneos.camera.domain.capture.coordinator.SelfTimerImpl
import app.grapheneos.camera.domain.capture.coordinator.VideoRecorder
import app.grapheneos.camera.domain.capture.coordinator.VideoRecorderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
internal abstract class CaptureViewModelBindsModule {

    @Binds
    @ViewModelScoped
    abstract fun bindVideoRecorder(
        impl: VideoRecorderImpl,
    ): VideoRecorder

    @Binds
    @ViewModelScoped
    abstract fun bindPictureTaker(
        impl: PictureTakerImpl,
    ): PictureTaker

    @Binds
    @ViewModelScoped
    abstract fun bindSelfTimer(
        impl: SelfTimerImpl,
    ): SelfTimer
}
