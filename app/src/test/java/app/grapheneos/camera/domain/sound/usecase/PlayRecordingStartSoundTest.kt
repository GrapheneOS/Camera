package app.grapheneos.camera.domain.sound.usecase

import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.data.sound.player.CameraSoundPlayer
import app.grapheneos.camera.testutil.settingsRepositoryOver
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayRecordingStartSoundTest {

    private val storedSettings = MutableStateFlow(CameraSettings())
    private val cameraSoundPlayer = mockk<CameraSoundPlayer>(relaxed = true)

    @Test
    fun startSound_returnsOnlyOnceItHasFinished() {
        val onFinished = slot<() -> Unit>()
        every { cameraSoundPlayer.play(CameraSound.RECORDING_START, capture(onFinished)) } just Runs

        runTest {
            val playing = async { createPlayRecordingStartSound()() }
            runCurrent()
            assertFalse(playing.isCompleted)

            onFinished.captured()
            advanceUntilIdle()

            assertTrue(playing.isCompleted)
        }
    }

    @Test
    fun soundReportedFinishedTwice_doesNotFail() {
        every { cameraSoundPlayer.play(CameraSound.RECORDING_START, any()) } answers {
            val onFinished = secondArg<() -> Unit>()
            onFinished()
            onFinished()
        }

        runTest {
            createPlayRecordingStartSound()()
        }
    }

    @Test
    fun cameraSoundsOff_playNothing() {
        storedSettings.value = CameraSettings(enableCameraSounds = false)

        runTest {
            createPlayRecordingStartSound()()
        }

        verify(exactly = 0) { cameraSoundPlayer.play(any(), any()) }
    }

    private fun createPlayRecordingStartSound(): PlayRecordingStartSound {
        return PlayRecordingStartSoundImpl(
            settingsRepository = settingsRepositoryOver(storedSettings),
            cameraSoundPlayer = cameraSoundPlayer,
        )
    }
}
