package app.grapheneos.camera.di.previewoverlays

import app.grapheneos.camera.ui.previewoverlays.screen.mapper.LevelStateMapper
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.LevelStateMapperImpl
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.ManualUiStateMapper
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.ManualUiStateMapperImpl
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.PreviewOverlaysUiStateMapper
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.PreviewOverlaysUiStateMapperImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class PreviewOverlaysBindsModule {

    @Binds
    @Reusable
    abstract fun bindLevelStateMapper(
        impl: LevelStateMapperImpl,
    ): LevelStateMapper

    @Binds
    @Reusable
    abstract fun bindPreviewOverlaysUiStateMapper(
        impl: PreviewOverlaysUiStateMapperImpl,
    ): PreviewOverlaysUiStateMapper

    @Binds
    @Reusable
    abstract fun bindManualUiStateMapper(
        impl: ManualUiStateMapperImpl,
    ): ManualUiStateMapper
}
