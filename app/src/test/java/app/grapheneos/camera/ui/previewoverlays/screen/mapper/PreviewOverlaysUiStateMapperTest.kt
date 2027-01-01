package app.grapheneos.camera.ui.previewoverlays.screen.mapper

import app.grapheneos.camera.data.camera.model.CameraAdjustments
import app.grapheneos.camera.data.camera.model.CameraExposure
import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.camera.model.LensAdjustments
import app.grapheneos.camera.data.camera.model.ManualCamera
import app.grapheneos.camera.data.camera.model.ManualCapabilities
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.DeviceOrientation
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.settings.model.CameraSettings
import app.grapheneos.camera.data.settings.model.GridType
import app.grapheneos.camera.domain.camera.mapper.ManualStopsMapperImpl
import app.grapheneos.camera.domain.camera.mapper.ZoomPresetsMapperImpl
import app.grapheneos.camera.ui.components.compositiongrid.model.CompositionGridPattern
import app.grapheneos.camera.ui.components.focusindicator.model.FocusIndicatorAppearance
import app.grapheneos.camera.ui.components.levelindicator.model.LevelIndicatorMode
import app.grapheneos.camera.ui.previewoverlays.screen.mapper.ManualUiStateMapperImpl
import app.grapheneos.camera.ui.previewoverlays.screen.model.input.ZoomKey
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ExposureState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.FocusPhase
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.FocusPress
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.FocusSelection
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.FocusState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.LevelPose
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.LevelState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ManualState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewContentState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewControl
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.PreviewOverlaysState
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ZoomKeyPress
import app.grapheneos.camera.ui.previewoverlays.screen.model.state.ZoomState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.FocusUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.LevelUiState
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.PreviewControlUiModel
import app.grapheneos.camera.ui.previewoverlays.screen.model.ui.PreviewOverlaysUiState
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreviewOverlaysUiStateMapperTest {

    private val mapper: PreviewOverlaysUiStateMapper = PreviewOverlaysUiStateMapperImpl(
        zoomPresetsMapper = ZoomPresetsMapperImpl(),
        manualUiStateMapper = ManualUiStateMapperImpl(ManualStopsMapperImpl()),
    )

    @Test
    fun exposure_mapsCameraIndicesToEvAndTakesTheZoomSlot() {
        val state = zoomState().copy(
            requestedControl = PreviewControl.Exposure,
            exposure = ExposureState(
                value = CameraExposure(
                    compensationIndex = 3,
                    compensationRange = -12..12,
                    compensationStep = 1f / 6f,
                    isCompensationSupported = true,
                ),
            ),
        )

        val mapped = mapper.map(state)
        val exposure = requireNotNull(mapped.exposure)

        assertEquals(0.5f, exposure.value)
        assertEquals(-2f..2f, exposure.range)
        assertEquals(23, exposure.steps)
        assertEquals(6, exposure.majorTickInterval)
        assertTrue(exposure.isResetVisible)
        assertNull(mapped.zoom)
        val zoomSelected = mapper.map(state.copy(requestedControl = PreviewControl.Zoom))
        assertNotNull(zoomSelected.zoom)
        assertNull(zoomSelected.exposure)
    }

    @Test
    fun exposure_isAvailableWhereTheCameraShownOffersIt() {
        val adjustments = CameraAdjustments(
            byLens = mapOf(LensFacing.BACK to LensAdjustments(isExposureAdjustable = true)),
            byExtensionMode = mapOf(
                ModeSlot(
                    mode = CameraMode.NIGHT,
                    lensFacing = LensFacing.BACK,
                ) to LensAdjustments(),
            ),
        )
        val state = zoomState().copy(cameraAdjustments = adjustments)
        val night = state.copy(
            previewContent = state.previewContent?.copy(mode = CameraMode.NIGHT),
        )

        assertTrue(mapper.map(state).isExposureAvailable)
        assertFalse(mapper.map(night).isExposureAvailable)
    }

    @Test
    fun unavailableExposure_fallsBackToZoom() {
        val value = CameraExposure(
            compensationIndex = 0,
            compensationRange = 0..0,
            compensationStep = 0f,
            isCompensationSupported = false,
        )
        val state = zoomState().copy(
            requestedControl = PreviewControl.Exposure,
            exposure = ExposureState(value = value),
        )

        val mapped = mapper.map(state)

        assertNull(mapped.exposure)
        assertNotNull(mapped.zoom)
    }

    @Test
    fun exposure_twoSupportedIndices_haveNoIntermediateSteps() {
        val state = zoomState().copy(
            requestedControl = PreviewControl.Exposure,
            exposure = ExposureState(
                value = CameraExposure(
                    compensationIndex = 0,
                    compensationRange = 0..1,
                    compensationStep = 0.5f,
                    isCompensationSupported = true,
                ),
            ),
        )

        val exposure = requireNotNull(mapper.map(state).exposure)

        assertEquals(0f..0.5f, exposure.range)
        assertEquals(0, exposure.steps)
    }

    @Test
    fun zoomRatio_isThePresetDuringAPresetTransition() {
        val state = zoomState()
        val selecting = state.copy(
            zoom = state.zoom.copy(
                pendingPreset = ZoomState.Preset(
                    ratio = 2f,
                    requestId = 1,
                ),
            ),
        )

        assertEquals(1f, mapper.mapZoomRatio(state))
        assertEquals(2f, mapper.mapZoomRatio(selecting))
    }

    @Test
    fun zoom_continuousInputIsShownWithoutAnimation() {
        val state = zoomState()
        val pinching = state.copy(zoom = state.zoom.copy(isPreviewPinching = true))
        val pressingKey = state.copy(
            zoom = state.zoom.copy(keyPress = ZoomKeyPress(key = ZoomKey.VOLUME_UP)),
        )
        val holdingKey = state.copy(
            zoom = state.zoom.copy(
                keyPress = ZoomKeyPress(
                    key = ZoomKey.VOLUME_UP,
                    isHeld = true,
                ),
            ),
        )

        assertTrue(requireNotNull(mapper.map(state).zoom).animatesValueChanges)
        assertTrue(requireNotNull(mapper.map(pressingKey).zoom).animatesValueChanges)
        assertFalse(requireNotNull(mapper.map(pinching).zoom).animatesValueChanges)
        assertFalse(requireNotNull(mapper.map(holdingKey).zoom).animatesValueChanges)
    }

    @Test
    fun zoom_mapsTheRatioRangeAndPresets() {
        val state = zoomState()
        val zoom = requireNotNull(mapper.map(state).zoom)

        assertEquals(1f, mapper.mapZoomRatio(state))
        assertEquals(0.5f..8f, zoom.range)
        assertEquals(listOf(0.5f, 1f, 2f), zoom.presets)
        assertFalse(zoom.isExpanded)
        val expanded = state.copy(zoom = state.zoom.copy(isExpanded = true))
        assertTrue(requireNotNull(mapper.map(expanded).zoom).isExpanded)
    }

    @Test
    fun switchingLenses_keepsThePreviousStopsUntilTheNewCameraReportsItsZoom() {
        val back = zoomState()
        val frontContent = requireNotNull(back.previewContent).copy(lensFacing = LensFacing.FRONT)
        val switching = back.copy(
            previewContent = frontContent,
            zoom = back.zoom.copy(value = requireNotNull(back.zoom.value).copy(zoomRatio = 0.5f)),
        )

        val zoom = requireNotNull(mapper.map(switching).zoom)

        assertEquals(listOf(0.5f, 1f, 2f), zoom.presets)
    }

    @Test
    fun zoom_isHiddenUntilAnAdjustableRangeIsKnown() {
        val state = zoomState()
        val value = requireNotNull(state.zoom.value)
        val unavailable = listOf(
            null,
            value.copy(
                minZoomRatio = 1f,
                maxZoomRatio = 1f,
            ),
            value.copy(
                minZoomRatio = 2f,
                maxZoomRatio = 1f,
            ),
            value.copy(minZoomRatio = 0f),
            value.copy(maxZoomRatio = Float.POSITIVE_INFINITY),
        )
        unavailable.forEach { cameraZoom ->
            assertNull(mapper.map(state.copy(zoom = ZoomState(value = cameraZoom))).zoom)
        }
    }

    @Test
    fun zoom_isHiddenWithoutContentAndBehindCaptureResults() {
        val state = zoomState()
        val content = requireNotNull(state.previewContent)
        val unavailable = listOf(
            state.copy(previewContent = null),
            state.copy(previewContent = content.copy(mode = CameraMode.QR_SCAN)),
            state.copy(previewContent = content.copy(isCaptureResultVisible = true)),
        )

        unavailable.forEach { hidden -> assertNull(mapper.map(hidden).zoom) }
    }

    @Test
    fun zoom_staysThroughThePreviewFlashOfAPicture() {
        val flashing = zoomState().copy(isPreviewFlashVisible = true)

        assertNotNull(mapper.map(flashing).zoom)
    }

    @Test
    fun controlsHiddenByTheViewfinder_showNoControl() {
        val state = zoomState()
        val content = requireNotNull(state.previewContent)
        val hidden = state.copy(previewContent = content.copy(controlsHidden = true))

        assertNull(mapper.map(hidden).control)
    }

    @Test
    fun zoom_staysVisibleWhileTheCameraIsSwitching() {
        val state = zoomState()
        val content = requireNotNull(state.previewContent)
        val switching = listOf(
            content.copy(isPreviewStreaming = false),
            content.copy(isTransitionFrameVisible = true),
            content.copy(
                isPreviewStreaming = false,
                isTransitionFrameVisible = true,
                lensFacing = LensFacing.FRONT,
            ),
        )

        switching.forEach { preview ->
            val zoom = requireNotNull(mapper.map(state.copy(previewContent = preview)).zoom)

            assertEquals(0.5f..8f, zoom.range)
        }
    }

    @Test
    fun focus_showsTheSelectionAtItsCoordinates() {
        val state = focusState(selection = FocusSelection(requestId = 3, x = 10f, y = 20f))

        assertEquals(
            FocusUiModel(requestId = 3, x = 10f, y = 20f, visible = true),
            mapper.map(state).focus,
        )
    }

    @Test
    fun focus_appearanceFollowsThePhase() {
        val appearances = mapOf(
            FocusPhase.Focusing to FocusIndicatorAppearance.Focusing,
            FocusPhase.Focused to FocusIndicatorAppearance.Focused,
            FocusPhase.Locked to FocusIndicatorAppearance.Locked,
        )

        appearances.forEach { (phase, appearance) ->
            val selection = FocusSelection(requestId = 1, x = 10f, y = 20f, phase = phase)
            val focus = mapper.map(focusState(selection = selection)).focus

            assertEquals(appearance, focus?.appearance)
        }
    }

    @Test
    fun hiddenSelectionOrCaptureFlash_hidesTheRing() {
        val selection = FocusSelection(requestId = 1, x = 10f, y = 20f)
        val hiddenStates = listOf(
            focusState(selection = selection.copy(visible = false)),
            focusState(selection = selection).copy(isPreviewFlashVisible = true),
        )

        hiddenStates.forEach { state ->
            assertFalse(requireNotNull(mapper.map(state).focus).visible)
        }
    }

    @Test
    fun pressOnANewPoint_waitsForTheTapBeforeShowingAFocusRing() {
        val press = FocusPress.NewPoint(requestId = 2, x = 30f, y = 40f)
        val selection = FocusSelection(requestId = 1, x = 10f, y = 20f)

        assertNull(mapper.map(focusState(selection = null, press = press)).focus)
        assertEquals(
            mapper.map(focusState(selection = selection)).focus,
            mapper.map(focusState(selection = selection, press = press)).focus,
        )
    }

    @Test
    fun pressOnTheRing_keepsShowingTheSelection() {
        val state = focusState(
            selection = FocusSelection(requestId = 1, x = 10f, y = 20f),
            press = FocusPress.OnRing(x = 12f, y = 21f),
        )

        assertEquals(1L, mapper.map(state).focus?.requestId)
    }

    @Test
    fun beforePreviewContentArrives_showsNothing() {
        val settings = CameraSettings(gridType = GridType.THREE_BY_THREE)
        val state = mapper.map(PreviewOverlaysState(settings = settings))

        assertEquals(PreviewOverlaysUiState(), state)
    }

    @Test
    fun gridNone_showsNoGrid() {
        val state = mapper.map(
            PreviewOverlaysState(previewContent = PreviewContentState()),
        )

        assertNull(state.gridPattern)
    }

    @Test
    fun photoAndVideoModes_useEachEnabledGridPattern() {
        val patterns = mapOf(
            GridType.THREE_BY_THREE to CompositionGridPattern.Thirds,
            GridType.FOUR_BY_FOUR to CompositionGridPattern.Quarters,
            GridType.GOLDEN_RATIO to CompositionGridPattern.GoldenRatio,
        )

        val modes = listOf(
            CameraMode.PHOTO,
            CameraMode.VIDEO,
            CameraMode.AUTO,
            CameraMode.FACE_RETOUCH,
            CameraMode.PORTRAIT,
            CameraMode.NIGHT,
            CameraMode.HDR,
        )

        modes.forEach { mode ->
            patterns.forEach { (gridType, pattern) ->
                val state = mapper.map(
                    PreviewOverlaysState(
                        settings = CameraSettings(gridType = gridType),
                        previewContent = PreviewContentState(mode = mode),
                    ),
                )

                assertEquals(pattern, state.gridPattern)
            }
        }
    }

    @Test
    fun qrTransitionAndCaptureResult_eachHideEveryGrid() {
        val previewStates = listOf(
            PreviewContentState(mode = CameraMode.QR_SCAN),
            PreviewContentState(isTransitionFrameVisible = true),
            PreviewContentState(isCaptureResultVisible = true),
        )

        previewStates.forEach { content ->
            GridType.entries.forEach { gridType ->
                val state = mapper.map(
                    PreviewOverlaysState(
                        settings = CameraSettings(gridType = gridType),
                        previewContent = content,
                    ),
                )

                assertNull(state.gridPattern)
            }
        }
    }

    @Test
    fun previewFlash_hidesTheGridUntilItEnds() {
        val state = PreviewOverlaysState(
            settings = CameraSettings(gridType = GridType.GOLDEN_RATIO),
            previewContent = PreviewContentState(),
            isPreviewFlashVisible = true,
        )

        assertNull(mapper.map(state).gridPattern)
        assertEquals(
            CompositionGridPattern.GoldenRatio,
            mapper.map(state.copy(isPreviewFlashVisible = false)).gridPattern,
        )
    }

    @Test
    fun selfTimer_preservesTheRemainingDuration() {
        val remaining = 1500.milliseconds
        val state = mapper.map(
            PreviewOverlaysState(
                previewContent = PreviewContentState(selfTimerRemaining = remaining),
            ),
        )

        assertTrue(remaining == state.selfTimerRemaining)
    }

    @Test
    fun selfTimer_isHiddenBehindOtherPreviewContent() {
        val content = PreviewContentState(selfTimerRemaining = 3.seconds)
        val states = listOf(
            PreviewOverlaysState(previewContent = content.copy(mode = CameraMode.QR_SCAN)),
            PreviewOverlaysState(
                previewContent = content.copy(isTransitionFrameVisible = true),
            ),
            PreviewOverlaysState(
                previewContent = content.copy(isCaptureResultVisible = true),
            ),
            PreviewOverlaysState(
                previewContent = content,
                isPreviewFlashVisible = true,
            ),
        )

        states.forEach { state ->
            assertNull(mapper.map(state).selfTimerRemaining)
        }
    }

    @Test
    fun selfTimer_isRemovedWhenTheRemainingTimeIsCleared() {
        val content = PreviewContentState(selfTimerRemaining = 3.seconds)
        val state = PreviewOverlaysState(previewContent = content)

        assertTrue(3.seconds == mapper.map(state).selfTimerRemaining)
        assertNull(
            mapper.map(
                state.copy(previewContent = content.copy(selfTimerRemaining = null)),
            ).selfTimerRemaining,
        )
    }

    @Test
    fun level_mapsTheSensorAxesToRollAndPitch() {
        val state = PreviewOverlaysState(
            settings = CameraSettings(gyroscopeSuggestions = true),
            previewContent = PreviewContentState(isPreviewStreaming = true),
            level = LevelState(
                visible = true,
                pose = LevelPose.Horizon,
                tiltDegrees = -3f,
                horizonDegrees = 12f,
            ),
        )

        assertEquals(
            LevelUiState(
                visible = true,
                rollDegrees = -3f,
                pitchDegrees = -12f,
            ),
            mapper.mapLevel(state),
        )
    }

    @Test
    fun level_modeFollowsTheClassifiedPoseInsteadOfReclassifyingTheAngles() {
        val modes = mapOf(
            LevelPose.Horizon to LevelIndicatorMode.Horizon,
            LevelPose.FacingUp to LevelIndicatorMode.Crosshairs,
            LevelPose.FacingDown to LevelIndicatorMode.Crosshairs,
        )
        modes.forEach { (pose, mode) ->
            val state = PreviewOverlaysState(
                level = LevelState(pose = pose, tiltDegrees = 35f, horizonDegrees = 70f),
            )

            assertEquals(mode, mapper.mapLevel(state).mode)
        }
    }

    @Test
    fun level_turnsAgainstEveryDeviceOrientation() {
        val rotations = mapOf(
            DeviceOrientation.DEGREES_0 to 0f,
            DeviceOrientation.DEGREES_90 to 270f,
            DeviceOrientation.DEGREES_180 to 180f,
            DeviceOrientation.DEGREES_270 to 90f,
        )

        rotations.forEach { (orientation, rotation) ->
            val state = PreviewOverlaysState(
                level = LevelState(pose = LevelPose.Horizon, orientation = orientation),
            )

            assertEquals(rotation, mapper.mapLevel(state).rotationDegrees)
        }
    }

    @Test
    fun level_rotationIsRelativeToTheDisplay() {
        val state = PreviewOverlaysState(
            level = LevelState(
                pose = LevelPose.Horizon,
                orientation = DeviceOrientation.DEGREES_90,
            ),
            displayRotation = DeviceOrientation.DEGREES_270,
        )

        assertEquals(180f, mapper.mapLevel(state).rotationDegrees)
    }

    @Test
    fun level_withoutDeviceOrientation_staysUpright() {
        val state = PreviewOverlaysState(
            level = LevelState(pose = LevelPose.Horizon),
            displayRotation = DeviceOrientation.DEGREES_270,
        )

        assertEquals(LevelUiState(), mapper.mapLevel(state))
    }

    @Test
    fun level_zeroHorizonMapsToTheDefaultPitchFromEitherSide() {
        listOf(0f, -0f).forEach { horizon ->
            val state = PreviewOverlaysState(
                level = LevelState(pose = LevelPose.Horizon, horizonDegrees = horizon),
            )

            assertEquals(LevelUiState(), mapper.mapLevel(state))
        }
    }

    @Test
    fun level_isHiddenOutsidePhotoModeAndBehindOtherPreviewContent() {
        val content = PreviewContentState(isPreviewStreaming = true)
        val shown = PreviewOverlaysState(
            settings = CameraSettings(gyroscopeSuggestions = true),
            previewContent = content,
            level = LevelState(visible = true, pose = LevelPose.Horizon),
        )
        val hiddenStates = listOf(
            shown.copy(level = shown.level.copy(pose = null)),
            shown.copy(settings = CameraSettings(gyroscopeSuggestions = false)),
            shown.copy(previewContent = null),
            shown.copy(previewContent = content.copy(mode = CameraMode.VIDEO)),
            shown.copy(previewContent = content.copy(mode = CameraMode.QR_SCAN)),
            shown.copy(previewContent = content.copy(lensFacing = LensFacing.FRONT)),
            shown.copy(previewContent = content.copy(isTransitionFrameVisible = true)),
            shown.copy(previewContent = content.copy(isCaptureResultVisible = true)),
            shown.copy(previewContent = content.copy(isPreviewStreaming = false)),
            shown.copy(previewContent = content.copy(selfTimerRemaining = 3.seconds)),
        )

        assertTrue(mapper.mapLevel(shown).visible)
        assertTrue(mapper.mapLevel(shown.copy(isPreviewFlashVisible = true)).visible)
        hiddenStates.forEach { state -> assertFalse(mapper.mapLevel(state).visible) }
    }

    @Test
    fun manualMode_replacesTheBrightnessButtonWithTheManualOne() {
        val adjustable = CameraAdjustments(
            byLens = mapOf(LensFacing.BACK to LensAdjustments(isExposureAdjustable = true)),
        )

        val mapped = mapper.map(manualState().copy(cameraAdjustments = adjustable))

        assertTrue(mapped.isManualAvailable)
        assertTrue(mapped.isManualExpanded)
        assertFalse(mapped.isExposureAvailable)
    }

    @Test
    fun manualButton_staysWhileTheManualCameraIsBeingBound() {
        val mapped = mapper.map(manualState().copy(manual = ManualState()))

        assertTrue(mapped.isManualAvailable)
        assertNull(mapped.manual)
    }

    @Test
    fun outsideManualMode_thereIsNoManualButton() {
        assertFalse(mapper.map(zoomState()).isManualAvailable)
    }

    @Test
    fun collapsedOrHiddenControls_keepTheManualPanelForItsExitAnimation() {
        val shown = manualState()
        val content = requireNotNull(shown.previewContent)
        val notExpanded = listOf(
            shown.copy(manual = shown.manual.copy(isCollapsed = true)),
            shown.copy(previewContent = content.copy(controlsHidden = true)),
        )

        notExpanded.forEach { state ->
            val mapped = mapper.map(state)

            assertFalse(mapped.isManualExpanded)
            assertNotNull(mapped.manual)
        }
    }

    @Test
    fun coveredPreview_keepsTheManualPanelSoItCanFade() {
        assertNotNull(mapper.map(manualState().copy(isPreviewCovered = true)).manual)
    }

    @Test
    fun captureFlashAndRebind_keepTheManualControlsInPlace() {
        val shown = manualState()
        val content = requireNotNull(shown.previewContent)
        val momentary = listOf(
            shown.copy(isPreviewFlashVisible = true),
            shown.copy(previewContent = content.copy(isPreviewStreaming = false)),
            shown.copy(previewContent = content.copy(isTransitionFrameVisible = true)),
        )

        momentary.forEach { state -> assertNotNull(mapper.map(state).manual) }
    }

    @Test
    fun manualMode_leavesNoExposureSliderBehindFromPhoto() {
        val state = zoomState().copy(
            previewContent = requireNotNull(manualState().previewContent),
            requestedControl = PreviewControl.Exposure,
            exposure = ExposureState(
                value = CameraExposure(
                    compensationIndex = 0,
                    compensationRange = -6..6,
                    compensationStep = 0.5f,
                    isCompensationSupported = true,
                ),
            ),
        )

        val mapped = mapper.map(state)

        assertNull(mapped.exposure)
        assertNotNull(mapped.zoom)
    }

    private fun manualState(): PreviewOverlaysState {
        return PreviewOverlaysState(
            previewContent = PreviewContentState(
                mode = CameraMode.MANUAL,
                isPreviewStreaming = true,
            ),
            manual = ManualState(
                camera = ManualCamera(ManualCapabilities(minimumFocusDistance = 10f)),
            ),
        )
    }

    private fun focusState(
        selection: FocusSelection?,
        press: FocusPress? = null,
    ): PreviewOverlaysState {
        return PreviewOverlaysState(
            previewContent = PreviewContentState(isPreviewStreaming = true),
            focus = FocusState(selection = selection, press = press),
        )
    }
    private fun zoomState(): PreviewOverlaysState {
        return PreviewOverlaysState(
            previewContent = PreviewContentState(isPreviewStreaming = true),
            zoom = ZoomState(
                value = CameraZoom(
                    zoomRatio = 1f,
                    linearZoom = 0f,
                    minZoomRatio = 0.5f,
                    maxZoomRatio = 8f,
                ),
            ),
        )
    }

    private val PreviewOverlaysUiState.zoom: PreviewControlUiModel.Zoom?
        get() {
            return control as? PreviewControlUiModel.Zoom
        }

    private val PreviewOverlaysUiState.exposure: PreviewControlUiModel.Exposure?
        get() {
            return control as? PreviewControlUiModel.Exposure
        }
}
