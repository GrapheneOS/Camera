package app.grapheneos.camera.di.camera

import app.grapheneos.camera.data.camera.mapper.CameraAdjustmentsMapper
import app.grapheneos.camera.data.camera.mapper.CameraAdjustmentsMapperImpl
import app.grapheneos.camera.data.camera.mapper.CameraFlashMapper
import app.grapheneos.camera.data.camera.mapper.CameraFlashMapperImpl
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapper
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapperImpl
import app.grapheneos.camera.data.camera.mapper.CameraXStateMapper
import app.grapheneos.camera.data.camera.mapper.CameraXStateMapperImpl
import app.grapheneos.camera.data.camera.mapper.ManualRequestMapper
import app.grapheneos.camera.data.camera.mapper.ManualRequestMapperImpl
import app.grapheneos.camera.data.camera.mapper.RecordingEventMapper
import app.grapheneos.camera.data.camera.mapper.RecordingEventMapperImpl
import app.grapheneos.camera.data.camera.mapper.VideoQualityFeatureMapper
import app.grapheneos.camera.data.camera.mapper.VideoQualityFeatureMapperImpl
import app.grapheneos.camera.data.camera.mapper.VideoQualityMapper
import app.grapheneos.camera.data.camera.mapper.VideoQualityMapperImpl
import app.grapheneos.camera.data.camera.mapper.WhiteBalanceMapper
import app.grapheneos.camera.data.camera.mapper.WhiteBalanceMapperImpl
import app.grapheneos.camera.data.camera.repository.CameraAdjustmentRepository
import app.grapheneos.camera.data.camera.repository.CameraAdjustmentRepositoryImpl
import app.grapheneos.camera.data.camera.repository.CameraProviderSource
import app.grapheneos.camera.data.camera.repository.CameraProviderSourceImpl
import app.grapheneos.camera.data.camera.repository.ExtensionAvailabilityRepository
import app.grapheneos.camera.data.camera.repository.ExtensionAvailabilityRepositoryImpl
import app.grapheneos.camera.data.camera.session.BoundCameraFactory
import app.grapheneos.camera.data.camera.session.BoundCameraFactoryImpl
import app.grapheneos.camera.data.camera.session.CameraAdjustmentSupport
import app.grapheneos.camera.data.camera.session.CameraAdjustmentSupportImpl
import app.grapheneos.camera.data.camera.session.CameraFeatureSupport
import app.grapheneos.camera.data.camera.session.CameraFeatureSupportImpl
import app.grapheneos.camera.data.camera.session.CameraProbeCache
import app.grapheneos.camera.data.camera.session.CameraProbeCacheImpl
import app.grapheneos.camera.data.camera.session.CameraSessionPlanFactory
import app.grapheneos.camera.data.camera.session.CameraSessionPlanFactoryImpl
import app.grapheneos.camera.data.camera.session.CaptureOptionsWriter
import app.grapheneos.camera.data.camera.session.CaptureOptionsWriterImpl
import app.grapheneos.camera.data.camera.session.ExtensionProbe
import app.grapheneos.camera.data.camera.session.ExtensionProbeImpl
import app.grapheneos.camera.data.camera.session.FeatureCombinationSupport
import app.grapheneos.camera.data.camera.session.FeatureCombinationSupportImpl
import app.grapheneos.camera.data.camera.session.FeatureGroupRequestResolver
import app.grapheneos.camera.data.camera.session.FeatureGroupRequestResolverImpl
import app.grapheneos.camera.data.camera.session.HighFrameRateSupportResolver
import app.grapheneos.camera.data.camera.session.HighFrameRateSupportResolverImpl
import app.grapheneos.camera.data.camera.session.InVideoSnapshotSupportResolver
import app.grapheneos.camera.data.camera.session.InVideoSnapshotSupportResolverImpl
import app.grapheneos.camera.data.camera.session.JpegExtractor
import app.grapheneos.camera.data.camera.session.JpegExtractorImpl
import app.grapheneos.camera.data.camera.session.LensZoomRatioReader
import app.grapheneos.camera.data.camera.session.LensZoomRatioReaderImpl
import app.grapheneos.camera.data.camera.session.LowLightBoostSupport
import app.grapheneos.camera.data.camera.session.LowLightBoostSupportImpl
import app.grapheneos.camera.data.camera.session.ManualSupport
import app.grapheneos.camera.data.camera.session.ManualSupportImpl
import app.grapheneos.camera.data.camera.session.MeteringTracker
import app.grapheneos.camera.data.camera.session.MeteringTrackerImpl
import app.grapheneos.camera.data.camera.session.PhotoResolutionSupport
import app.grapheneos.camera.data.camera.session.PhotoResolutionSupportImpl
import app.grapheneos.camera.data.camera.session.QuickVideoSupportProbe
import app.grapheneos.camera.data.camera.session.QuickVideoSupportProbeImpl
import app.grapheneos.camera.data.camera.session.SnapshotSupportProbe
import app.grapheneos.camera.data.camera.session.SnapshotSupportProbeImpl
import app.grapheneos.camera.data.camera.session.VideoBitrateSupport
import app.grapheneos.camera.data.camera.session.VideoBitrateSupportImpl
import app.grapheneos.camera.data.camera.session.VideoQualitySupport
import app.grapheneos.camera.data.camera.session.VideoQualitySupportImpl
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapper
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapperImpl
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapper
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapperImpl
import app.grapheneos.camera.domain.camera.usecase.ResolveAvailableModes
import app.grapheneos.camera.domain.camera.usecase.ResolveAvailableModesImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class CameraBindsModule {

    @Binds
    @Singleton
    abstract fun bindExtensionAvailabilityRepository(
        impl: ExtensionAvailabilityRepositoryImpl,
    ): ExtensionAvailabilityRepository

    @Binds
    @Singleton
    abstract fun bindCameraAdjustmentRepository(
        impl: CameraAdjustmentRepositoryImpl,
    ): CameraAdjustmentRepository

    @Binds
    @Reusable
    abstract fun bindCameraProviderSource(
        impl: CameraProviderSourceImpl,
    ): CameraProviderSource

    @Binds
    @Reusable
    abstract fun bindFeatureCombinationSupport(
        impl: FeatureCombinationSupportImpl,
    ): FeatureCombinationSupport

    @Binds
    @Reusable
    abstract fun bindPhotoResolutionSupport(
        impl: PhotoResolutionSupportImpl,
    ): PhotoResolutionSupport

    @Binds
    @Reusable
    abstract fun bindLensZoomRatioReader(
        impl: LensZoomRatioReaderImpl,
    ): LensZoomRatioReader

    @Binds
    @Reusable
    abstract fun bindLowLightBoostSupport(
        impl: LowLightBoostSupportImpl,
    ): LowLightBoostSupport

    @Binds
    @Reusable
    abstract fun bindVideoBitrateSupport(
        impl: VideoBitrateSupportImpl,
    ): VideoBitrateSupport

    @Binds
    @Reusable
    abstract fun bindCameraAdjustmentSupport(
        impl: CameraAdjustmentSupportImpl,
    ): CameraAdjustmentSupport

    @Binds
    @Reusable
    abstract fun bindCameraFeatureSupport(
        impl: CameraFeatureSupportImpl,
    ): CameraFeatureSupport

    @Binds
    @Reusable
    abstract fun bindCameraAdjustmentsMapper(
        impl: CameraAdjustmentsMapperImpl,
    ): CameraAdjustmentsMapper

    @Binds
    @Reusable
    abstract fun bindCameraFlashMapper(
        impl: CameraFlashMapperImpl,
    ): CameraFlashMapper

    @Binds
    @Reusable
    abstract fun bindVideoQualityMapper(
        impl: VideoQualityMapperImpl,
    ): VideoQualityMapper

    @Binds
    @Reusable
    abstract fun bindCameraXConstantsMapper(
        impl: CameraXConstantsMapperImpl,
    ): CameraXConstantsMapper

    @Binds
    @Reusable
    abstract fun bindCameraXStateMapper(
        impl: CameraXStateMapperImpl,
    ): CameraXStateMapper

    @Binds
    @Reusable
    abstract fun bindRecordingEventMapper(
        impl: RecordingEventMapperImpl,
    ): RecordingEventMapper

    @Binds
    @Reusable
    abstract fun bindVideoQualityFeatureMapper(
        impl: VideoQualityFeatureMapperImpl,
    ): VideoQualityFeatureMapper

    @Binds
    @Reusable
    abstract fun bindZoomPresetsMapper(
        impl: ZoomPresetsMapperImpl,
    ): ZoomPresetsMapper

    @Binds
    @Reusable
    abstract fun bindBoundCameraFactory(
        impl: BoundCameraFactoryImpl,
    ): BoundCameraFactory

    @Binds
    @Reusable
    abstract fun bindCameraSessionPlanFactory(
        impl: CameraSessionPlanFactoryImpl,
    ): CameraSessionPlanFactory

    @Binds
    @Reusable
    abstract fun bindResolveAvailableModes(
        impl: ResolveAvailableModesImpl,
    ): ResolveAvailableModes

    @Binds
    @Reusable
    abstract fun bindInVideoSnapshotSupportResolver(
        impl: InVideoSnapshotSupportResolverImpl,
    ): InVideoSnapshotSupportResolver

    @Binds
    @Reusable
    abstract fun bindVideoQualitySupport(
        impl: VideoQualitySupportImpl,
    ): VideoQualitySupport

    @Binds
    @Reusable
    abstract fun bindExtensionProbe(
        impl: ExtensionProbeImpl,
    ): ExtensionProbe

    @Binds
    @Reusable
    abstract fun bindSnapshotSupportProbe(
        impl: SnapshotSupportProbeImpl,
    ): SnapshotSupportProbe

    @Binds
    @Reusable
    abstract fun bindJpegExtractor(
        impl: JpegExtractorImpl,
    ): JpegExtractor

    @Binds
    @Singleton
    abstract fun bindCameraProbeCache(
        impl: CameraProbeCacheImpl,
    ): CameraProbeCache

    @Binds
    @Reusable
    abstract fun bindQuickVideoSupportProbe(
        impl: QuickVideoSupportProbeImpl,
    ): QuickVideoSupportProbe

    @Binds
    @Reusable
    abstract fun bindFeatureGroupRequestResolver(
        impl: FeatureGroupRequestResolverImpl,
    ): FeatureGroupRequestResolver

    @Binds
    @Reusable
    abstract fun bindHighFrameRateSupportResolver(
        impl: HighFrameRateSupportResolverImpl,
    ): HighFrameRateSupportResolver

    @Binds
    @Reusable
    abstract fun bindCaptureOptionsWriter(
        impl: CaptureOptionsWriterImpl,
    ): CaptureOptionsWriter

    @Binds
    @Reusable
    abstract fun bindManualRequestMapper(
        impl: ManualRequestMapperImpl,
    ): ManualRequestMapper

    @Binds
    @Reusable
    abstract fun bindManualSupport(
        impl: ManualSupportImpl,
    ): ManualSupport

    @Binds
    abstract fun bindMeteringTracker(
        impl: MeteringTrackerImpl,
    ): MeteringTracker

    @Binds
    @Reusable
    abstract fun bindWhiteBalanceMapper(
        impl: WhiteBalanceMapperImpl,
    ): WhiteBalanceMapper

    @Binds
    @Reusable
    abstract fun bindManualStopsMapper(
        impl: ManualStopsMapperImpl,
    ): ManualStopsMapper
}
