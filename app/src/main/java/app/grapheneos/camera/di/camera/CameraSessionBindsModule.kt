package app.grapheneos.camera.di.camera

import app.grapheneos.camera.data.camera.session.CameraExtensions
import app.grapheneos.camera.data.camera.session.CameraExtensionsImpl
import app.grapheneos.camera.data.camera.session.CameraSession
import app.grapheneos.camera.data.camera.session.CameraSessionImpl
import app.grapheneos.camera.data.camera.session.ExposureControl
import app.grapheneos.camera.data.camera.session.ExposureControlImpl
import app.grapheneos.camera.data.camera.session.ExtensionUsability
import app.grapheneos.camera.data.camera.session.ExtensionUsabilityImpl
import app.grapheneos.camera.data.camera.session.FocusControl
import app.grapheneos.camera.data.camera.session.FocusControlImpl
import app.grapheneos.camera.data.camera.session.ManualControl
import app.grapheneos.camera.data.camera.session.ManualControlImpl
import app.grapheneos.camera.data.camera.session.SceneLightControl
import app.grapheneos.camera.data.camera.session.SceneLightControlImpl
import app.grapheneos.camera.data.camera.session.VideoRecordingSession
import app.grapheneos.camera.data.camera.session.VideoRecordingSessionImpl
import app.grapheneos.camera.data.camera.session.ZoomControl
import app.grapheneos.camera.data.camera.session.ZoomControlImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.scopes.ActivityRetainedScoped

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class CameraSessionBindsModule {

    @Binds
    @ActivityRetainedScoped
    abstract fun bindCameraExtensions(
        impl: CameraExtensionsImpl,
    ): CameraExtensions

    @Binds
    @ActivityRetainedScoped
    abstract fun bindCameraSession(
        impl: CameraSessionImpl,
    ): CameraSession

    @Binds
    @ActivityRetainedScoped
    abstract fun bindExposureControl(
        impl: ExposureControlImpl,
    ): ExposureControl

    @Binds
    @ActivityRetainedScoped
    abstract fun bindExtensionUsability(
        impl: ExtensionUsabilityImpl,
    ): ExtensionUsability

    @Binds
    @ActivityRetainedScoped
    abstract fun bindFocusControl(
        impl: FocusControlImpl,
    ): FocusControl

    @Binds
    @ActivityRetainedScoped
    abstract fun bindManualControl(
        impl: ManualControlImpl,
    ): ManualControl

    @Binds
    @ActivityRetainedScoped
    abstract fun bindSceneLightControl(
        impl: SceneLightControlImpl,
    ): SceneLightControl

    @Binds
    @ActivityRetainedScoped
    abstract fun bindVideoRecordingSession(
        impl: VideoRecordingSessionImpl,
    ): VideoRecordingSession

    @Binds
    @ActivityRetainedScoped
    abstract fun bindZoomControl(
        impl: ZoomControlImpl,
    ): ZoomControl
}
