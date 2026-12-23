package app.grapheneos.camera.data.core.model

enum class CameraMode(
    val extensionMode: ExtensionMode?,
) {
    QR_SCAN(null),
    AUTO(ExtensionMode.AUTO),
    FACE_RETOUCH(ExtensionMode.FACE_RETOUCH),
    PORTRAIT(ExtensionMode.BOKEH),
    NIGHT(ExtensionMode.NIGHT),
    HDR(ExtensionMode.HDR),
    PHOTO(null),
    VIDEO(null),
    MANUAL(null),
    ;

    val category: CameraModeCategory
        get() {
            return when (this) {
                QR_SCAN -> CameraModeCategory.QR
                AUTO -> CameraModeCategory.PHOTO
                FACE_RETOUCH -> CameraModeCategory.PHOTO
                PORTRAIT -> CameraModeCategory.PHOTO
                NIGHT -> CameraModeCategory.PHOTO
                HDR -> CameraModeCategory.PHOTO
                PHOTO -> CameraModeCategory.PHOTO
                VIDEO -> CameraModeCategory.VIDEO
                MANUAL -> CameraModeCategory.PHOTO
            }
        }

    val group: ModeGroup
        get() {
            return when (category) {
                CameraModeCategory.QR -> ModeGroup.PHOTO
                CameraModeCategory.PHOTO -> ModeGroup.PHOTO
                CameraModeCategory.VIDEO -> ModeGroup.VIDEO
            }
        }
}
