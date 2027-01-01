package app.grapheneos.camera.data.camera.session

import android.annotation.SuppressLint
import android.util.Log
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.UseCase
import androidx.camera.core.featuregroup.GroupableFeature
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.lifecycle.Lifecycle
import app.grapheneos.camera.data.camera.mapper.CameraFlashMapper
import app.grapheneos.camera.data.camera.mapper.CameraXConstantsMapper
import app.grapheneos.camera.data.camera.model.BindOutcome
import app.grapheneos.camera.data.camera.model.BoundCamera
import app.grapheneos.camera.data.camera.model.CameraBindRequest
import app.grapheneos.camera.data.camera.model.CameraBindSettings
import app.grapheneos.camera.data.camera.model.CameraCapabilities
import app.grapheneos.camera.data.camera.model.CameraSessionEvent
import app.grapheneos.camera.data.camera.model.CameraSessionPlan
import app.grapheneos.camera.data.camera.model.ExtensionKey
import app.grapheneos.camera.data.camera.model.FeatureGroupRequest
import app.grapheneos.camera.data.camera.model.HighFrameRateSupport
import app.grapheneos.camera.data.camera.model.InVideoSnapshotSupport
import app.grapheneos.camera.data.camera.model.LensFeatures
import app.grapheneos.camera.data.camera.model.PhotoBindRequest
import app.grapheneos.camera.data.camera.model.PreviewTarget
import app.grapheneos.camera.data.camera.model.QR_SCAN_AREA_RATIO
import app.grapheneos.camera.data.camera.model.QrBindSettings
import app.grapheneos.camera.data.camera.model.QuickVideoBinding
import app.grapheneos.camera.data.camera.repository.CameraAdjustmentRepository
import app.grapheneos.camera.data.camera.repository.CameraProviderSource
import app.grapheneos.camera.data.camera.session.ZoomControl.Restoration
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.ExtensionMode
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.model.VideoFrameRate
import app.grapheneos.camera.di.core.CameraSessionScope
import app.grapheneos.camera.di.core.MainImmediateDispatcher
import app.grapheneos.camera.di.core.QrAnalysisDispatcher
import com.google.zxing.BarcodeFormat
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal const val CAMERA_EVENT_BUFFER_CAPACITY = 64

interface CameraSession {
    val events: Flow<CameraSessionEvent>
    val boundCamera: StateFlow<BoundCamera?>

    val cameraProvider: ProcessCameraProvider?
    val extensionsAvailable: Boolean
    val isManualSensorSupported: Boolean
    val isActive: Boolean

    var lensFacing: LensFacing
    val camera: Camera?
    val imageCapture: ImageCapture?
    val videoCapture: VideoCapture<Recorder>?

    val sensorOrientationDegrees: Int?

    fun setPreviewTarget(target: PreviewTarget?)
    fun initialize(forced: Boolean, extensionMode: ExtensionMode?)
    fun probeUnknownExtensions(onRestart: () -> Unit, onSettled: () -> Unit)

    fun isLensFacingSupported(lensFacing: LensFacing, extensionMode: ExtensionMode?): Boolean
    fun selectLensFacing(lensFacing: LensFacing)

    fun bind(settings: CameraBindSettings): BindOutcome
    fun unbind()
    fun capabilities(): CameraCapabilities

    fun setPreviewRotation(rotation: DeviceOrientation)
    fun setCaptureOrientation(orientation: DeviceOrientation)

    /** Applied to the camera only once it is bound in [slot]; until then it waits for that bind. */
    fun setFlashMode(
        flashMode: FlashMode,
        slot: ModeSlot,
    )

    fun setBarcodeFormats(barcodeFormats: Set<BarcodeFormat>)
}

