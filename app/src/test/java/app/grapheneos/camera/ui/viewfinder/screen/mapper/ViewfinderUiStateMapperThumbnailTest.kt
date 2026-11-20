package app.grapheneos.camera.ui.viewfinder.screen.mapper

import android.net.Uri
import androidx.core.graphics.createBitmap
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderGalleryState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderThumbnail
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.StartButtonUiModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.ThumbnailUiModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewfinderUiStateMapperThumbnailTest {

    private val mapper: ViewfinderUiStateMapper = ViewfinderUiStateMapperImpl()
    private val interactionsMapper = ViewfinderInteractionsMapperImpl()

    @Test
    fun thumbnail_slidesInOnlyForAShotTakenOnThisScreen() {
        val bitmap = createBitmap(1, 1)

        assertEquals(
            listOf(
                ThumbnailUiModel.Loading,
                ThumbnailUiModel.Empty,
                ThumbnailUiModel.Shown(
                    bitmap = bitmap,
                    animateChange = false,
                ),
                ThumbnailUiModel.Shown(
                    bitmap = bitmap,
                    animateChange = true,
                ),
            ),
            listOf(
                ViewfinderThumbnail.Loading,
                ViewfinderThumbnail.Empty,
                ViewfinderThumbnail.Stored(
                    bitmap = bitmap,
                    item = ITEM,
                ),
                ViewfinderThumbnail.Captured(
                    bitmap = bitmap,
                    item = ITEM,
                ),
            ).map(::thumbnailOf),
        )
    }

    private fun thumbnailOf(thumbnail: ViewfinderThumbnail): ThumbnailUiModel {
        val state = ViewfinderState(
            mode = CameraMode.CAMERA,
            requiresVideoModeOnly = false,
            gallery = ViewfinderGalleryState(thumbnail = thumbnail),
        )
        val startButton = mapper.map(
            state = state,
            interactions = interactionsMapper.map(state),
        ).shutterRow.startButton

        return (startButton as StartButtonUiModel.Gallery).thumbnail
    }

    private companion object {
        val ITEM = CapturedItem(
            type = CapturedItemType.IMAGE,
            dateString = "20260920_120000_000",
            uri = Uri.EMPTY,
        )
    }
}
