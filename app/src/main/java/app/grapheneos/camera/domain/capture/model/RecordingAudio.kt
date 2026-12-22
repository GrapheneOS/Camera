package app.grapheneos.camera.domain.capture.model

enum class RecordingAudio {
    NONE,
    ON,
    MUTED,
    ;

    fun withMuted(muted: Boolean): RecordingAudio {
        return when {
            this == NONE -> NONE
            muted -> MUTED
            else -> ON
        }
    }
}
