package app.grapheneos.camera.ui.settingvalues

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.ModeNight
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined._30fpsSelect
import androidx.compose.material.icons.outlined._60fpsSelect
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import app.grapheneos.camera.R
import app.grapheneos.camera.data.core.model.AspectRatio
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.data.core.model.VideoQuality
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun flashLabel(mode: FlashMode): String {
    return when (mode) {
        FlashMode.OFF -> stringResource(R.string.quick_settings_off)
        FlashMode.AUTO -> stringResource(R.string.quick_settings_auto)
        FlashMode.ON -> stringResource(R.string.quick_settings_on)
        FlashMode.LOW_LIGHT_BOOST -> stringResource(R.string.quick_settings_low_light)
        FlashMode.SELF_ILLUMINATION -> stringResource(R.string.self_illumination)
    }
}

@Composable
internal fun selfTimerLabel(duration: Duration): String {
    return when (duration) {
        Duration.ZERO -> stringResource(R.string.quick_settings_off)
        else -> stringResource(R.string.quick_settings_seconds, duration.inWholeSeconds.toInt())
    }
}

@Composable
internal fun aspectRatioLabel(ratio: AspectRatio): String {
    return when (ratio) {
        AspectRatio.RATIO_4_3 -> stringResource(R.string.aspect_ratio_4_3)
        AspectRatio.RATIO_16_9 -> stringResource(R.string.aspect_ratio_16_9)
    }
}

@Composable
internal fun frameRateLabel(frameRate: VideoFrameRate): String {
    return stringResource(R.string.quick_settings_fps, frameRate.framesPerSecond)
}

internal fun flashIcon(mode: FlashMode): ImageVector {
    return when (mode) {
        FlashMode.OFF -> Icons.Outlined.FlashOff
        FlashMode.AUTO -> Icons.Outlined.FlashAuto
        FlashMode.ON -> Icons.Outlined.FlashOn
        FlashMode.LOW_LIGHT_BOOST -> Icons.Outlined.ModeNight
        FlashMode.SELF_ILLUMINATION -> Icons.Outlined.Lightbulb
    }
}

@Composable
internal fun selfTimerIcon(duration: Duration): ImageVector {
    return when (duration) {
        Duration.ZERO -> ImageVector.vectorResource(R.drawable.self_timer_off)
        3.seconds -> ImageVector.vectorResource(R.drawable.self_timer_3)
        5.seconds -> ImageVector.vectorResource(R.drawable.self_timer_5)
        10.seconds -> ImageVector.vectorResource(R.drawable.self_timer_10)
        else -> Icons.Outlined.Timer
    }
}

@Composable
internal fun videoQualityIcon(quality: VideoQuality): ImageVector {
    return when (quality) {
        VideoQuality.UHD -> ImageVector.vectorResource(R.drawable.video_quality_uhd)
        VideoQuality.FHD -> ImageVector.vectorResource(R.drawable.video_quality_fhd)
        VideoQuality.HD -> ImageVector.vectorResource(R.drawable.video_quality_hd)
        VideoQuality.SD -> ImageVector.vectorResource(R.drawable.video_quality_sd)
        VideoQuality.HIGHEST -> Icons.Outlined.HighQuality
    }
}

@Composable
internal fun aspectRatioIcon(ratio: AspectRatio): ImageVector {
    return when (ratio) {
        AspectRatio.RATIO_4_3 -> ImageVector.vectorResource(R.drawable.aspect_ratio_4_3)
        AspectRatio.RATIO_16_9 -> ImageVector.vectorResource(R.drawable.aspect_ratio_16_9)
    }
}

internal fun frameRateIcon(frameRate: VideoFrameRate): ImageVector {
    return when (frameRate) {
        VideoFrameRate.FPS_30 -> Icons.Outlined._30fpsSelect
        VideoFrameRate.FPS_60 -> Icons.Outlined._60fpsSelect
    }
}
