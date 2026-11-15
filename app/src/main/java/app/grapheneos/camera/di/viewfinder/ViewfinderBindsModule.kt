package app.grapheneos.camera.di.viewfinder

import app.grapheneos.camera.ui.viewfinder.screen.mapper.CameraBindSettingsMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.CameraBindSettingsMapperImpl
import app.grapheneos.camera.ui.viewfinder.screen.mapper.SwipeOutcomeMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.SwipeOutcomeMapperImpl
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderInteractionsMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderInteractionsMapperImpl
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderUiStateMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderUiStateMapperImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ViewfinderBindsModule {

    @Binds
    @Reusable
    abstract fun bindViewfinderUiStateMapper(
        impl: ViewfinderUiStateMapperImpl,
    ): ViewfinderUiStateMapper

    @Binds
    @Reusable
    abstract fun bindCameraBindSettingsMapper(
        impl: CameraBindSettingsMapperImpl,
    ): CameraBindSettingsMapper

    @Binds
    @Reusable
    abstract fun bindSwipeOutcomeMapper(
        impl: SwipeOutcomeMapperImpl,
    ): SwipeOutcomeMapper

    @Binds
    @Reusable
    abstract fun bindViewfinderInteractionsMapper(
        impl: ViewfinderInteractionsMapperImpl,
    ): ViewfinderInteractionsMapper
}
