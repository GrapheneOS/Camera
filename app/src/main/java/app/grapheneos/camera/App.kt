package app.grapheneos.camera

import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.DefaultDispatcher
import app.grapheneos.camera.domain.capture.usecase.DeleteStalePendingRecordings
import app.grapheneos.camera.domain.gallery.usecase.FinishInterruptedDeletions
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class App : CameraApplication() {

    @Inject
    internal lateinit var deleteStalePendingRecordings: DeleteStalePendingRecordings

    @Inject
    internal lateinit var finishInterruptedDeletions: FinishInterruptedDeletions

    @Inject
    @ApplicationScope
    internal lateinit var applicationScope: CoroutineScope

    @Inject
    @DefaultDispatcher
    internal lateinit var defaultDispatcher: CoroutineDispatcher

    override fun onCreate() {
        super.onCreate()

        applicationScope.launch(defaultDispatcher) {
            deleteStalePendingRecordings()
            finishInterruptedDeletions()
        }
    }
}