@SuppressLint("UnsafeOptInUsageError")
internal class CameraSessionImpl @Inject constructor(
    private val cameraProviderSource: CameraProviderSource,
    private val cameraAdjustmentRepository: CameraAdjustmentRepository,
    private val cameraExtensions: CameraExtensions,
    private val cameraFeatureSupport: CameraFeatureSupport,
    private val featureGroupRequestResolver: FeatureGroupRequestResolver,
    private val snapshotSupportProbe: SnapshotSupportProbe,
    private val quickVideoSupportProbe: QuickVideoSupportProbe,
    private val cameraProbeCache: CameraProbeCache,
    private val cameraSessionPlanFactory: CameraSessionPlanFactory,
    private val boundCameraFactory: BoundCameraFactory,
    private val photoResolutionSupport: PhotoResolutionSupport,
    private val videoBitrateSupport: VideoBitrateSupport,
    private val cameraXConstantsMapper: CameraXConstantsMapper,
    private val flashMapper: CameraFlashMapper,
    private val zoomControl: ZoomControl,
    private val focusControl: FocusControl,
    private val exposureControl: ExposureControl,
    private val manualControl: ManualControl,
    private val sceneLightControl: SceneLightControl,
    @QrAnalysisDispatcher qrAnalysisDispatcher: CoroutineDispatcher,
    @MainImmediateDispatcher private val mainDispatcher: CoroutineDispatcher,
    @CameraSessionScope private val scope: CoroutineScope,
) : CameraSession {

    private val _events = MutableSharedFlow<CameraSessionEvent>(
        extraBufferCapacity = CAMERA_EVENT_BUFFER_CAPACITY,
    )
    override val events: Flow<CameraSessionEvent> = _events.asSharedFlow()

    private val _boundCamera = MutableStateFlow<BoundCamera?>(null)
    override val boundCamera: StateFlow<BoundCamera?> = _boundCamera.asStateFlow()

    override var cameraProvider: ProcessCameraProvider? = null

    override val extensionsAvailable: Boolean
        get() {
            return cameraExtensions.isAvailable && cameraProvider != null
        }

    override val isManualSensorSupported: Boolean
        get() {
            val provider = cameraProvider ?: return false
            return cameraFeatureSupport.hasManualSensor(provider)
        }

    override val isActive: Boolean
        get() {
            val lifecycle = previewTarget?.lifecycleOwner?.lifecycle ?: return false

            return lifecycle.currentState != Lifecycle.State.DESTROYED
        }

    override var lensFacing = DEFAULT_LENS_FACING

    override var camera: Camera? = null

    override var imageCapture: ImageCapture? = null

    override var videoCapture: VideoCapture<Recorder>? = null

    override val sensorOrientationDegrees: Int?
        get() {
            return camera?.cameraInfo?.sensorRotationDegrees
        }

    private var previewTarget: PreviewTarget? = null

    private var cameraSelector: CameraSelector = cameraSelectorFor(DEFAULT_LENS_FACING)

    private var preview: Preview? = null

    private var iAnalyzer: ImageAnalysis? = null
    private var qrAnalyzer: QrCodeAnalyzer? = null

    private var captureRotation: Int? = null
    private var previewRotation: Int? = null

    private var requestedFlashMode: FlashMode = FlashMode.OFF
    private var videoFrameRate: VideoFrameRate = VideoFrameRate.FPS_30

    private val mainExecutor: Executor = mainDispatcher.asExecutor()
    private val qrAnalysisExecutor: Executor = qrAnalysisDispatcher.asExecutor()

    private var qrAutofocusJob: Job? = null

    override fun setPreviewTarget(target: PreviewTarget?) {
        previewTarget = target

        if (target == null) {
            forgetBoundCamera()
        }
    }

    override fun initialize(
        forced: Boolean,
        extensionMode: ExtensionMode?,
    ) {
        if (cameraProvider != null) return

        cameraProviderSource.acquireProvider { provider ->
            when (provider) {
                null -> _events.tryEmit(CameraSessionEvent.CameraProviderUnavailable)
                else -> onCameraProviderReady(provider, forced, extensionMode)
            }
        }
    }

    override fun probeUnknownExtensions(
        onRestart: () -> Unit,
        onSettled: () -> Unit,
    ) {
        cameraExtensions.probeUnknown(
            isActive = { isActive },
            onRestart = onRestart,
            onSettled = onSettled,
        )
    }

    override fun isLensFacingSupported(
        lensFacing: LensFacing,
        extensionMode: ExtensionMode?,
    ): Boolean {
        val provider = cameraProvider ?: return false
        val selector = when {
            extensionMode == null || !cameraExtensions.isAvailable -> cameraSelectorFor(lensFacing)
            else -> cameraExtensions.selector(
                lensFacing = lensFacing,
                extensionMode = extensionMode,
            )
        }

        return selector != null && provider.hasCamera(selector)
    }

    override fun selectLensFacing(lensFacing: LensFacing) {
        cameraSelector = cameraSelectorFor(lensFacing)
    }

    override fun bind(settings: CameraBindSettings): BindOutcome {
        val provider = requireNotNull(cameraProvider) { "Camera provider is not ready yet" }
        val target = requireNotNull(previewTarget) { "No screen to show the camera on" }

        unbind()

        videoFrameRate = settings.video?.frameRate ?: VideoFrameRate.FPS_30

        val appliedExtension = settings.mode.extensionMode?.let(::applyExtension)

        // Asked of the selector this bind uses, extensions included: an extension mode decides for
        // itself whether it can produce Ultra HDR.
        val cameraInfo = currentCameraInfoOrNull()
        val features = cameraInfo?.let(cameraFeatureSupport::features) ?: LensFeatures()
        val videoFeatureGroup = featureGroupRequestResolver.resolve(
            cameraInfo = cameraInfo,
            lensFacing = lensFacing,
            aspectRatio = settings.aspectRatio,
            video = settings.video,
            features = features,
        )
        val quickVideo = quickVideoSupportProbe.binding(
            cameraInfo = cameraInfo,
            lensFacing = lensFacing,
            extensionMode = appliedExtension?.extensionMode,
            settings = settings,
            features = features,
        )
        val photo = photoBindRequest(
            settings = settings,
            features = features,
            quickVideo = quickVideo,
        )
        val plan = createPlan(
            settings = settings,
            photo = photo,
            featureGroup = videoFeatureGroup.request,
            quickVideo = quickVideo,
        )
        val useCases = useCasesFor(
            settings = settings,
            plan = plan,
            target = target,
            cameraInfo = cameraInfo,
            featureGroup = videoFeatureGroup.request,
        ) ?: return BindOutcome.FAILED

        applyCaptureRotation()

        val failure = bindUseCases(
            provider = provider,
            target = target,
            useCases = useCases,
            plan = plan,
            featureGroup = videoFeatureGroup.request,
        )

        return outcomeOf(
            failure = failure,
            settings = settings,
            highFrameRate = videoFeatureGroup.highFrameRate,
            appliedExtension = appliedExtension,
            quickVideo = quickVideo,
        )
    }

    private fun outcomeOf(
        failure: RuntimeException?,
        settings: CameraBindSettings,
        highFrameRate: HighFrameRateSupport?,
        appliedExtension: ExtensionKey?,
        quickVideo: QuickVideoBinding?,
    ): BindOutcome {
        return when {
            failure == null -> onBound(
                settings = settings,
                highFrameRate = highFrameRate,
                appliedExtension = appliedExtension,
            )

            quickVideo != null -> bindWithoutQuickVideo(
                exception = failure,
                quickVideo = quickVideo,
                settings = settings,
            )

            else -> bindFailure(
                exception = failure,
                appliedExtension = appliedExtension,
            )
        }
    }

    private fun onBound(
        settings: CameraBindSettings,
        highFrameRate: HighFrameRateSupport?,
        appliedExtension: ExtensionKey?,
    ): BindOutcome {
        val cameraInfo = requireNotNull(camera) { "A bound session has a camera" }.cameraInfo
        val boundCamera = boundCameraFactory.create(
            cameraInfo = cameraInfo,
            settings = settings,
            lensFacing = lensFacing,
            highFrameRate = highFrameRate,
            appliedExtensionMode = appliedExtension?.extensionMode,
        )
        _boundCamera.value = boundCamera
        cameraAdjustmentRepository.record(
            slot = boundCamera.modeSlot(),
            cameraInfo = cameraInfo,
        )
        val zoomRestoration = when {
            settings.qr != null -> Restoration.DISABLED
            appliedExtension != null -> Restoration.WHEN_ZOOM_LOADS
            else -> Restoration.BEFORE_PREVIEW
        }
        attachControls(zoomRestoration)
        applyFlashMode()

        return BindOutcome.BOUND
    }

    override fun unbind() {
        detachControls()
        qrAutofocusJob?.cancel()
        cameraProvider?.unbindAll()
        _boundCamera.value = null
    }

    override fun capabilities(): CameraCapabilities {
        val cameraInfo = camera?.cameraInfo
        val provider = cameraProvider

        if (cameraInfo == null || provider == null) return CameraCapabilities()

        return CameraCapabilities(
            lensFacing = lensFacing,
            lensFeatures = cameraFeatureSupport.featuresByLens(provider),
            photoMegapixels = photoResolutionSupport.standardMegapixels(cameraInfo),
            photoResolutions = photoResolutionSupport.resolutions(cameraInfo),
            videoBitrates = videoBitrateSupport.bitrates(cameraInfo),
        )
    }

    override fun setPreviewRotation(rotation: DeviceOrientation) {
        previewRotation = cameraXConstantsMapper.map(rotation)
        preview?.targetRotation = displayRotation()
    }

    override fun setCaptureOrientation(orientation: DeviceOrientation) {
        captureRotation = cameraXConstantsMapper.map(orientation)

        applyCaptureRotation()
    }

    override fun setFlashMode(
        flashMode: FlashMode,
        slot: ModeSlot,
    ) {
        requestedFlashMode = flashMode

        if (_boundCamera.value?.modeSlot() == slot) {
            applyFlashMode()
        }
    }

    override fun setBarcodeFormats(barcodeFormats: Set<BarcodeFormat>) {
        qrAnalyzer?.setBarcodeFormats(barcodeFormats)
    }

    // CameraX unbinds every use case of a lifecycle that reaches ON_DESTROY, and this session
    // outlives the screen whose lifecycle that was.
    private fun forgetBoundCamera() {
        detachControls()
        qrAutofocusJob?.cancel()
        camera = null
        preview = null
        imageCapture = null
        videoCapture = null
        iAnalyzer = null
        qrAnalyzer = null
        _boundCamera.value = null
    }

    private fun onCameraProviderReady(
        provider: ProcessCameraProvider,
        forced: Boolean,
        extensionMode: ExtensionMode?,
    ) {
        if (!cameraProbeCache.isProbedThrough(provider)) {
            // A different provider instance means the camera stack was reinitialized:
            // extension verdicts probed through the previous instance (including bind-time
            // blacklists, see bind) describe vendor state that no longer exists.
            cameraExtensions.forgetVerdicts()
            cameraProbeCache.adopt(provider)
            cameraAdjustmentRepository.probe(provider)
        }
        cameraProvider = provider

        lensFacing = lensFacing.supportedOrOpposite {
            isLensFacingSupported(
                lensFacing = it,
                extensionMode = extensionMode,
            )
        }

        cameraProviderSource.acquireExtensionsManager(provider) { manager ->
            cameraExtensions.attach(
                provider = provider,
                manager = manager,
            )

            if (manager == null) {
                _events.tryEmit(CameraSessionEvent.ExtensionsUnavailable)
            }

            _events.tryEmit(CameraSessionEvent.ProviderReady(forced = forced))
        }
    }

    private fun applyExtension(extensionMode: ExtensionMode): ExtensionKey? {
        val selector = cameraExtensions.selector(
            lensFacing = lensFacing,
            extensionMode = extensionMode,
        )

        if (selector == null) {
            Log.e(TAG, "Mode $extensionMode isn't available for this device")
            return null
        }

        cameraSelector = selector

        return ExtensionKey(
            lensFacing = lensFacing,
            extensionMode = extensionMode,
        )
    }

    private fun photoBindRequest(
        settings: CameraBindSettings,
        features: LensFeatures,
        quickVideo: QuickVideoBinding?,
    ): PhotoBindRequest? {
        return settings.photo?.let { photo ->
            PhotoBindRequest(
                settings = photo,
                ultraHdr = photo.usesUltraHdr(features),
                resolution = quickVideo?.photoResolution,
                targetRotation = captureRotation ?: displayRotation(),
            )
        }
    }

    private fun createPlan(
        settings: CameraBindSettings,
        photo: PhotoBindRequest?,
        featureGroup: FeatureGroupRequest,
        quickVideo: QuickVideoBinding?,
    ): CameraSessionPlan {
        return cameraSessionPlanFactory.create(
            CameraBindRequest(
                aspectRatio = settings.aspectRatio,
                previewTargetRotation = displayRotation(),
                photo = photo,
                video = settings.video,
                quickVideo = quickVideo?.settings,
                featureGroup = featureGroup,
                manualCaptureCallback = manualControl.captureCallback
                    .takeIf { settings.mode == CameraMode.MANUAL }
            ),
        )
    }

    // Null when the camera could not be asked whether it takes snapshots while recording.
    private fun useCasesFor(
        settings: CameraBindSettings,
        plan: CameraSessionPlan,
        target: PreviewTarget,
        cameraInfo: CameraInfo?,
        featureGroup: FeatureGroupRequest,
    ): List<UseCase>? {
        val useCases = arrayListOf<UseCase>()
        videoCapture = null
        imageCapture = null

        when (val qr = settings.qr) {
            null -> addCaptureUseCases(plan = plan, useCases = useCases)
            else -> addQrAnalysis(qr = qr, useCases = useCases)
        }
        preview = plan.preview.also {
            useCases.add(it)
            it.surfaceProvider = target.surfaceProvider
        }

        val snapshotsResolved = dropUnsupportedSnapshots(
            cameraInfo = cameraInfo,
            settings = settings,
            featureGroup = featureGroup,
            useCases = useCases,
        )

        return useCases.takeIf { snapshotsResolved }
    }

    private fun addCaptureUseCases(
        plan: CameraSessionPlan,
        useCases: MutableList<UseCase>,
    ) {
        plan.videoCapture?.let {
            videoCapture = it
            useCases.add(it)
        }

        plan.imageCapture?.let {
            imageCapture = it
            useCases.add(it)
        }
    }

    private fun addQrAnalysis(
        qr: QrBindSettings,
        useCases: MutableList<UseCase>,
    ) {
        val analyzer = QrCodeAnalyzer(
            barcodeFormats = qr.barcodeFormats,
            onCodeScanned = { text ->
                _events.tryEmit(CameraSessionEvent.QrCodeScanned(text))
            },
        )
        val analysis = cameraSessionPlanFactory.createQrAnalysis()
        qrAnalyzer = analyzer
        iAnalyzer = analysis
        analysis.setAnalyzer(qrAnalysisExecutor, analyzer)
        cameraSelector = cameraSelectorFor(
            requireNotNull(qr.lensFacing) {
                "QR mode needs a lens facing"
            }
        )

        useCases.add(analysis)
        qrAutofocusJob = scope.launch(mainDispatcher) {
            do {
                delay(QR_AUTOFOCUS_INTERVAL)
            } while (focusOnQrScanAreaIfResumed())
        }
    }

    // False when the camera could not be asked.
    private fun dropUnsupportedSnapshots(
        cameraInfo: CameraInfo?,
        settings: CameraBindSettings,
        featureGroup: FeatureGroupRequest,
        useCases: MutableList<UseCase>,
    ): Boolean {
        val video = settings.video
        val photo = settings.photo
        val snapshotUseCase = imageCapture

        if (video == null || photo == null || snapshotUseCase == null) return true

        val support = snapshotSupportProbe.support(
            cameraInfo = cameraInfo,
            lensFacing = lensFacing,
            video = video,
            photo = photo,
            featureGroup = featureGroup,
            useCases = useCases,
            snapshotUseCase = snapshotUseCase,
        )

        if (support is InVideoSnapshotSupport.Unsupported) {
            Log.i(TAG, "${support.reason}; disabling snapshots while recording")
            useCases.remove(snapshotUseCase)
            imageCapture = null
        }

        return support != null
    }

    // Returns the exception CameraX refused the bind with, or null once the camera is bound.
    @SuppressLint("RestrictedApi")
    private fun bindUseCases(
        provider: ProcessCameraProvider,
        target: PreviewTarget,
        useCases: List<UseCase>,
        plan: CameraSessionPlan,
        featureGroup: FeatureGroupRequest,
    ): RuntimeException? {
        val sessionConfig = SessionConfig(
            useCases = useCases,
            preferredFeatureGroup = plan.preferredFeatures,
        )

        if (plan.preferredFeatures.isNotEmpty()) {
            reportSelectedFeatures(
                sessionConfig = sessionConfig,
                requested = plan.preferredFeatures.toList(),
                featureGroup = featureGroup,
            )
        }

        return try {
            camera = provider.bindToLifecycle(
                target.lifecycleOwner,
                cameraSelector,
                sessionConfig,
            )
            null
        } catch (exception: RuntimeException) {
            exception
        }
    }

    // CameraX does not say which use case it could not fit, so the video bound without being asked
    // for is the first thing left out: the photo was held to a resolution chosen for it, and in an
    // extension mode the failure would otherwise disable the mode itself.
    private fun bindWithoutQuickVideo(
        exception: RuntimeException,
        quickVideo: QuickVideoBinding,
        settings: CameraBindSettings,
    ): BindOutcome {
        when (exception) {
            is IllegalArgumentException, is UnsupportedOperationException -> {
                val message = "The photo failed to bind with a video beside it; binding it alone"
                Log.w(TAG, message, exception)
            }

            else -> throw exception
        }

        quickVideoSupportProbe.reject(quickVideo)

        return bind(settings.copy(quickVideo = null))
    }

    // What was asked for -- including which camera it was asked of -- is captured here
    // rather than read back from a field in the listener: it is called asynchronously,
    // so a field could already describe a later bind by then, and the event would name
    // settings (or dedup against a camera) that this result never involved.
    private fun reportSelectedFeatures(
        sessionConfig: SessionConfig,
        requested: List<GroupableFeature>,
        featureGroup: FeatureGroupRequest,
    ) {
        val boundLensFacing = lensFacing
        val qualityFeature = (featureGroup as? FeatureGroupRequest.Requested)?.videoQualityFeature

        sessionConfig.setFeatureSelectionListener(mainExecutor) { selected ->
            _events.tryEmit(
                CameraSessionEvent.FeaturesSelected(
                    boundLensFacing = boundLensFacing,
                    requested = requested,
                    qualityFeature = qualityFeature,
                    selected = selected,
                ),
            )
        }
    }

    // No extension in play, an IllegalArgumentException is a plain unsupported configuration
    // (reported and swallowed); anything else is a real bug that must stay visible.
    private fun bindFailure(
        exception: RuntimeException,
        appliedExtension: ExtensionKey?,
    ): BindOutcome {
        if (appliedExtension != null) {
            return cameraExtensions.onBindFailure(exception = exception, key = appliedExtension)
        }

        when (exception) {
            is IllegalArgumentException -> Log.e(TAG, "Failed to bind use cases", exception)
            else -> throw exception
        }

        return BindOutcome.FAILED
    }

    private fun currentCameraInfoOrNull(): CameraInfo? {
        return try {
            cameraProvider?.getCameraInfo(cameraSelector)
        } catch (exception: IllegalArgumentException) {
            Log.w(TAG, "Unable to resolve camera info", exception)
            null
        }
    }

    // The screen's own rotation, reported by the viewfinder before the first bind. The default
    // display is not necessarily the one the viewfinder is on.
    private fun displayRotation(): Int {
        return previewRotation ?: Surface.ROTATION_0
    }

    private fun applyCaptureRotation() {
        val rotation = captureRotation ?: return

        imageCapture?.targetRotation = rotation
        videoCapture?.targetRotation = rotation
        iAnalyzer?.targetRotation = rotation
    }

    private fun applyFlashMode() {
        val boundCamera = _boundCamera.value ?: return
        val flash = flashMapper.map(
            camera = boundCamera,
            requestedMode = requestedFlashMode,
            frameRate = videoFrameRate,
        )
        imageCapture?.flashMode = cameraXConstantsMapper.map(flash.selectedMode)
        sceneLightControl.setFlashMode(flash.selectedMode)
    }

    private fun attachControls(zoomRestoration: Restoration) {
        val attachedCamera = camera
        val target = previewTarget
        val boundCamera = _boundCamera.value
        if (attachedCamera == null || target == null || boundCamera == null) return

        focusControl.attach(
            control = attachedCamera.cameraControl,
            meteringPointFactory = target.meteringPointFactory,
        )
        zoomControl.attach(
            camera = attachedCamera,
            lensFacing = lensFacing,
            restoration = zoomRestoration,
        )
        exposureControl.attach(attachedCamera)
        manualControl.attach(
            camera = attachedCamera,
            mode = boundCamera.mode,
            lensFacing = boundCamera.lensFacing,
        )
        sceneLightControl.attach(
            control = attachedCamera.cameraControl,
            boundCamera = boundCamera,
        )
    }

    private fun detachControls() {
        focusControl.detach()
        zoomControl.detach()
        exposureControl.detach()
        manualControl.detach()
        sceneLightControl.detach()
    }

    private fun focusOnQrScanAreaIfResumed(): Boolean {
        val isResumed = previewTarget
            ?.lifecycleOwner
            ?.lifecycle
            ?.currentState
            ?.isAtLeast(Lifecycle.State.RESUMED) == true

        if (isResumed) {
            val point = SurfaceOrientedMeteringPointFactory(1f, 1f)
                .createPoint(0.5f, 0.5f, QR_SCAN_AREA_RATIO)

            camera?.cameraControl?.startFocusAndMetering(
                FocusMeteringAction.Builder(point).disableAutoCancel().build()
            )
        }

        return isResumed
    }

    companion object {
        private const val TAG = "CameraSession"

        private val QR_AUTOFOCUS_INTERVAL = 2.seconds
        private val DEFAULT_LENS_FACING = LensFacing.BACK
    }
}
