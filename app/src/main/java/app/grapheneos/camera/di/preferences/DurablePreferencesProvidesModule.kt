package app.grapheneos.camera.di.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import app.grapheneos.camera.data.camera.store.CameraAdjustmentPrefs
import app.grapheneos.camera.data.camera.store.cameraAdjustmentPrefsSerializer
import app.grapheneos.camera.data.core.store.PreferenceFiles
import app.grapheneos.camera.data.media.store.MediaPrefs
import app.grapheneos.camera.data.media.store.MediaPrefsMigration
import app.grapheneos.camera.data.media.store.StoragePrefs
import app.grapheneos.camera.data.media.store.StoragePrefsMigration
import app.grapheneos.camera.data.media.store.mediaPrefsSerializer
import app.grapheneos.camera.data.media.store.storagePrefsSerializer
import app.grapheneos.camera.data.settings.store.SettingsPrefs
import app.grapheneos.camera.data.settings.store.SettingsPrefsMigration
import app.grapheneos.camera.data.settings.store.settingsPrefsSerializer
import app.grapheneos.camera.di.core.DurablePreferences
import dagger.Module
import dagger.Provides
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal class DurablePreferencesProvidesModule {

    @Provides
    @Reusable
    fun providePreferenceFiles(
        @ApplicationContext context: Context,
    ): PreferenceFiles {
        return object : PreferenceFiles {

            override fun open(name: String): SharedPreferences {
                return context.getSharedPreferences(name, Context.MODE_PRIVATE)
            }

            override fun delete(name: String) {
                context.deleteSharedPreferences(name)
            }
        }
    }

    @Provides
    @Singleton
    @DurablePreferences
    fun provideDurableSettingsPrefs(
        @ApplicationContext context: Context,
        preferenceFiles: PreferenceFiles,
    ): DataStore<SettingsPrefs> {
        return jsonDataStore(
            context = context,
            fileName = SETTINGS_PREFS_FILE_NAME,
            serializer = settingsPrefsSerializer,
            migrations = listOf(SettingsPrefsMigration(preferenceFiles)),
        )
    }

    @Provides
    @Singleton
    @DurablePreferences
    fun provideDurableStoragePrefs(
        @ApplicationContext context: Context,
        preferenceFiles: PreferenceFiles,
    ): DataStore<StoragePrefs> {
        return jsonDataStore(
            context = context,
            fileName = STORAGE_PREFS_FILE_NAME,
            serializer = storagePrefsSerializer,
            migrations = listOf(StoragePrefsMigration(preferenceFiles)),
        )
    }

    @Provides
    @Singleton
    fun provideDurableMediaPrefs(
        @ApplicationContext context: Context,
        preferenceFiles: PreferenceFiles,
    ): DataStore<MediaPrefs> {
        return jsonDataStore(
            context = context,
            fileName = MEDIA_PREFS_FILE_NAME,
            serializer = mediaPrefsSerializer,
            migrations = listOf(MediaPrefsMigration(preferenceFiles)),
        )
    }

    @Provides
    @Singleton
    fun provideCameraAdjustmentPrefs(
        @ApplicationContext context: Context,
    ): DataStore<CameraAdjustmentPrefs> {
        return jsonDataStore(
            context = context,
            fileName = CAMERA_ADJUSTMENT_PREFS_FILE_NAME,
            serializer = cameraAdjustmentPrefsSerializer,
        )
    }

    private fun <T> jsonDataStore(
        context: Context,
        fileName: String,
        serializer: Serializer<T>,
        migrations: List<DataMigration<T>> = emptyList(),
    ): DataStore<T> {
        return DataStoreFactory.create(
            serializer = serializer,
            corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
            migrations = migrations,
        ) {
            context.dataStoreFile(fileName)
        }
    }

    private companion object {
        private const val SETTINGS_PREFS_FILE_NAME = "settings_prefs.json"
        private const val STORAGE_PREFS_FILE_NAME = "storage_prefs.json"
        private const val MEDIA_PREFS_FILE_NAME = "media_prefs.json"
        private const val CAMERA_ADJUSTMENT_PREFS_FILE_NAME = "camera_adjustment_prefs.json"
    }
}
