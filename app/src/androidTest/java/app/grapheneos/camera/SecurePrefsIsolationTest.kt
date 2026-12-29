package app.grapheneos.camera

import android.Manifest
import androidx.datastore.core.DataStore
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.repository.SettingsRepository
import app.grapheneos.camera.data.settings.store.SettingsPrefs
import app.grapheneos.camera.di.core.DurablePreferences
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.activities.SecureMainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Asserts the isolation through the repository the activities actually got. A binding that handed a
 * secure session the owner's store — or handed it a fresh copy on every lookup, so its own changes
 * were silently dropped — would satisfy every other test in this suite.
 */
@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class SecurePrefsIsolationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    /** Both activities bind a camera, which a dozing or locked device cannot provide. */
    @get:Rule
    val screenAwake = ScreenAwakeRule()

    private fun asTheOwner(block: (SettingsRepository) -> Unit) {
        inSession(MainActivity::class.java, block)
    }

    private fun asASecureSession(block: (SettingsRepository) -> Unit) {
        inSession(SecureMainActivity::class.java, block)
    }

    private fun <T : MainActivity> inSession(
        activityClass: Class<T>,
        block: (SettingsRepository) -> Unit,
    ) {
        ActivityScenario.launch(activityClass).use { scenario ->
            scenario.onActivity { activity ->
                block(activity.settingsRepository)
            }
        }
    }

    @Inject
    @DurablePreferences
    internal lateinit var ownersSettingsPrefs: DataStore<SettingsPrefs>

    @Inject
    @DurablePreferences
    internal lateinit var ownersSettingsRepository: SettingsRepository

    private lateinit var ownersSettings: CameraSettings

    private var ownersFrameRate = VideoFrameRate.FPS_30

    private fun storedOnceItHolds(condition: (SettingsPrefs) -> Boolean): SettingsPrefs {
        return runBlocking {
            withTimeout(STORAGE_TIMEOUT) {
                ownersSettingsPrefs.data.first(condition)
            }
        }
    }

    private fun storedAfterEveryEarlierWrite(): SettingsPrefs {
        ownersSettingsRepository.update { it.copy(focusTimeoutSeconds = MARKER_FOCUS_TIMEOUT) }

        return storedOnceItHolds { it.common.focusTimeoutSeconds == MARKER_FOCUS_TIMEOUT }
    }

    @Before
    fun rememberOwnersSettings() {
        hiltRule.inject()
        val owners = ownersSettingsRepository

        ownersSettings = owners.settings.value
        ownersFrameRate = owners.modeSettings(SLOT).videoFrameRate
    }

    @After
    fun restoreOwnersSettings() {
        val owners = ownersSettingsRepository

        owners.update { ownersSettings }
        owners.updateMode(SLOT) { it.copy(videoFrameRate = ownersFrameRate) }
    }

    @Test
    fun writesInASecureSessionDoNotChangeThePersistentPrefs() {
        asTheOwner { repository ->
            repository.update { it.copy(photoQuality = OWNERS_QUALITY) }
        }

        asASecureSession { repository ->
            repository.update { it.copy(photoQuality = SESSIONS_QUALITY) }
        }

        assertEquals(
            "A secure session wrote through to the owner's preferences",
            OWNERS_QUALITY,
            storedAfterEveryEarlierWrite().common.photoQuality,
        )
    }

    @Test
    fun aSecureSessionStillReadsTheOwnersSettings() {
        asTheOwner { repository ->
            repository.update { it.copy(photoQuality = OWNERS_QUALITY) }
        }

        asASecureSession { repository ->
            assertEquals(
                "The isolation must be one-way: a lockscreen session still honours the" +
                    " settings the owner chose",
                OWNERS_QUALITY,
                repository.settings.value.photoQuality,
            )
        }
    }

    /** A session handed a fresh copy on every lookup would read the owner's value back. */
    @Test
    fun aSecureSessionKeepsItsModeSettingsToItselfAndThenKeepsThem() {
        asTheOwner { repository ->
            repository.updateMode(SLOT) { it.copy(videoFrameRate = VideoFrameRate.FPS_30) }
        }

        asASecureSession { repository ->
            repository.updateMode(SLOT) { it.copy(videoFrameRate = VideoFrameRate.FPS_60) }

            assertEquals(
                "The session lost its own mode-scoped write, so it was handed a second copy" +
                    " of the owner's preferences instead of the one it had been changing",
                VideoFrameRate.FPS_60,
                repository.modeSettings(SLOT).videoFrameRate,
            )
        }

        assertNotEquals(
            "A secure session wrote through to the owner's mode preferences",
            VideoFrameRate.FPS_60.framesPerSecond,
            storedAfterEveryEarlierWrite().modes[MODE.name]?.frameRateBack,
        )
    }

    @Test
    fun theRegularActivityDoesWriteThePersistentPrefs() {
        // The mirror of the tests above: if this ever fails, they would pass for the wrong
        // reason — because nothing writes preferences at all.
        asTheOwner { repository ->
            repository.update { it.copy(photoQuality = SESSIONS_QUALITY) }
        }

        storedOnceItHolds { it.common.photoQuality == SESSIONS_QUALITY }
    }

    private companion object {
        const val OWNERS_QUALITY = 71
        const val SESSIONS_QUALITY = 42
        const val MARKER_FOCUS_TIMEOUT = 97L

        val STORAGE_TIMEOUT = 5.seconds
        val MODE = CameraMode.VIDEO
        val SLOT = ModeSlot(mode = MODE, lensFacing = LensFacing.BACK)
    }
}
