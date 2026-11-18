package app.grapheneos.camera.ui.viewfinder.screen.mapper

import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderModeStripState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderUiStateMapperModeTabsTest {

    private val mapper: ViewfinderUiStateMapper = ViewfinderUiStateMapperImpl()
    private val interactionsMapper = ViewfinderInteractionsMapperImpl()

    @Test
    fun modeTabs_selectTheCamerasModeWhileHeadingForThePendingOne() {
        val state = ViewfinderState(
            mode = CameraMode.CAMERA,
            requiresVideoModeOnly = false,
            modeStrip = ViewfinderModeStripState(pendingMode = CameraMode.VIDEO),
        )

        val tabs = mapper.map(
            state = state,
            interactions = interactionsMapper.map(state),
        ).modeTabs

        assertEquals(CameraMode.CAMERA, tabs.selectedMode)
        assertEquals(CameraMode.VIDEO, tabs.targetMode)
    }
}
