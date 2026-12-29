package app.grapheneos.camera.ui.viewfinder.screen

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.grapheneos.camera.R
import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.permission.model.AppPermission
import app.grapheneos.camera.data.settings.model.VolumeKeyAction
import app.grapheneos.camera.domain.core.model.CameraEntryPoint
import app.grapheneos.camera.ui.camerabinding.CameraBinding
import app.grapheneos.camera.ui.camerabinding.CameraBindingFactory
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderCameraDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderCaptureDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderDialogDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderGalleryDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderLocationDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderModeDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderModeSwitchDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderOrientationDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderPermissionDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderRecordingDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderScreenWakeDelegate
import app.grapheneos.camera.ui.viewfinder.screen.delegate.ViewfinderSettingsDelegate
import app.grapheneos.camera.ui.viewfinder.screen.mapper.CameraBindSettingsMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.SwipeOutcomeMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderInteractionsMapper
import app.grapheneos.camera.ui.viewfinder.screen.mapper.ViewfinderUiStateMapper
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CameraAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.DialogAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.LifecycleAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.LocationAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.PermissionAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderNavEvent as NavEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderScreenEffect as Effect
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderCaptureEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.delegate.ViewfinderRecordingEvent
import app.grapheneos.camera.ui.viewfinder.screen.model.input.CaptureControl
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeDirection
import app.grapheneos.camera.ui.viewfinder.screen.model.input.SwipeOutcome
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ViewfinderInteractions
import app.grapheneos.camera.ui.viewfinder.screen.model.state.QuickVideoInput
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderCaptureResult
import app.grapheneos.camera.ui.viewfinder.screen.model.state.ViewfinderState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

interface ViewfinderScreenModel {

    val uiState: StateFlow<ViewfinderUiState>

    val effects: Flow<Effect>
    val navigationEvents: Flow<NavEvent>

    fun onAction(action: ViewfinderAction)
}

