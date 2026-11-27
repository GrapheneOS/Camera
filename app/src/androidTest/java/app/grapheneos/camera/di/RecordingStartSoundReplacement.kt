package app.grapheneos.camera.di

import app.grapheneos.camera.domain.sound.usecase.PlayRecordingStartSound
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class RecordingStartSoundReplacement @Inject constructor() {
    var sound: PlayRecordingStartSound? = null
}
