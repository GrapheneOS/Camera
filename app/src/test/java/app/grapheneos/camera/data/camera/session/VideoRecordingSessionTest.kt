package app.grapheneos.camera.data.camera.session

import android.os.ParcelFileDescriptor
import androidx.camera.video.Recorder
import app.grapheneos.camera.data.camera.model.BoundCamera
import app.grapheneos.camera.data.camera.model.RecordingRequest
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VideoRecordingSessionTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val camera = MutableStateFlow<BoundCamera?>(null)
    private val sceneLightControl = mockk<SceneLightControl>(relaxed = true)
    private val cameraSession = mockk<CameraSession>(relaxed = true)
    private val session = VideoRecordingSessionImpl(
        cameraSession = cameraSession,
        recordingEventMapper = mockk(relaxed = true),
        recordingPreparer = { _, _ -> mockk(relaxed = true) },
        sceneLightControl = sceneLightControl,
        mainDispatcher = StandardTestDispatcher(),
    )

    @Test
    fun theLight_onTheBackLens_isTheVideoLight() {
        camera.value = BACK_CAMERA
        startRecording()

        session.setLightEnabled(true)

        verify { sceneLightControl.setVideoLightRequested(true) }
        assertTrue(session.isLightEnabled.value)
    }

    @Test
    fun theLight_onAFrontLensWithAFlash_isTheScreenAlone() {
        camera.value = BACK_CAMERA.copy(lensFacing = LensFacing.FRONT)
        startRecording()

        session.setLightEnabled(true)

        verify(exactly = 0) { sceneLightControl.setVideoLightRequested(true) }
        assertTrue(session.isLightEnabled.value)
    }

    private fun startRecording() {
        every { cameraSession.videoCapture } returns mockk(relaxed = true) {
            every { output } returns mockk<Recorder>(relaxed = true)
        }
        every { cameraSession.boundCamera } returns camera

        session.start(
            request = RecordingRequest(
                fileDescriptor = ParcelFileDescriptor.open(
                    temporaryFolder.newFile(),
                    ParcelFileDescriptor.MODE_READ_WRITE,
                ),
                location = null,
                includeAudio = false,
            ),
            onEvent = {},
        )
    }

    private companion object {
        val BACK_CAMERA = BoundCamera(
            mode = CameraMode.PHOTO,
            lensFacing = LensFacing.BACK,
            hasFlashUnit = true,
            videoQualities = emptyList(),
        )
    }
}
