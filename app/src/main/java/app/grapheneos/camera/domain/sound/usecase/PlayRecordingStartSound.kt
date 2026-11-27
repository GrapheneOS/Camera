package app.grapheneos.camera.domain.sound.usecase

import app.grapheneos.camera.data.settings.repository.SettingsRepository
import app.grapheneos.camera.data.sound.model.CameraSound
import app.grapheneos.camera.data.sound.player.CameraSoundPlayer
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

interface PlayRecordingStartSound {
    suspend operator fun invoke()
}

internal class PlayRecordingStartSoundImpl @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val cameraSoundPlayer: CameraSoundPlayer,
) : PlayRecordingStartSound {

    override suspend fun invoke() {
        if (!settingsRepository.settings.value.enableCameraSounds) return

        val finished = CompletableDeferred<Unit>()
        cameraSoundPlayer.play(CameraSound.RECORDING_START) {
            finished.complete(Unit)
        }
        finished.await()

        delay(SOUND_TO_START_DELAY)
    }

    private companion object {
        private val SOUND_TO_START_DELAY = 10.milliseconds
    }
}
