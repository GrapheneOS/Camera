package app.grapheneos.camera

import android.app.Application
import app.grapheneos.camera.di.preferences.SecureSessionEntryPoint
import app.grapheneos.camera.di.preferences.SecureSessionPreferences
import com.google.android.material.color.DynamicColors
import dagger.hilt.android.EntryPointAccessors

// Hilt test app extends this class too and has no component yet in onCreate.
open class CameraApplication : Application() {

    private val activityLifeCycleHelper by lazy {
        ActivityLifeCycleHelper(
            onSecureActivityCreated = {
                secureSessionPreferences().onSecureActivityCreated()
            },
            onSecureActivityDestroyed = { isChangingConfigurations ->
                secureSessionPreferences().onSecureActivityDestroyed(isChangingConfigurations)
            },
        )
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(activityLifeCycleHelper)
        DynamicColors.applyToActivitiesIfAvailable(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        unregisterActivityLifecycleCallbacks(activityLifeCycleHelper)
    }

    private fun secureSessionPreferences(): SecureSessionPreferences {
        return EntryPointAccessors
            .fromApplication(this, SecureSessionEntryPoint::class.java)
            .secureSessionPreferences()
    }
}
