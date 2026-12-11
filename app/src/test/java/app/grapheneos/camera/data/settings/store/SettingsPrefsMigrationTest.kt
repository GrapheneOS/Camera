package app.grapheneos.camera.data.settings.store

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.data.settings.mapper.CameraSettingsMapper
import app.grapheneos.camera.data.settings.mapper.CameraSettingsMapperImpl
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.GridType
import app.grapheneos.camera.data.settings.model.SettingsDefaults
import app.grapheneos.camera.testutil.LEGACY_CAPTURE_KEY_NAMES
import app.grapheneos.camera.testutil.LEGACY_STORAGE_KEY_NAMES
import app.grapheneos.camera.testutil.clearLegacyPreferences
import app.grapheneos.camera.testutil.legacyCommonsFile
import app.grapheneos.camera.testutil.legacyCommonsFileExists
import app.grapheneos.camera.testutil.legacyModeFile
import app.grapheneos.camera.testutil.preferenceFilesOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsPrefsMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val files = preferenceFilesOf(context)

    private val migration = SettingsPrefsMigration(files)

    private val mapper: CameraSettingsMapper = CameraSettingsMapperImpl()

    @Before
    fun clearLegacyFiles() {
        clearLegacyPreferences(context)
    }

    @Test
    fun shouldMigrate_freshInstall_isFalse() {
        runTest {
            assertFalse(migration.shouldMigrate(SettingsPrefs()))
        }
    }

    @Test
    fun shouldMigrate_onlyAModeFileHoldsAnything_isTrue() {
        runTest {
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putBoolean(SELF_ILLUMINATION, true)
            }

            assertTrue(migration.shouldMigrate(SettingsPrefs()))
        }
    }

    @Test
    fun migrate_gridStoredAsAnOrdinal_becomesTheNamedConstant() {
        runTest {
            commons().edit(commit = true) { putInt(GRID, GOLDEN_RATIO_ORDINAL) }

            assertEquals(GridType.GOLDEN_RATIO, migrateCommon().gridType)
        }
    }

    @Test
    fun migrate_gridOrdinalPastTheEnd_readsAsTheDefault() {
        runTest {
            commons().edit(commit = true) { putInt(GRID, GOLDEN_RATIO_ORDINAL + 1) }

            assertEquals(SettingsDefaults.GRID_TYPE, migrateCommon().gridType)
        }
    }

    @Test
    fun migrate_focusTimeout_becomesSeconds() {
        runTest {
            commons().edit(commit = true) { putString(FOCUS_TIMEOUT, "10s") }

            assertEquals(10L, migrateCommon().focusTimeoutSeconds)

            commons().edit(commit = true) { putString(FOCUS_TIMEOUT, "Off") }

            assertEquals(0L, migrateCommon().focusTimeoutSeconds)
        }
    }

    @Test
    fun migrate_photoQualityOfZero_readsAsTheDefault() {
        runTest {
            commons().edit(commit = true) { putInt(PHOTO_QUALITY, 0) }

            assertEquals(SettingsDefaults.PHOTO_QUALITY, migrateCommon().photoQuality)
        }
    }

    @Test
    fun migrate_legacyQualityEmphasis_becomesTheHighestQuality() {
        runTest {
            commons().edit(commit = true) { putBoolean(EMPHASIS_ON_QUALITY, true) }

            assertEquals(MAX_PHOTO_QUALITY, migrateCommon().photoQuality)
        }
    }

    @Test
    fun migrate_legacySpeedEmphasis_becomesTheDefaultQuality() {
        runTest {
            commons().edit(commit = true) { putBoolean(EMPHASIS_ON_QUALITY, false) }
            val current = SettingsPrefs(
                common = StoredCameraSettings(photoQuality = SOME_PHOTO_QUALITY),
            )

            val migrated = migration.migrate(current)

            assertEquals(SettingsDefaults.PHOTO_QUALITY, migrated.common.photoQuality)
        }
    }

    @Test
    fun migrate_qualityEmphasisAlongsideAChosenQuality_keepsTheChosenOne() {
        runTest {
            commons().edit(commit = true) {
                putBoolean(EMPHASIS_ON_QUALITY, true)
                putInt(PHOTO_QUALITY, SOME_PHOTO_QUALITY)
            }

            assertEquals(SOME_PHOTO_QUALITY, migrateCommon().photoQuality)
        }
    }

    @Test
    fun migrate_installPredatingSaveAsPreviewed_keepsSelfiesAsThePhotoSettingSays() {
        runTest {
            commons().edit(commit = true) { putBoolean(SAVE_IMAGE_AS_PREVIEW, true) }

            val migrated = migrateCommon()

            assertEquals(true, migrated.keepSelfiesAsSeen)
        }
    }

    @Test
    fun migrate_settingsNobodyTouched_takeTheDeclaredDefault() {
        runTest {
            commons().edit(commit = true) { putInt(PHOTO_QUALITY, SOME_PHOTO_QUALITY) }

            val migrated = migrateCommon()

            assertEquals(SettingsDefaults.KEEP_SELFIES_AS_SEEN, migrated.keepSelfiesAsSeen)
            assertEquals(SettingsDefaults.CAPTURE_MODE, migrated.captureMode)
            assertEquals(SettingsDefaults.ENABLE_EIS, migrated.enableEis)
            assertEquals(SettingsDefaults.ASPECT_RATIO, migrated.aspectRatio)
        }
    }

    @Test
    fun migrate_barcodeFormatsNeverOpened_readAsTheDefault() {
        runTest {
            commons().edit(commit = true) { putBoolean(SCAN_ALL_CODES, true) }

            assertEquals(
                SettingsDefaults.ENABLED_BARCODE_FORMATS,
                migrateCommon().enabledBarcodeFormats,
            )
        }
    }

    @Test
    fun migrate_barcodeFormats_carryOverOnlyTheEnabledOnes() {
        runTest {
            commons().edit(commit = true) {
                putBoolean(SCAN_ALL_CODES, true)
                putBoolean("scan_QR_CODE", true)
                putBoolean("scan_AZTEC", true)
                putBoolean("scan_CODE_39", false)
            }

            assertEquals(setOf("QR_CODE", "AZTEC"), migrateCommon().enabledBarcodeFormats)
        }
    }

    @Test
    fun migrate_videoQualityStoredAsItsLabel_becomesTheNamedQuality() {
        runTest {
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putString(VIDEO_QUALITY_BACK, "1080p (FHD)")
                putString(VIDEO_QUALITY_FRONT, "720p (HD)")
            }

            val migrated = migrate().modes.getValue(VIDEO_MODE_NAME)

            assertEquals(StoredVideoQuality.FHD, migrated.videoQualityBack)
            assertEquals(StoredVideoQuality.HD, migrated.videoQualityFront)
        }
    }

    @Test
    fun migrate_unrecognisedVideoQualityLabel_keepsReadingAsItAlwaysHas() {
        runTest {
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putString(VIDEO_QUALITY_BACK, "Unknown")
            }

            assertEquals(
                StoredVideoQuality.SD,
                migrate().modes.getValue(VIDEO_MODE_NAME).videoQualityBack,
            )
        }
    }

    @Test
    fun migrate_photoModeGeoTagging_becomesTheAppWideSetting() {
        runTest {
            modePreferences(LEGACY_PHOTO_MODE_NAME).edit(commit = true) {
                putBoolean(GEO_TAGGING, true)
            }

            assertTrue(migrateCommon().geoTagging)
        }
    }

    @Test
    fun migrate_geoTaggingOnForPhotosAndVideos_staysOn() {
        runTest {
            modePreferences(LEGACY_PHOTO_MODE_NAME).edit(commit = true) {
                putBoolean(GEO_TAGGING, true)
            }
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putBoolean(GEO_TAGGING, true)
            }

            assertTrue(migrateCommon().geoTagging)
        }
    }

    @Test
    fun migrate_geoTaggingOffForVideos_turnsItOffForPhotosToo() {
        runTest {
            modePreferences(LEGACY_PHOTO_MODE_NAME).edit(commit = true) {
                putBoolean(GEO_TAGGING, true)
            }
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putBoolean(GEO_TAGGING, false)
            }

            assertFalse(migrateCommon().geoTagging)
        }
    }

    @Test
    fun migrate_otherModesGeoTagging_isLeftBehind() {
        runTest {
            modePreferences("NIGHT").edit(commit = true) {
                putBoolean(GEO_TAGGING, true)
            }

            assertFalse(migrateCommon().geoTagging)
        }
    }

    @Test
    fun migrate_perModeSettings_stayWithTheirOwnMode() {
        runTest {
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putInt(FLASH_MODE, LEGACY_FLASH_MODE_AUTO)
            }
            modePreferences(LEGACY_PHOTO_MODE_NAME).edit(commit = true) {
                putInt(FLASH_MODE, SOME_FLASH_MODE)
            }

            assertEquals(
                mapOf(
                    VIDEO_MODE_NAME to StoredModeSettings(
                        flashModeFront = StoredFlashMode.AUTO,
                        flashModeBack = StoredFlashMode.AUTO,
                    ),
                    PHOTO_MODE_NAME to StoredModeSettings(
                        flashModeFront = StoredFlashMode.ON,
                        flashModeBack = StoredFlashMode.ON,
                    ),
                ),
                migrate().modes,
            )
        }
    }

    @Test
    fun migrate_selfIllumination_isLeftOff() {
        runTest {
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putBoolean(SELF_ILLUMINATION, true)
            }

            assertEquals(StoredModeSettings(), migrate().modes.getValue(VIDEO_MODE_NAME))
        }
    }

    @Test
    fun migrate_onlyPresentLegacyKeys_replaceCurrentData() {
        runTest {
            val futureMode = "A_MODE_FROM_THE_FUTURE"
            val current = SettingsPrefs(
                common = StoredCameraSettings(
                    aspectRatio = StoredAspectRatio.RATIO_16_9,
                    photoQuality = 55,
                ),
                modes = mapOf(
                    VIDEO_MODE_NAME to StoredModeSettings(frameRateBack = SOME_FRAME_RATE),
                    futureMode to StoredModeSettings(flashModeBack = StoredFlashMode.OFF),
                ),
            )
            commons().edit(commit = true) { putInt(PHOTO_QUALITY, SOME_PHOTO_QUALITY) }
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putInt(FLASH_MODE, SOME_FLASH_MODE)
            }

            val migrated = migration.migrate(current)

            assertEquals(StoredAspectRatio.RATIO_16_9, migrated.common.aspectRatio)
            assertEquals(SOME_PHOTO_QUALITY, migrated.common.photoQuality)
            assertEquals(SOME_FRAME_RATE, migrated.modes.getValue(VIDEO_MODE_NAME).frameRateBack)
            assertEquals(StoredFlashMode.ON, migrated.modes.getValue(VIDEO_MODE_NAME).flashModeBack)
            assertEquals(current.modes.getValue(futureMode), migrated.modes.getValue(futureMode))
        }
    }

    @Test
    fun migrate_legacyFlashModeAndAspectRatio_keepTheirMeaning() {
        runTest {
            commons().edit(commit = true) { putInt(ASPECT_RATIO, LEGACY_ASPECT_RATIO_16_9) }
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putInt(FLASH_MODE, LEGACY_FLASH_MODE_AUTO)
            }

            val migrated = migrate()

            assertEquals(StoredAspectRatio.RATIO_16_9, migrated.common.aspectRatio)
            assertEquals(
                StoredFlashMode.AUTO,
                migrated.modes.getValue(VIDEO_MODE_NAME).flashModeBack,
            )
        }
    }

    @Test
    fun migrate_modeWithNothingStored_isNotCarriedOver() {
        runTest {
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putBoolean(SELF_ILLUMINATION, true)
            }

            assertEquals(setOf(VIDEO_MODE_NAME), migrate().modes.keys)
        }
    }

    @Test
    fun cleanUp_leavesNoLegacyFileBehind() {
        runTest {
            commons().edit(commit = true) { putInt(PHOTO_QUALITY, SOME_PHOTO_QUALITY) }
            modePreferences(VIDEO_MODE_NAME).edit(commit = true) {
                putBoolean(SELF_ILLUMINATION, true)
            }

            migration.migrate(SettingsPrefs())
            migration.cleanUp()

            assertFalse(migration.shouldMigrate(SettingsPrefs()))
            assertTrue(commons().all.isEmpty())
            assertTrue(modePreferences(VIDEO_MODE_NAME).all.isEmpty())
            assertFalse(commonsFileExists())
        }
    }

    @Test
    fun shouldMigrate_onlyAnotherOwnersKeysArePresent_isFalse() {
        runTest {
            commons().edit(commit = true) {
                val owned = LEGACY_CAPTURE_KEY_NAMES + LEGACY_STORAGE_KEY_NAMES

                owned.forEach { putString(it, "whatever its owner stores here") }
            }

            assertFalse(migration.shouldMigrate(SettingsPrefs()))
        }
    }

    private fun commons(): SharedPreferences {
        return legacyCommonsFile(context)
    }

    private fun modePreferences(name: String): SharedPreferences {
        return legacyModeFile(context, name)
    }

    private fun commonsFileExists(): Boolean {
        return legacyCommonsFileExists(context)
    }

    private suspend fun migrate(): SettingsPrefs {
        assertTrue("nothing to migrate", migration.shouldMigrate(SettingsPrefs()))

        return migration.migrate(SettingsPrefs())
    }

    private suspend fun migrateCommon(): CameraSettings {
        return mapper.map(migrate().common)
    }

    private companion object {
        const val VIDEO_MODE_NAME = "VIDEO"
        const val LEGACY_PHOTO_MODE_NAME = "CAMERA"
        const val PHOTO_MODE_NAME = "PHOTO"

        const val ASPECT_RATIO = "aspect_ratio"
        const val EMPHASIS_ON_QUALITY = "emphasis_on_quality"
        const val FLASH_MODE = "flash_mode"
        const val FOCUS_TIMEOUT = "focus_timeout"
        const val GEO_TAGGING = "geo_tagging"
        const val GRID = "grid"
        const val PHOTO_QUALITY = "photo_quality"
        const val SAVE_IMAGE_AS_PREVIEW = "save_image_as_preview"
        const val SCAN_ALL_CODES = "scan_all_codes"
        const val SELF_ILLUMINATION = "self_illumination"
        const val VIDEO_QUALITY_BACK = "video_quality_BACK"
        const val VIDEO_QUALITY_FRONT = "video_quality_FRONT"

        const val GOLDEN_RATIO_ORDINAL = 3
        const val MAX_PHOTO_QUALITY = 100
        const val SOME_PHOTO_QUALITY = 71
        const val SOME_FLASH_MODE = 1
        const val SOME_FRAME_RATE = 60
        const val LEGACY_FLASH_MODE_AUTO = 0
        const val LEGACY_ASPECT_RATIO_16_9 = 1
    }
}
