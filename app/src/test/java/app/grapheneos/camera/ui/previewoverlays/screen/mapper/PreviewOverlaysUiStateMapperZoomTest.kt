package app.grapheneos.camera.ui.previewoverlays.screen.mapper

import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapperImpl
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapperImpl
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewContentState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ZoomState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.PreviewControlUiModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewOverlaysUiStateMapperZoomTest {

    private val mapper: PreviewOverlaysUiStateMapper = PreviewOverlaysUiStateMapperImpl(
        zoomPresetsMapper = ZoomPresetsMapperImpl(),
        manualUiStateMapper = ManualUiStateMapperImpl(ManualStopsMapperImpl()),
    )

    @Test
    fun zoom_holdsAtStopsExceptWhileRecording() {
        val idle = zoom(content = PreviewContentState(isPreviewStreaming = true))
        val recording = zoom(
            content = PreviewContentState(
                isPreviewStreaming = true,
                isRecording = true,
            ),
        )

        assertTrue(idle.holdsAtStops)
        assertFalse(recording.holdsAtStops)
    }

    private fun zoom(content: PreviewContentState): PreviewControlUiModel.Zoom {
        val state = PreviewOverlaysState(
            previewContent = content,
            zoom = ZoomState(
                value = CameraZoom(
                    zoomRatio = 1f,
                    linearZoom = 0f,
                    minZoomRatio = 0.5f,
                    maxZoomRatio = 8f,
                ),
            ),
        )

        return mapper.map(state).control as PreviewControlUiModel.Zoom
    }
}
