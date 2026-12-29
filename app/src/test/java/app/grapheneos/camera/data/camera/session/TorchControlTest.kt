package app.grapheneos.camera.data.camera.session

import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.TorchState
import androidx.lifecycle.MutableLiveData
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TorchControlTest {

    private val torchStates = MutableLiveData(TorchState.OFF)
    private val cameraControl = mockk<CameraControl>(relaxed = true)
    private val cameraInfo = mockk<CameraInfo> {
        every { torchState } returns torchStates
        every { hasFlashUnit() } returns true
    }
    private val camera = mockk<Camera> {
        every { cameraControl } returns this@TorchControlTest.cameraControl
        every { cameraInfo } returns this@TorchControlTest.cameraInfo
    }

    private val torch = TorchControlImpl()

    @Test
    fun attach_followsWhatTheCameraReports() {
        torch.attach(camera)

        torchStates.value = TorchState.ON
        assertTrue(torch.isEnabled.value)

        torchStates.value = TorchState.OFF
        assertFalse(torch.isEnabled.value)
    }

    @Test
    fun attach_toACameraWithTheTorchOn_reportsItAtOnce() {
        torchStates.value = TorchState.ON

        torch.attach(camera)

        assertTrue(torch.isEnabled.value)
    }

    @Test
    fun detach_stopsObservingAndReportsTheTorchOff() {
        torchStates.value = TorchState.ON
        torch.attach(camera)

        torch.detach()

        assertFalse(torchStates.hasObservers())
        assertFalse(torch.isEnabled.value)
    }

    @Test
    fun attachAgain_observesOnlyTheNewCamera() {
        val newTorchStates = MutableLiveData(TorchState.OFF)
        val newCamera = mockk<Camera> {
            every { cameraInfo } returns mockk {
                every { torchState } returns newTorchStates
            }
        }
        torch.attach(camera)

        torch.attach(newCamera)
        torchStates.value = TorchState.ON

        assertFalse(torchStates.hasObservers())
        assertFalse(torch.isEnabled.value)
    }

    @Test
    fun enable_withoutAnAttachedCamera_doesNothing() {
        torch.enable(true)

        verify(exactly = 0) { cameraControl.enableTorch(any()) }
    }

    @Test
    fun enable_onACameraWithoutAFlashUnit_doesNothing() {
        every { cameraInfo.hasFlashUnit() } returns false
        torch.attach(camera)

        torch.enable(true)

        verify(exactly = 0) { cameraControl.enableTorch(any()) }
    }

    @Test
    fun enable_reachesTheAttachedCamera() {
        torch.attach(camera)

        torch.enable(true)

        verify(exactly = 1) { cameraControl.enableTorch(true) }
    }
}
