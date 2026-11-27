package app.grapheneos.camera.domain.sound.usecase

import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.data.sound.player.CameraSoundPlayer
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

interface PlayRecordingStartSound {
    suspend operator fun invoke(soundEnabled: Boolean)
}

internal class PlayRecordingStartSoundImpl @Inject constructor(
    private val cameraSoundPlayer: CameraSoundPlayer,
) : PlayRecordingStartSound {

    override suspend fun invoke(soundEnabled: Boolean) {
        if (!soundEnabled) return

        suspendCancellableCoroutine { continuation ->
            cameraSoundPlayer.play(CameraSound.RECORDING_START) {
                continuation.resume(Unit)
            }
        }
        delay(SOUND_TO_START_DELAY)
    }

    private companion object {
        private val SOUND_TO_START_DELAY = 10.milliseconds
    }
}