@HiltViewModel(assistedFactory = ViewfinderViewModel.Factory::class)
class ViewfinderViewModel @AssistedInject constructor(
    @Assisted private val initialMode: CameraMode?,
    @Assisted private val initialLensFacing: LensFacing?,
    @Assisted private val outputUri: Uri?,
    private val entryPoint: CameraEntryPoint,
    cameraBindingFactory: CameraBindingFactory,
    private val settingsDelegate: ViewfinderSettingsDelegate,
    private val modeDelegate: ViewfinderModeDelegate,
    private val cameraDelegate: ViewfinderCameraDelegate,
    private val captureDelegate: ViewfinderCaptureDelegate,
    private val recordingDelegate: ViewfinderRecordingDelegate,
    private val permissionDelegate: ViewfinderPermissionDelegate,
    private val locationDelegate: ViewfinderLocationDelegate,
    private val orientationDelegate: ViewfinderOrientationDelegate,
    private val screenWakeDelegate: ViewfinderScreenWakeDelegate,
    private val galleryDelegate: ViewfinderGalleryDelegate,
    private val dialogDelegate: ViewfinderDialogDelegate,
    private val modeSwitchDelegate: ViewfinderModeSwitchDelegate,
    cameraBindSettingsMapper: CameraBindSettingsMapper,
    private val swipeOutcomeMapper: SwipeOutcomeMapper,
    interactionsMapper: ViewfinderInteractionsMapper,
    uiStateMapper: ViewfinderUiStateMapper,
) : ViewModel(),
    ViewfinderScreenModel {

    private val stateHolder = ViewfinderStateHolder(
        initial = ViewfinderState(
            mode = resolveInitialMode(),
            requiresVideoModeOnly = entryPoint.requiresVideoModeOnly,
            isCaptureSession = entryPoint.isCaptureSession,
            showsCameraModeTabs = entryPoint.showsCameraModeTabs,
        ),
        interactionsMapper = interactionsMapper,
    )

    override val uiState: StateFlow<ViewfinderUiState> = stateHolder.derive { state ->
        uiStateMapper.map(
            state = state,
            interactions = stateHolder.interactions.value,
        )
    }

    override val effects: Flow<Effect> = stateHolder.effects
    override val navigationEvents: Flow<NavEvent> = stateHolder.navigationEvents

    private val state: ViewfinderState
        get() = stateHolder.state.value

    private val interactions: ViewfinderInteractions
        get() = stateHolder.interactions.value

    private var resumedWork: Job? = null

    private val cameraBindingClient = object : CameraBinding.Client {

        override val extensionMode: ExtensionMode?
            get() {
                return state.mode.extensionMode
            }

        // The scanner reads codes with the rear lens, whichever lens the camera used last.
        override val preferredLensFacing: LensFacing
            get() {
                return when {
                    state.isQrMode() -> LensFacing.BACK
                    else -> cameraDelegate.lensFacing
                }
            }

        override fun onCameraUnavailable() {
            emitEffect(Effect.ShowMessage(R.string.camera_provider_init_failure))
        }

        override fun prepareBind(): CameraBindSettings? {
            // A recording can be saved while the screen is away, and its result is shown before the
            // screen resumes: binding then would put the camera back to work behind the result.
            if (state.capture.hasResult()) return null

            captureDelegate.cancelPictureCapture()

            // Before the mapper reads it: the mode just slotted may store a different flash mode
            // than the one that was bound, and the ImageCapture is configured once, at build time.
            applyModeSettings()

            return cameraBindSettingsMapper.map(state)
        }

        // Only the scanner says it had to take the other lens.
        override fun onLensSelected(lensFacing: LensFacing) {
            if (state.isQrMode() && lensFacing != LensFacing.BACK) {
                emitEffect(Effect.ShowMessage(R.string.qr_rear_camera_unavailable))
            }

            cameraDelegate.holdPreviewFrame()
        }

        override fun onBindOutcome(outcome: BindOutcome) {
            cameraDelegate.refreshSessionState()
            handleBindOutcome(outcome)
        }
    }

    private val cameraBinding = cameraBindingFactory.create(cameraBindingClient)

    init {
        bindDelegates()
        applyInitialLens()
        prepareCaptureSession()
        trackSources()
        collectDelegateEvents()
    }

    private fun bindDelegates() {
        modeDelegate.bind(stateHolder)
        permissionDelegate.bind(stateHolder)
        screenWakeDelegate.bind(stateHolder)
        settingsDelegate.bind(stateHolder)
        locationDelegate.bind(stateHolder)
        recordingDelegate.bind(stateHolder)
        dialogDelegate.bind(stateHolder)
        modeSwitchDelegate.bind(stateHolder)
        cameraDelegate.bind(stateHolder)
        orientationDelegate.bind(stateHolder)

        captureDelegate.bind(
            scope = viewModelScope,
            stateHolder = stateHolder,
        )
        galleryDelegate.bind(
            scope = viewModelScope,
            stateHolder = stateHolder,
        )
    }

    private fun resolveInitialMode(): CameraMode {
        return when {
            entryPoint.requiresVideoModeOnly -> modeDelegate.defaultMode
            else -> initialMode ?: modeDelegate.defaultMode
        }
    }

    private fun applyInitialLens() {
        if (entryPoint.requiresVideoModeOnly) return

        initialLensFacing?.let(cameraDelegate::setLensFacing)
    }

    private fun prepareCaptureSession() {
        if (entryPoint.isCaptureSession) {
            captureDelegate.holdShutter()
        }
    }

    private fun trackSources() {
        viewModelScope.launch { cameraDelegate.trackSession() }
        viewModelScope.launch { settingsDelegate.trackSettings() }
        viewModelScope.launch { settingsDelegate.trackModeSettings() }
        viewModelScope.launch { settingsDelegate.trackSettingsPanelAvailability() }
        viewModelScope.launch { locationDelegate.trackGeoTagging() }
        viewModelScope.launch { recordingDelegate.trackRecorder() }
        viewModelScope.launch { captureDelegate.trackCapture() }
        viewModelScope.launch { galleryDelegate.trackLastCapturedItem() }
    }

    private fun collectDelegateEvents() {
        viewModelScope.launch {
            captureDelegate.captureEvents.collect { event ->
                onCaptureEvent(event)
            }
        }

        viewModelScope.launch {
            recordingDelegate.recordingEvents.collect { event ->
                onRecordingEvent(event)
            }
        }
    }

    override fun onAction(action: ViewfinderAction) {
        when (action) {
            is CameraAction -> onCameraAction(action)
            is CaptureAction -> onCaptureAction(action)
            is RecordingAction -> onRecordingAction(action)
            is LifecycleAction -> onLifecycleAction(action)
            is LocationAction -> onLocationAction(action)
            is SettingsAction -> onSettingsAction(action)
            is PermissionAction -> onPermissionAction(action)
            is DialogAction -> onDialogAction(action)
        }
    }

    private fun onCameraAction(action: CameraAction) {
        when (action) {
            is CameraAction.ModeSelected -> onModeSelected(action.mode)
            is CameraAction.ModeGroupSelected -> modeSwitchDelegate.selectGroup(action.group)
            is CameraAction.ModeStrip -> onModeStripAction(action)
            is CameraAction.LensSwitchClicked -> switchLens()
            is CameraAction.Preview -> onPreviewAction(action)
            is CameraAction.DisplayRotationChanged -> onDisplayRotationChanged(action.rotation)
        }
    }

    private fun onCaptureAction(action: CaptureAction) {
        when (action) {
            is CaptureAction.ShutterClicked -> takePicture()
            is CaptureAction.CaptureButtonClicked -> onCaptureButtonClicked()
            is CaptureAction.CaptureKeyPressed -> onCaptureKeyPressed()
            is CaptureAction.GalleryClicked -> onGalleryClicked()
            is CaptureAction.GalleryLongClicked -> onGalleryLongClicked()
            is CaptureAction.SelfTimerStartClicked -> captureDelegate.startSelfTimer()
            is CaptureAction.SelfTimerCancelClicked -> captureDelegate.cancelSelfTimer()
            is CaptureAction.StorageLocationNotFound -> galleryDelegate.onStorageLocationNotFound()
            is CaptureAction.CancelClicked -> captureDelegate.cancelSession()
            is CaptureAction.RetakeClicked -> retake()
            is CaptureAction.PlayResultClicked -> captureDelegate.playResult()
            is CaptureAction.VolumeKeyEvent -> onVolumeKeyEvent(action)
            is CaptureAction.ShutterHold -> onShutterHold(action)
        }
    }

    private fun onRecordingAction(action: RecordingAction) {
        when (action) {
            is RecordingAction.RecordingRequested -> startRecording()
            is RecordingAction.RecordingStopRequested -> recordingDelegate.requestStop()
            is RecordingAction.MuteToggled -> recordingDelegate.setMuted(action.muted)
            is RecordingAction.RecordingPauseToggled -> recordingDelegate.setPaused(action.paused)
        }
    }

    private fun onLifecycleAction(action: LifecycleAction) {
        when (action) {
            is LifecycleAction.ScreenCreated -> onScreenCreated(action.host)
            is LifecycleAction.ScreenDestroyed -> onScreenDestroyed()

            is LifecycleAction.PreviewStreamingStarted -> onPreviewStreamingStarted()
            is LifecycleAction.PreviewStreamingStopped -> {
                modeSwitchDelegate.onPreviewStreaming(false)
            }

            is LifecycleAction.ScreenStarted -> captureDelegate.onScreenStarted()
            is LifecycleAction.ScreenStopped -> onScreenStopped()

            is LifecycleAction.ScreenResumed -> onScreenResumed()
            is LifecycleAction.ScreenPaused -> onScreenPaused()

            is LifecycleAction.ScreenInteracted -> screenWakeDelegate.onScreenInteracted()
        }
    }

    private fun onLocationAction(action: LocationAction) {
        when (action) {
            is LocationAction.EnableLocationClicked -> emitEffect(Effect.Location.OpenSettings)
        }
    }

    private fun onSettingsAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.StatusBarClicked -> settingsDelegate.openSettingsPanel(action.setting)
            is SettingsAction.QuickSettingsButtonClicked -> settingsDelegate.openSettingsPanel()

            is SettingsAction.QuickSettingsButtonLongClicked -> {
                settingsDelegate.openCameraSettings(cameraDelegate.capabilities())
            }

            is SettingsAction.ScanAllCodesToggled -> {
                settingsDelegate.setScanAllCodes(action.enabled)
            }

            is SettingsAction.SettingsPanelVisibilityChanged -> {
                settingsDelegate.onSettingsPanelVisibilityChanged(action.visible)
            }
        }
    }

    private fun onPermissionAction(action: PermissionAction) {
        when (action) {
            is PermissionAction.RequestAnswered -> {
                onPermissionRequestAnswered(action.permission)
            }

            is PermissionAction.RationaleRequired -> {
                permissionDelegate.showDialog(action.permission)
            }
        }
    }

    private fun onDialogAction(action: DialogAction) {
        when (action) {
            is DialogAction.Dismissed -> dialogDelegate.dismiss()
            is DialogAction.QrResultDismissed -> dismissQrResult()
            is DialogAction.QrResultCopyClicked -> dialogDelegate.copy(action.text)
            is DialogAction.Choice -> onDialogChoice(action)

            is DialogAction.PictureFailureDetailsClicked -> {
                dialogDelegate.showPictureFailureDetails()
            }

            is DialogAction.PictureFailureDetailsCopyClicked -> {
                dialogDelegate.copyPictureFailureDetails()
            }
        }
    }

    private fun onModeStripAction(action: CameraAction.ModeStrip) {
        when (action) {
            is CameraAction.ModeStrip.Released -> modeSwitchDelegate.onStripReleased(action.mode)
            is CameraAction.ModeStrip.Settled -> onModeStripSettled(action.mode)
        }
    }

    private fun onPreviewAction(action: CameraAction.Preview) {
        when (action) {
            is CameraAction.Preview.Swiped -> onPreviewSwiped(action.direction)
            is CameraAction.Preview.Tapped -> settingsDelegate.closeSettingsPanel()
        }
    }

    private fun onDialogChoice(action: DialogAction.Choice) {
        dialogDelegate.close()

        when (action) {
            is DialogAction.Choice.PermissionSettingsClicked -> {
                permissionDelegate.openSettings()
            }

            is DialogAction.Choice.RecordWithoutAudioClicked -> {
                recordWithoutAudio()
            }

            is DialogAction.Choice.CameraSettingsClicked -> {
                settingsDelegate.openCameraSettings(cameraDelegate.capabilities())
            }
        }
    }

    private fun onVolumeKeyEvent(event: CaptureAction.VolumeKeyEvent) {
        if (state.settings.volumeKeyAction != VolumeKeyAction.SHUTTER) return

        when (event) {
            is CaptureAction.VolumeKeyEvent.Pressed -> Unit

            is CaptureAction.VolumeKeyEvent.LongPressed -> {
                recordingDelegate.holdVolumeKey(event.key)
            }

            is CaptureAction.VolumeKeyEvent.Released -> {
                when (state.recording.heldVolumeKey) {
                    null -> onCaptureKeyPressed()
                    else -> recordingDelegate.releaseVolumeKey(event.key)
                }
            }

            is CaptureAction.VolumeKeyEvent.Canceled -> {
                recordingDelegate.releaseVolumeKey(event.key)
            }
        }
    }

    private fun onShutterHold(action: CaptureAction.ShutterHold) {
        when (action) {
            is CaptureAction.ShutterHold.Started -> {
                recordingDelegate.startQuickVideo(QuickVideoInput.SHUTTER)
            }

            is CaptureAction.ShutterHold.Released -> {
                recordingDelegate.releaseQuickVideo(QuickVideoInput.SHUTTER)
            }

            is CaptureAction.ShutterHold.Locked -> recordingDelegate.lockQuickVideo()
        }
    }

    private fun onCaptureEvent(event: ViewfinderCaptureEvent) {
        when (event) {
            is ViewfinderCaptureEvent.SelfTimerFinished -> takePicture()

            is ViewfinderCaptureEvent.PhotoCaptured -> {
                showCaptureResult(ViewfinderCaptureResult.Photo(image = event.photo))
            }

            is ViewfinderCaptureEvent.Saved -> {
                galleryDelegate.recordCapturedItem(event.item)
            }

            is ViewfinderCaptureEvent.StorageLocationNotFound -> {
                galleryDelegate.onStorageLocationNotFound()
            }

            is ViewfinderCaptureEvent.ThumbnailReady -> {
                galleryDelegate.showThumbnail(
                    thumbnail = event.thumbnail,
                    item = event.item,
                )
            }
        }
    }

    private fun onRecordingEvent(event: ViewfinderRecordingEvent) {
        when (event) {
            // Audio can still be switched on while the output is being created.
            is ViewfinderRecordingEvent.ReadyToStart -> when {
                state.recording.quickVideo != null -> recordingDelegate.startPreparedRecording()
                permissionDelegate.requestMissingMicrophone() -> recordingDelegate.requestStop()
                else -> recordingDelegate.startPreparedRecording()
            }

            is ViewfinderRecordingEvent.OutputUnavailable -> {
                galleryDelegate.onStorageLocationNotFound()
            }

            is ViewfinderRecordingEvent.CaptureResultSaved -> {
                showCaptureResult(
                    ViewfinderCaptureResult.Video(
                        uri = event.uri,
                        image = cameraDelegate.currentPreviewFrame(),
                    ),
                )
            }

            is ViewfinderRecordingEvent.Saved -> {
                galleryDelegate.recordCapturedItem(event.item)
                galleryDelegate.showRecordingThumbnail(event.item)
            }
        }
    }

    private fun onDisplayRotationChanged(rotation: DeviceOrientation) {
        cameraBinding.setPreviewRotation(rotation)
        orientationDelegate.setDisplayRotation(rotation)
    }

    private fun onModeSelected(mode: CameraMode) {
        if (interactions.canSwitchMode) {
            switchMode(mode)
        }
    }

    private fun switchMode(mode: CameraMode) {
        if (!modeDelegate.select(mode)) return

        cameraBinding.rebind()

        // A mode can change with no touch involved, so the strip follows the camera and not the
        // other way round - the camera's mode, because an extension that fails to bind falls back
        // to another mode from inside the rebind. Left until after that rebind, which blocks
        // the main thread for long enough to swallow the animation whole.
        modeSwitchDelegate.followCamera()
    }

    private fun onModeStripSettled(mode: CameraMode) {
        when {
            state.modeStrip.pendingMode != mode -> Unit
            canSettleOn(mode) -> switchMode(mode)
            else -> modeSwitchDelegate.cancelSwitch()
        }
    }

    private fun canSettleOn(mode: CameraMode): Boolean {
        return interactions.canSwitchMode &&
            mode != state.mode &&
            mode in state.session.availableModes
    }

    private fun onPreviewSwiped(direction: SwipeDirection) {
        val outcome = swipeOutcomeMapper.map(
            direction = direction,
            state = state,
            interactions = interactions,
        )

        when (outcome) {
            null -> Unit
            is SwipeOutcome.ShowQrFormats -> emitEffect(Effect.ShowQrFormats)
            is SwipeOutcome.SwitchLens -> switchLens()
            is SwipeOutcome.SelectAdjacentMode -> {
                modeSwitchDelegate.selectAdjacentMode(outcome.offset)
            }
        }
    }

    private fun switchLens() {
        if (!interactions.canSwitchLens || cameraBinding.switchLens()) return

        val message = when (cameraDelegate.lensFacing.opposite()) {
            LensFacing.BACK -> R.string.rear_camera_unavailable
            LensFacing.FRONT -> R.string.front_camera_unavailable
        }
        emitEffect(Effect.ShowMessage(message))
    }

    private fun onCaptureButtonClicked() {
        settleModeStrip()
        performCaptureControl(interactions.captureControl)
    }

    private fun onCaptureKeyPressed() {
        settleModeStrip()
        when (val control = interactions.captureControl) {
            CaptureControl.TOGGLE_TORCH, CaptureControl.CONFIRM_RESULT -> Unit
            else -> performCaptureControl(control)
        }
    }

    private fun settleModeStrip() {
        state.modeStrip.pendingMode?.let(::onModeStripSettled)
    }

    private fun performCaptureControl(control: CaptureControl) {
        when (control) {
            CaptureControl.NONE -> Unit
            CaptureControl.TAKE_PICTURE -> takePicture()
            CaptureControl.START_SELF_TIMER -> captureDelegate.startSelfTimer()
            CaptureControl.CANCEL_SELF_TIMER -> captureDelegate.cancelSelfTimer()
            CaptureControl.START_RECORDING -> startRecording()
            CaptureControl.STOP_RECORDING -> recordingDelegate.requestStop()
            CaptureControl.TOGGLE_TORCH -> cameraDelegate.toggleTorch()
            CaptureControl.CONFIRM_RESULT -> captureDelegate.confirmResult(outputUri)
        }
    }

    private fun onGalleryClicked() {
        if (interactions.canOpenGallery) {
            galleryDelegate.openGallery()
        }
    }

    private fun onGalleryLongClicked() {
        if (interactions.canOpenGallery) {
            galleryDelegate.shareLastCapturedItem()
        }
    }

    private fun takePicture() {
        when {
            state.capture.isShutterHeld || !cameraDelegate.isCameraReady -> Unit

            !state.session.canTakePicture -> {
                emitEffect(
                    Effect.ShowMessage(R.string.unsupported_taking_picture_while_recording),
                )
            }

            state.capture.picture.isTaking -> Unit

            state.isCaptureSession -> {
                emitEffect(Effect.ShowMessage(R.string.capturing_image))
                captureDelegate.takePreviewPicture()
            }

            else -> captureDelegate.takePicture()
        }
    }

    private fun showCaptureResult(result: ViewfinderCaptureResult) {
        captureDelegate.showResult(result)
        cameraDelegate.unbindCamera()
    }

    private fun retake() {
        captureDelegate.discardResult()
        cameraBinding.rebind()
    }

    private fun startRecording() {
        val isStartBlocked = state.capture.isShutterHeld ||
            !cameraDelegate.canRecord ||
            state.recording.isActive()

        if (isStartBlocked || permissionDelegate.requestMissingMicrophone()) return

        recordingDelegate.prepareRecording(
            includeLocation = state.includesLocation(),
            outputUri = outputUri,
        )
    }

    private fun onMicrophonePermissionAnswered() {
        when {
            AppPermission.MICROPHONE in state.missingPermissions -> {
                permissionDelegate.showDialog(AppPermission.MICROPHONE)
            }

            else -> {
                recordingDelegate.retryOnceStreaming()
                cameraBinding.rebind()
            }
        }
    }

    private fun recordWithoutAudio() {
        settingsDelegate.setIncludeAudio(false)

        startRecording()
    }

    private fun onScreenCreated(host: ViewfinderHost) {
        cameraBinding.onScreenCreated(host.previewTarget)
        cameraDelegate.onScreenCreated(host)
        captureDelegate.onScreenCreated(host)
        galleryDelegate.onScreenCreated(host)
    }

    private fun onScreenDestroyed() {
        cameraBinding.onScreenDestroyed()
        cameraDelegate.onScreenDestroyed()
        captureDelegate.onScreenDestroyed()
        galleryDelegate.onScreenDestroyed()
        recordingDelegate.onScreenDestroyed()
    }

    private fun onScreenStopped() {
        captureDelegate.onScreenStopped()

        // Stop explicitly rather than letting the unbind tear the recording down for us.
        if (state.recording.isActive()) {
            cameraDelegate.holdPreviewFrame()
            recordingDelegate.requestStop()
        }
    }

    private fun onScreenResumed() {
        permissionDelegate.refresh()
        galleryDelegate.refreshThumbnail()

        startResumedWork()

        when {
            AppPermission.CAMERA in state.missingPermissions -> {
                permissionDelegate.request(
                    permission = AppPermission.CAMERA,
                    explainsFirst = true,
                )
            }

            else -> {
                val keepsBoundCamera = state.session.isQrResultShown ||
                    state.isReviewingRecordedVideo()

                cameraBinding.start(forced = !keepsBoundCamera)
            }
        }
    }

    private fun startResumedWork() {
        resumedWork?.cancel()
        resumedWork = viewModelScope.launch {
            launch { orientationDelegate.trackOrientation() }
            launch { locationDelegate.trackLocation() }
            launch { screenWakeDelegate.keepScreenAwake() }
            launch { settingsDelegate.rebindRequests().collect { cameraBinding.rebind() } }
        }
    }

    private fun onScreenPaused() {
        settleModeStrip()
        captureDelegate.cancelSelfTimer()

        if (!state.isQrMode()) {
            captureDelegate.cancelPictureCapture()
        }

        resumedWork?.cancel()
    }

    private fun onPermissionRequestAnswered(permission: AppPermission) {
        permissionDelegate.refresh()

        when (permission) {
            AppPermission.MICROPHONE -> onMicrophonePermissionAnswered()
            AppPermission.CAMERA -> Unit
            AppPermission.LOCATION -> Unit
        }
    }

    private fun onPreviewStreamingStarted() {
        modeSwitchDelegate.onPreviewStreaming(true)
        applyModeSettings()

        if (recordingDelegate.takeRetry()) {
            startRecording()
        }
    }

    private fun applyModeSettings() {
        slotCurrentMode()

        cameraDelegate.applyFlashMode(state.modeSettings.flashMode)
    }

    private fun dismissQrResult() {
        cameraDelegate.dismissQrResult()

        cameraBinding.rebind()
    }

    private fun handleBindOutcome(outcome: BindOutcome) {
        when (outcome) {
            BindOutcome.FAILED -> emitEffect(Effect.ShowMessage(R.string.bind_failure))

            BindOutcome.EXTENSION_UNUSABLE -> {
                emitEffect(Effect.ShowMessage(R.string.extension_mode_unavailable))

                // The bind never completed: currentMode still names the mode that was just
                // disabled and nothing is rendering into the preview. Refreshing the tabs
                // alone would only *visually* select another tab, leaving a frozen preview
                // behind a lying tab bar. Switch for real -- switchMode() rebinds, moves the
                // highlight and refreshes the tabs. Recursion stops because the default mode
                // uses no extension.
                switchMode(modeDelegate.defaultMode)
            }

            BindOutcome.BOUND -> {
                cameraDelegate.announceBind()
            }
        }
    }

    private fun slotCurrentMode() {
        settingsDelegate.selectModeSlot(
            ModeSlot(
                mode = state.mode,
                lensFacing = cameraDelegate.lensFacing,
            ),
        )
    }

    private fun emitEffect(effect: Effect) {
        stateHolder.postEffect(effect)
    }

    @AssistedFactory
    interface Factory {
        fun create(
            initialMode: CameraMode?,
            initialLensFacing: LensFacing?,
            outputUri: Uri?,
        ): ViewfinderViewModel
    }
}
