package app.grapheneos.camera.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.data.camera.store.CameraAdjustmentPrefs
import app.grapheneos.camera.data.core.store.PreferenceFiles
import app.grapheneos.camera.data.media.store.MediaPrefs
import app.grapheneos.camera.data.media.store.StoragePrefs
import app.grapheneos.camera.data.settings.store.SettingsPrefs
import app.grapheneos.camera.di.core.DurablePreferences
import app.grapheneos.camera.di.preferences.DurablePreferencesProvidesModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

// Each test gets its own components, but DataStore allows one instance per file in a process.
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [DurablePreferencesProvidesModule::class],
)
internal object ProcessDurablePreferencesModule {

    private val production = DurablePreferencesProvidesModule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val preferenceFiles = production.providePreferenceFiles(context = context)

    private val settingsPrefs by lazy {
        production.provideDurableSettingsPrefs(
            context = context,
            preferenceFiles = preferenceFiles,
        )
    }
    private val storagePrefs by lazy {
        production.provideDurableStoragePrefs(
            context = context,
            preferenceFiles = preferenceFiles,
        )
    }
    private val mediaPrefs by lazy {
        production.provideDurableMediaPrefs(
            context = context,
            preferenceFiles = preferenceFiles,
        )
    }
    private val cameraAdjustmentPrefs by lazy {
        production.provideCameraAdjustmentPrefs(context = context)
    }

    @Provides
    fun providePreferenceFiles(): PreferenceFiles {
        return preferenceFiles
    }

    @Provides
    @DurablePreferences
    fun provideDurableSettingsPrefs(): DataStore<SettingsPrefs> {
        return settingsPrefs
    }

    @Provides
    @DurablePreferences
    fun provideDurableStoragePrefs(): DataStore<StoragePrefs> {
        return storagePrefs
    }

    @Provides
    fun provideDurableMediaPrefs(): DataStore<MediaPrefs> {
        return mediaPrefs
    }

    @Provides
    fun provideCameraAdjustmentPrefs(): DataStore<CameraAdjustmentPrefs> {
        return cameraAdjustmentPrefs
    }
}
