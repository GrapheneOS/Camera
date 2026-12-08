package app.grapheneos.camera.data.settings.store

import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.CaptureMode
import app.grapheneos.camera.data.settings.mapper.CameraSettingsMapper
import app.grapheneos.camera.data.settings.mapper.CameraSettingsMapperImpl
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.GridType
import app.grapheneos.camera.data.settings.model.SettingsDefaults
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import java.io.ByteArrayOutputStream
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsWireFormatTest {

    private val mapper: CameraSettingsMapper = CameraSettingsMapperImpl()

    private val everySettingChosen = CameraSettings(
        aspectRatio = AspectRatio.RATIO_16_9,
        gridType = GridType.GOLDEN_RATIO,
        focusTimeoutSeconds = SOME_FOCUS_TIMEOUT_SECONDS,
        volumeKeyAction = VolumeKeyAction.ZOOM,
        selfTimerDuration = SOME_SELF_TIMER_DURATION,
        timerLight = true,
        enableCameraSounds = false,
        includeAudio = false,
        enableEis = false,
        hdrVideo = true,
        captureMode = CaptureMode.QUALITY,
        selectHighestResolution = true,
        ultraHdr = true,
        photoQuality = SOME_PHOTO_QUALITY,
        geoTagging = true,
        removeExifAfterCapture = false,
        gyroscopeSuggestions = true,
        keepSelfiesAsSeen = false,
        scanAllCodes = true,
        enabledBarcodeFormats = setOf(SOME_BARCODE_FORMAT),
    )

    @Test
    fun everySetting_chosen_isStoredUnderTheKeyItHasAlwaysHad() {
        runTest {
            assertEquals(EVERY_SETTING_ON_DISK, encode(everySettingChosen))
        }
    }

    @Test
    fun everySetting_stored_readsBackAsWhatWasChosen() {
        runTest {
            assertEquals(everySettingChosen, decode(EVERY_SETTING_ON_DISK))
        }
    }

    @Test
    fun nothingChosen_isNotWrittenAtAll() {
        runTest {
            assertEquals("{}", encode(CameraSettings()))
        }
    }

    @Test
    fun captureMode_storedBeforeIt_readsAsTheModeTheBindUsedToPick() {
        runTest {
            mapOf(
                """{"enable_zsl":true,"wait_for_focus_lock":true}""" to CaptureMode.QUALITY,
                """{"enable_zsl":true}""" to CaptureMode.ZERO_SHUTTER_LAG,
                """{"enable_zsl":false,"wait_for_focus_lock":false}""" to CaptureMode.SPEED,
            ).forEach { (common, mode) ->
                assertEquals(mode, decode("""{"common":$common}""").captureMode)
            }
        }
    }

    @Test
    fun keepSelfiesAsSeen_storedBeforeIt_followsThePhotoSetting() {
        runTest {
            val stored = """{"common":{"save_image_as_previewed":false,""" +
                """"save_video_as_previewed":true}}"""

            assertEquals(false, decode(stored).keepSelfiesAsSeen)
        }
    }

    @Test
    fun mergedSettings_writtenAgain_leaveTheOldKeysBehind() {
        runTest {
            val stored = """{"common":{"wait_for_focus_lock":true,""" +
                """"save_image_as_previewed":false,"save_video_as_previewed":true}}"""

            assertEquals(
                """{"common":{"capture_mode":"QUALITY","keep_selfies_as_seen":false}}""",
                encode(decode(stored)),
            )
        }
    }

    @Test
    fun captureMode_aNameThisVersionDoesNotKnow_readsAsTheDefault() {
        runTest {
            val stored = """{"common":{"capture_mode":"FROM_THE_FUTURE","enable_zsl":true}}"""

            assertEquals(SettingsDefaults.CAPTURE_MODE, decode(stored).captureMode)
        }
    }

    @Test
    fun decode_aKeyFromALaterVersion_isSkipped() {
        runTest {
            val stored = """{"common":{"photo_quality":71,"a_setting_from_the_future":true}}"""

            assertEquals(SOME_PHOTO_QUALITY, decode(stored).photoQuality)
        }
    }

    @Test
    fun gridType_everyConstant_roundTripsThroughItsStoredName() {
        runTest {
            GridType.entries.forEach { grid ->
                assertEquals(grid, decode(encode(CameraSettings(gridType = grid))).gridType)
            }
        }
    }

    @Test
    fun gridTypeNames_areStableWireKeys() {
        runTest {
            assertEquals(
                mapOf(
                    StoredGridType.UNKNOWN to """{"common":{"grid_type":"UNKNOWN"}}""",
                    StoredGridType.NONE to """{"common":{"grid_type":"NONE"}}""",
                    StoredGridType.THREE_BY_THREE to
                        """{"common":{"grid_type":"THREE_BY_THREE"}}""",
                    StoredGridType.FOUR_BY_FOUR to """{"common":{"grid_type":"FOUR_BY_FOUR"}}""",
                    StoredGridType.GOLDEN_RATIO to """{"common":{"grid_type":"GOLDEN_RATIO"}}""",
                ),
                StoredGridType.entries.associateWith {
                    encodeCommon(StoredCameraSettings(gridType = it))
                },
            )
        }
    }

    @Test
    fun volumeKeyAction_everyConstant_roundTripsThroughItsStoredName() {
        runTest {
            VolumeKeyAction.entries.forEach { action ->
                val settings = CameraSettings(volumeKeyAction = action)

                assertEquals(action, decode(encode(settings)).volumeKeyAction)
            }
        }
    }

    @Test
    fun volumeKeyActionNames_areStableWireKeys() {
        runTest {
            assertEquals(
                mapOf(
                    StoredVolumeKeyAction.UNKNOWN to
                        """{"common":{"volume_key_action":"UNKNOWN"}}""",
                    StoredVolumeKeyAction.SHUTTER to
                        """{"common":{"volume_key_action":"SHUTTER"}}""",
                    StoredVolumeKeyAction.ZOOM to """{"common":{"volume_key_action":"ZOOM"}}""",
                    StoredVolumeKeyAction.VOLUME to """{"common":{"volume_key_action":"VOLUME"}}""",
                    StoredVolumeKeyAction.OFF to """{"common":{"volume_key_action":"OFF"}}""",
                ),
                StoredVolumeKeyAction.entries.associateWith {
                    encodeCommon(StoredCameraSettings(volumeKeyAction = it))
                },
            )
        }
    }

    @Test
    fun volumeKeyAction_aNameThisVersionDoesNotKnow_readsAsTheDefault() {
        runTest {
            val stored = """{"common":{"volume_key_action":"FROM_THE_FUTURE"}}"""

            assertEquals(SettingsDefaults.VOLUME_KEY_ACTION, decode(stored).volumeKeyAction)
        }
    }

    @Test
    fun aspectRatioValues_areStableWireValues() {
        runTest {
            assertEquals(
                mapOf(
                    StoredAspectRatio.UNKNOWN to """{"common":{"aspect_ratio":-1}}""",
                    StoredAspectRatio.RATIO_4_3 to """{"common":{"aspect_ratio":0}}""",
                    StoredAspectRatio.RATIO_16_9 to """{"common":{"aspect_ratio":1}}""",
                ),
                StoredAspectRatio.entries.associateWith {
                    encodeCommon(StoredCameraSettings(aspectRatio = it))
                },
            )
        }
    }

    @Test
    fun aspectRatio_aValueThisVersionDoesNotKnow_readsAsTheDefault() {
        runTest {
            val stored = """{"common":{"aspect_ratio":7,"photo_quality":71}}"""

            val settings = decode(stored)

            assertEquals(SettingsDefaults.ASPECT_RATIO, settings.aspectRatio)
            assertEquals(SOME_PHOTO_QUALITY, settings.photoQuality)
        }
    }

    @Test
    fun gridType_aNameThisVersionNoLongerHas_readsAsTheDefault() {
        runTest {
            val stored = """{"common":{"grid_type":"SPIRAL_OF_THEODORUS","photo_quality":71}}"""

            val settings = decode(stored)

            assertEquals(SettingsDefaults.GRID_TYPE, settings.gridType)
            assertEquals(SOME_PHOTO_QUALITY, settings.photoQuality)
        }
    }

    @Test
    fun everyModeSetting_chosen_usesItsWireKey() {
        runTest {
            val mode = StoredModeSettings(
                flashModeFront = StoredFlashMode.LOW_LIGHT_BOOST,
                flashModeBack = SOME_FLASH_MODE,
                videoQualityFront = StoredVideoQuality.HD,
                videoQualityBack = StoredVideoQuality.UHD,
                frameRateFront = 30,
                frameRateBack = 60,
            )

            assertEquals(EVERY_MODE_SETTING_ON_DISK, encodeMode(mode))
        }
    }

    @Test
    fun videoQuality_everyConstant_roundTripsThroughItsStoredName() {
        runTest {
            StoredVideoQuality.entries.forEach { quality ->
                val stored = encodeMode(StoredModeSettings(videoQualityBack = quality))

                assertEquals(quality, decodeMode(stored).videoQualityBack)
            }
        }
    }

    @Test
    fun videoQualityNames_areStableWireKeys() {
        runTest {
            assertEquals(
                mapOf(
                    StoredVideoQuality.DEVICE_CHOICE to """{"modes":{"VIDEO":{}}}""",
                    StoredVideoQuality.UHD to
                        """{"modes":{"VIDEO":{"video_quality_back":"UHD"}}}""",
                    StoredVideoQuality.FHD to
                        """{"modes":{"VIDEO":{"video_quality_back":"FHD"}}}""",
                    StoredVideoQuality.HD to """{"modes":{"VIDEO":{"video_quality_back":"HD"}}}""",
                    StoredVideoQuality.SD to """{"modes":{"VIDEO":{"video_quality_back":"SD"}}}""",
                ),
                StoredVideoQuality.entries.associateWith {
                    encodeMode(StoredModeSettings(videoQualityBack = it))
                },
            )
        }
    }

    @Test
    fun videoQuality_aNameThisVersionNoLongerHas_readsAsLeftToTheDevice() {
        runTest {
            val stored = """{"modes":{"VIDEO":{"flash_mode_back":2,""" +
                """"video_quality_back":"EIGHT_K"}}}"""

            val mode = decodeMode(stored)

            assertEquals(StoredVideoQuality.DEVICE_CHOICE, mode.videoQualityBack)
            assertEquals(SOME_FLASH_MODE, mode.flashModeBack)
        }
    }

    @Test
    fun flashModeValues_areStableWireValues() {
        runTest {
            assertEquals(
                mapOf(
                    StoredFlashMode.UNKNOWN to """{"modes":{"VIDEO":{"flash_mode_back":-1}}}""",
                    StoredFlashMode.AUTO to """{"modes":{"VIDEO":{"flash_mode_back":0}}}""",
                    StoredFlashMode.ON to """{"modes":{"VIDEO":{"flash_mode_back":1}}}""",
                    StoredFlashMode.OFF to """{"modes":{"VIDEO":{"flash_mode_back":2}}}""",
                    StoredFlashMode.LOW_LIGHT_BOOST to
                        """{"modes":{"VIDEO":{"flash_mode_back":100}}}""",
                ),
                StoredFlashMode.entries.associateWith {
                    encodeMode(StoredModeSettings(flashModeBack = it))
                },
            )
        }
    }

    @Test
    fun flashMode_aValueThisVersionDoesNotKnow_readsAsUnknown() {
        runTest {
            val stored = """{"modes":{"VIDEO":{"flash_mode_back":7,"frame_rate_back":60}}}"""

            val mode = decodeMode(stored)

            assertEquals(StoredFlashMode.UNKNOWN, mode.flashModeBack)
            assertEquals(60, mode.frameRateBack)
        }
    }

    @Test
    fun modeNames_areStableWireKeys() {
        runTest {
            assertEquals(
                mapOf(
                    CameraMode.QR_SCAN to "QR_SCAN",
                    CameraMode.AUTO to "AUTO",
                    CameraMode.FACE_RETOUCH to "FACE_RETOUCH",
                    CameraMode.PORTRAIT to "PORTRAIT",
                    CameraMode.NIGHT to "NIGHT",
                    CameraMode.HDR to "HDR",
                    CameraMode.CAMERA to "CAMERA",
                    CameraMode.VIDEO to "VIDEO",
                    CameraMode.MANUAL to "MANUAL",
                ),
                CameraMode.entries.associateWith(SettingsPrefs::storedModeName),
            )
        }
    }

    private suspend fun encode(settings: CameraSettings): String {
        val output = ByteArrayOutputStream()

        settingsPrefsSerializer.writeTo(
            SettingsPrefs(common = mapper.map(settings)),
            output,
        )

        return output.toByteArray().decodeToString()
    }

    private suspend fun decode(stored: String): CameraSettings {
        val prefs = settingsPrefsSerializer.readFrom(stored.encodeToByteArray().inputStream())

        return mapper.map(prefs.common)
    }

    private suspend fun encodeCommon(common: StoredCameraSettings): String {
        val output = ByteArrayOutputStream()

        settingsPrefsSerializer.writeTo(SettingsPrefs(common = common), output)

        return output.toByteArray().decodeToString()
    }

    private suspend fun encodeMode(mode: StoredModeSettings): String {
        val output = ByteArrayOutputStream()

        settingsPrefsSerializer.writeTo(SettingsPrefs(modes = mapOf(MODE to mode)), output)

        return output.toByteArray().decodeToString()
    }

    private suspend fun decodeMode(stored: String): StoredModeSettings {
        val prefs = settingsPrefsSerializer.readFrom(stored.encodeToByteArray().inputStream())

        return prefs.modes.getValue(MODE)
    }

    private companion object {
        const val MODE = "VIDEO"
        const val SOME_FOCUS_TIMEOUT_SECONDS = 10L
        const val SOME_PHOTO_QUALITY = 71
        const val SOME_BARCODE_FORMAT = "AZTEC"

        const val EVERY_SETTING_ON_DISK = """{"common":{"aspect_ratio":1,""" +
            """"grid_type":"GOLDEN_RATIO","focus_timeout_seconds":10,""" +
            """"volume_key_action":"ZOOM",""" +
            """"self_timer_duration_seconds":3,"timer_light":true,""" +
            """"enable_camera_sounds":false,""" +
            """"include_audio":false,"enable_eis":false,"hdr_video":true,""" +
            """"capture_mode":"QUALITY",""" +
            """"select_highest_resolution":true,"ultra_hdr":true,"photo_quality":71,""" +
            """"geo_tagging":true,""" +
            """"remove_exif_after_capture":false,"gyroscope_suggestions":true,""" +
            """"keep_selfies_as_seen":false,"scan_all_codes":true,""" +
            """"enabled_barcode_formats":["AZTEC"]}}"""

        const val EVERY_MODE_SETTING_ON_DISK = """{"modes":{"VIDEO":{"flash_mode_front":100,""" +
            """"flash_mode_back":2,""" +
            """"video_quality_front":"HD","video_quality_back":"UHD",""" +
            """"frame_rate_front":30,"frame_rate_back":60}}}"""

        val SOME_FLASH_MODE = StoredFlashMode.OFF
        val SOME_SELF_TIMER_DURATION = 3.seconds
    }
}
