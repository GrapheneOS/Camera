package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.ModeGroup
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderModeStripState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderSessionState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ModeTabsUiModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderUiStateMapperModeTabsTest {

    private val mapper: ViewfinderUiStateMapper = ViewfinderUiStateMapperImpl()
    private val interactionsMapper = ViewfinderInteractionsMapperImpl()

    @Test
    fun aPhotoMode_showsThePhotoGroupWithQrScanning() {
        val modeTabs = modeTabsOf(mode = CameraMode.NIGHT)

        assertEquals(
            listOf(CameraMode.QR_SCAN, CameraMode.NIGHT, CameraMode.CAMERA),
            modeTabs.modes,
        )
        assertEquals(ModeGroup.PHOTO, modeTabs.selectedGroup)
    }

    @Test
    fun qrScanning_belongsToThePhotoGroup() {
        assertEquals(ModeGroup.PHOTO, modeTabsOf(mode = CameraMode.QR_SCAN).selectedGroup)
    }

    @Test
    fun video_showsItsOwnGroupEvenWithASingleMode() {
        val modeTabs = modeTabsOf(mode = CameraMode.VIDEO)

        assertEquals(listOf(CameraMode.VIDEO), modeTabs.modes)
        assertEquals(ModeGroup.VIDEO, modeTabs.selectedGroup)
    }

    @Test
    fun aPendingSwitchToTheOtherGroup_showsThatGroupAtOnce() {
        val modeTabs = modeTabsOf(
            mode = CameraMode.CAMERA,
            modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.VIDEO),
        )

        assertEquals(listOf(CameraMode.VIDEO), modeTabs.modes)
        assertEquals(ModeGroup.VIDEO, modeTabs.selectedGroup)
        assertEquals(CameraMode.CAMERA, modeTabs.selectedMode)
    }

    private fun modeTabsOf(
        mode: CameraMode,
        modeStrip: ViewfinderModeStripState = ViewfinderModeStripState(),
    ): ModeTabsUiModel {
        val state = ViewfinderState(
            mode = mode,
            requiresVideoModeOnly = false,
            showsCameraModeTabs = true,
            session = ViewfinderSessionState(availableModes = MODES),
            modeStrip = modeStrip,
        )

        return mapper.map(
            state = state,
            interactions = interactionsMapper.map(state),
        ).modeTabs
    }

    private companion object {
        val MODES = linkedSetOf(
            CameraMode.QR_SCAN,
            CameraMode.NIGHT,
            CameraMode.CAMERA,
            CameraMode.VIDEO,
        )
    }
}
