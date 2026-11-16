package app.grapheneos.camera

import android.Manifest
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.data.camera.model.SnapshotProbeKey
import app.grapheneos.camera.data.camera.session.CameraProbeCache
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.VideoQuality
import app.grapheneos.camera.di.camera.CameraProbeCacheEntryPoint
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.PreviewControlUiModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsAction.RequiresIdleRecorder
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import dagger.hilt.android.EntryPointAccessors
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModeSwitchLatencyRegressionTest {

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    private val cameraProbeCache: CameraProbeCache by lazy {
        EntryPointAccessors
            .fromApplication(
                InstrumentationRegistry.getInstrumentation().targetContext.applicationContext,
                CameraProbeCacheEntryPoint::class.java,
            )
            .cameraProbeCache()
    }

    /**
     * Asking whether video, photo and preview can be bound together costs the camera service most
     * of a tenth of a second, and the answer is the same every time the user goes back to video
     * mode.
     */
    @Test
    fun reEnteringVideoMode_reusesTheSnapshotProbeVerdict() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)

            var snapshotsFirstTime = false
            scenario.onActivity {
                cameraProbeCache.clear()

                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))

                assertEquals(
                    "entering video mode did not probe",
                    1,
                    snapshotProbeCount(),
                )
                snapshotsFirstTime = cameraSession(it).imageCapture != null
            }

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.CAMERA))
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))

                assertEquals(
                    "the second entry probed again",
                    1,
                    snapshotProbeCount(),
                )
                assertEquals(
                    "the cached verdict answered for a different snapshot decision",
                    snapshotsFirstTime,
                    cameraSession(it).imageCapture != null
                )
            }
        }
    }

    /**
     * The verdict above is only reusable for the configuration it was reached with: whether a
     * camera can record at a given quality and take a photo at the same time is exactly the sort
     * of thing that stops being true at another quality. A setting that reaches one of the probed
     * session configurations without reaching the cache key would be answered from a stale
     * verdict.
     */
    @Test
    fun changingTheVideoQuality_reprobesTheSnapshotVerdict() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)

            scenario.onActivity {
                cameraProbeCache.clear()
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))
            }

            // The qualities a camera records at are listed once its preview starts streaming,
            // which is a good while after the mode switch that bound it returns.
            waitUntil(scenario, "the video qualities are listed") {
                videoQualityOptions(it).isNotEmpty()
            }

            scenario.onActivity { activity ->
                assumeTrue(
                    "this camera records at a single quality",
                    videoQualityOptions(activity).size > 1,
                )

                val original = selectedVideoQualityPosition(activity)

                try {
                    selectVideoQuality(activity, if (original == 0) 1 else 0)

                    assertNotEquals(
                        "the video quality did not change",
                        original,
                        selectedVideoQualityPosition(activity)
                    )
                    assertEquals(
                        "the new quality was answered from the old verdict",
                        2,
                        snapshotProbeCount()
                    )
                } finally {
                    selectVideoQuality(activity, original)
                }
            }
        }
    }

    /**
     * Behind a vendor extension, reading the zoom state off the camera costs another tenth of a
     * second, spent with the main thread blocked in the middle of a mode switch. Nothing needs the
     * answer before the switch returns, so it is read from the next message instead.
     */
    @Test
    fun bindingACamera_doesNotReadTheZoomStateOnTheBindPath() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)
            waitUntil(scenario, "the zoom state is attached") {
                zoomControl(it).zoom != null
            }

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))

                assertNull("the bind read the zoom state", zoomControl(it).zoom)
            }

            waitUntil(scenario, "the zoom state is attached again") {
                zoomControl(it).zoom != null
            }
        }
    }

    /**
     * The other side of the deferral: the zoom state has to come back, and it has to describe the
     * camera that was just bound rather than the one it replaced.
     */
    @Test
    fun switchingModes_leavesTheZoomControlUsable() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitModeTabs(scenario)

            scenario.onActivity {
                it.viewfinder.onAction(CameraAction.ModeSelected(CameraMode.VIDEO))
            }
            waitUntil(scenario, "the zoom state is attached") {
                zoomControl(it).zoom != null
            }

            scenario.onActivity { cameraSession(it).camera!!.cameraControl.setLinearZoom(0.5f) }

            waitUntil(scenario, "the zoom control caught up with the camera") {
                val zoom = zoomControl(it).zoom
                val isHalfway = zoom != null && abs(zoom.linearZoom - 0.5f) < 0.01f
                val control = it.previewOverlays.uiState.value.control
                val isZoomShown = control is PreviewControlUiModel.Zoom
                isHalfway && isZoomShown && it.previewOverlays.zoomRatio.value == zoom.zoomRatio
            }
            scenario.onActivity {
                assertEquals(0.5f, zoomControl(it).zoom!!.linearZoom, 0.01f)
            }
        }
    }

    private fun snapshotProbeCount(): Int {
        return cameraProbeCache.probedKeys.count { key -> key is SnapshotProbeKey }
    }

    private fun selectVideoQuality(activity: MainActivity, position: Int) {
        val quality = videoQualityOptions(activity)[position]

        activity.quickSettings.onAction(RequiresIdleRecorder.VideoQualitySelected(quality))
    }

    private fun selectedVideoQualityPosition(activity: MainActivity): Int {
        val selected = activity.quickSettings.uiState.value.videoQuality?.selected

        return videoQualityOptions(activity).indexOf(selected)
    }

    private fun videoQualityOptions(activity: MainActivity): List<VideoQuality> {
        return activity.quickSettings.uiState.value.videoQuality?.options.orEmpty()
    }
}
