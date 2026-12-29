package app.grapheneos.camera.di.camerabinding

import app.grapheneos.camera.ui.camerabinding.CameraBindingFactory
import app.grapheneos.camera.ui.camerabinding.CameraBindingFactoryImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
internal abstract class CameraBindingBindsModule {

    @Binds
    @Reusable
    abstract fun bindCameraBindingFactory(
        impl: CameraBindingFactoryImpl,
    ): CameraBindingFactory
}
