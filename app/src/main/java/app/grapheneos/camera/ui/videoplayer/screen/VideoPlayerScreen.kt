package app.grapheneos.camera.ui.videoplayer.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.core.effect.CollectEvents
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.preview.PreviewScreenLightDark
import app.grapheneos.camera.ui.mediaviewer.components.SystemBarsVisibilityEffect
import app.grapheneos.camera.ui.mediaviewer.components.ViewerLeftEffect
import app.grapheneos.camera.ui.mediaviewer.components.ViewerTopBar
import app.grapheneos.camera.ui.mediaviewer.components.animateViewerBackgroundAsState
import app.grapheneos.camera.ui.mediaviewer.components.video.VideoControls
import app.grapheneos.camera.ui.mediaviewer.components.video.VideoSurface
import app.grapheneos.camera.ui.mediaviewer.components.video.keepScreenOnWhen
import app.grapheneos.camera.ui.mediaviewer.playback.VideoPlaybackUiModel
import app.grapheneos.camera.ui.videoplayer.screen.model.VideoPlayerAction as Action
import app.grapheneos.camera.ui.videoplayer.screen.model.VideoPlayerUiState as UiState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun VideoPlayerScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    screenModel: VideoPlayerScreenModel = hiltViewModel<VideoPlayerViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()
    val videoPosition = screenModel.videoPosition.collectAsStateWithLifecycle()
    val effectHandler = rememberVideoPlayerEffectHandler(onNavigateBack)

    ViewerLeftEffect(
        onLeave = { screenModel.onAction(Action.ScreenStopped) },
    )

    CollectEvents(
        events = screenModel.effects,
        onEvent = effectHandler::handle,
    )

    SystemBarsVisibilityEffect(visible = uiState.areControlsVisible)

    VideoPlayerContent(
        uiState = uiState,
        videoPosition = { videoPosition.value },
        onAction = screenModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
private fun VideoPlayerContent(
    uiState: UiState,
    videoPosition: () -> Duration,
    onAction: (Action) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateViewerBackgroundAsState(uiState.areControlsVisible)
    val video = uiState.video as? VideoPlaybackUiModel.Active

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = { onAction(Action.ScreenTapped) },
            )
            .keepScreenOnWhen(video?.isPlaying == true),
        contentAlignment = Alignment.Center,
    ) {
        if (video != null) {
            VideoSurface(
                aspectRatio = video.aspectRatio,
                renderedOutputId = video.renderedOutputId,
                onOutputChange = { change -> onAction(Action.OutputChanged(change)) },
            )
        }

        AnimatedVisibility(
            visible = uiState.areControlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ViewerTopBar(
                    navigation = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    },
                )
                Spacer(modifier = Modifier.weight(1f))
                if (video != null) {
                    VideoPlayerControls(
                        video = video,
                        isMuted = uiState.isMuted,
                        position = videoPosition,
                        onAction = onAction,
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerControls(
    video: VideoPlaybackUiModel.Active,
    isMuted: Boolean,
    position: () -> Duration,
    onAction: (Action) -> Unit,
) {
    VideoControls(
        isPlaying = video.isPlaying,
        isMuted = isMuted,
        position = position(),
        duration = video.duration,
        onPlayPauseClick = { onAction(Action.PlayPauseClicked) },
        onMuteClick = { onAction(Action.MuteClicked) },
        onSeek = { seekPosition -> onAction(Action.SeekDragged(seekPosition)) },
        onSeekFinished = { onAction(Action.SeekReleased) },
    )
}

@PreviewScreenLightDark
@Composable
private fun VideoPlayerContentPreview() {
    CameraPreviewTheme {
        VideoPlayerContent(
            uiState = UiState(
                video = VideoPlaybackUiModel.Active(
                    isPlaying = true,
                    duration = 12.seconds,
                    aspectRatio = 16f / 9f,
                ),
            ),
            videoPosition = { 5.seconds },
            onAction = {},
            onNavigateBack = {},
        )
    }
}
