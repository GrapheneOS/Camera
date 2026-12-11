package app.grapheneos.camera.di.accessibility

import app.grapheneos.camera.data.accessibility.repository.RecommendedTimeouts
import app.grapheneos.camera.data.accessibility.repository.RecommendedTimeoutsImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AccessibilityBindsModule {

    @Binds
    @Reusable
    abstract fun bindRecommendedTimeouts(
        impl: RecommendedTimeoutsImpl,
    ): RecommendedTimeouts
}
