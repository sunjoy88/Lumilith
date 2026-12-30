package com.lumilith.camera.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lumilith.camera.CameraToolFeature
import com.lumilith.camera.MainViewModel
import com.lumilith.camera.RecordingTimerFormatter
import com.lumilith.camera.diagnostics.IssueKind
import com.lumilith.engine.ExposureCompensationMapper
import com.lumilith.domain.AfPointStatus
import com.lumilith.domain.AspectGuide
import com.lumilith.domain.CaptureMode
import com.lumilith.domain.CaptureSettings
import com.lumilith.domain.ColorPipelineMode
import com.lumilith.domain.EffectCustomization
import com.lumilith.domain.EnginePhase
import com.lumilith.domain.FlashMode
import com.lumilith.domain.FocusPointState
import com.lumilith.domain.GalleryItem
import com.lumilith.domain.GrainLevel
import com.lumilith.domain.HalationLevel
import com.lumilith.domain.NoiseReductionLevel
import com.lumilith.camera.DoubleExposureBlend
import com.lumilith.domain.OutputMode
import com.lumilith.domain.SensorInfo
import com.lumilith.domain.SequenceTransport
import com.lumilith.domain.StillCaptureFormat
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class ActiveSheet {
    NONE,
    FILM_SHELF,
    GALLERY,
    STUDIO_SETTINGS,
}

private enum class ActiveTopStrip {
    NONE,
    ASPECT,
    FLASH,
    WB,
    GRAIN,
    HALATION,
    NR,
}

private val WB_KELVIN_PRESETS: List<Pair<String, Float>> = listOf(
    "AUTO" to 0f,
    "3200K" to -2.7f,
    "4300K" to -1.4f,
    "5500K" to 0f,
    "6500K" to 1.2f,
    "7500K" to 2.35f,
)

private val TOP_STRIP_ASPECTS = listOf(
    AspectGuide.FULL,
    AspectGuide.RATIO_4_3,
    AspectGuide.RATIO_1_1,
    AspectGuide.RATIO_16_9,
)

private val MANUAL_ISO_QUICK_STOPS = listOf(100, 200, 400, 800, 1600, 3200)

@Composable
fun CameraScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val engineState by viewModel.engine.state.collectAsState()
    val sensors by viewModel.engine.sensors.collectAsState()
    val settings by viewModel.engine.settings.collectAsState()
    val audioLevels by viewModel.engine.audioLevels.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val recordingStartedAtMs by viewModel.recordingStartedAtMs.collectAsState()
    val scopeConfig by viewModel.scopeConfig.collectAsState()
    val waveform by viewModel.waveform.collectAsState()
    val galleryItems by viewModel.galleryItems.collectAsState()
    val sequenceTransport by viewModel.sequenceTransport.collectAsState()
    val isCapturingPhoto by viewModel.isCapturingPhoto.collectAsState()
    val lastPhotoFlashMs by viewModel.lastPhotoFlashMs.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val zoomTopology by viewModel.zoomTopology.collectAsState()
    val uiZoomRatio by viewModel.uiZoomRatio.collectAsState()
    val equivFocalMm by viewModel.displayEquivFocalMm.collectAsState()
    val focusState by viewModel.focusState.collectAsState()
    val deviceOrientationDeg by viewModel.deviceOrientationDeg.collectAsState()
    val liveExposure by viewModel.liveExposure.collectAsState()
    val feedbackDraft by viewModel.feedbackDraft.collectAsState()
    val pendingCrash by viewModel.pendingCrash.collectAsState()
    val rebrandNoticeSeen by viewModel.rebrandNoticeSeen.collectAsState()
    val doubleExposure by viewModel.doubleExposure.collectAsState()
    val activeCameraFeature by viewModel.activeCameraFeature.collectAsState()
    val selfTimerDurationS by viewModel.selfTimerDurationS.collectAsState()
    val selfTimerCountdownS by viewModel.selfTimerCountdownS.collectAsState()
    val coachMarksCompleted by viewModel.coachMarksCompleted.collectAsState()
    val dollyConfig by viewModel.dollyConfig.collectAsState()
    val dollyRunning by viewModel.dollyRunning.collectAsState()
    val dollyAfPromptVisible by viewModel.dollyAfPromptVisible.collectAsState()
    val dollyGuideVisible by viewModel.dollyGuideVisible.collectAsState()
    val doubleExposureGuideVisible by viewModel.doubleExposureGuideVisible.collectAsState()

    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var dollySheetOpen by remember { mutableStateOf(false) }
    var activeTopStrip by remember { mutableStateOf(ActiveTopStrip.NONE) }
    var featureMenuOpen by remember { mutableStateOf(false) }
    var activeProDial by remember { mutableStateOf(ProDialTarget.NONE) }
    var effectCustomizerOpen by remember { mutableStateOf(false) }
    var liveElapsedTickMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var zoomExpanded by remember { mutableStateOf(false) }
    var zoomDragging by remember { mutableStateOf(false) }
    val coachTargetBounds = remember { mutableStateMapOf<CoachMarkTarget, Rect>() }

    val activeStock = remember(settings.filmStockKey) {
        viewModel.currentFilmStock() ?: viewModel.filmStocks.firstOrNull()
    }
    val activeStockIsEffect = settings.colorPipelineMode == ColorPipelineMode.FILM_STOCK &&
        activeStock?.group.equals("EFFECTS", ignoreCase = true)
    val lastFilmName = remember(settings.lastFilmStockKey) {
        viewModel.filmStocks.firstOrNull { it.key == settings.lastFilmStockKey }?.name
    }
    val lastEffectName = remember(settings.lastEffectKey) {
        viewModel.filmStocks.firstOrNull { it.key == settings.lastEffectKey }?.name
    }

    val activeSensor = remember(sensors, settings.sensorId) {
        sensors.firstOrNull { it.id == settings.sensorId } ?: sensors.firstOrNull()
    }
    val isFrontFacing = activeSensor?.facing.equals("FRONT", ignoreCase = true)
    val canSwitchCamera = remember(sensors) {
        val publicSensors = sensors.filter { !it.hidden }.ifEmpty { sensors }
        publicSensors.any { it.facing.equals("BACK", ignoreCase = true) } &&
            publicSensors.any { it.facing.equals("FRONT", ignoreCase = true) }
    }
    val recentDevelopedItems = remember(galleryItems) {
        galleryItems.take(3)
    }
    val stackedThumbs by produceState<List<Bitmap?>>(
        initialValue = emptyList(),
        recentDevelopedItems.map { "${it.id}:${it.uri}:${it.filePath}" },
    ) {
        value = if (recentDevelopedItems.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                recentDevelopedItems.map { loadThumbBitmap(context, it, 160) }
            }
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (true) {
                liveElapsedTickMs = SystemClock.elapsedRealtime()
                delay(250L)
            }
        }
    }

    LaunchedEffect(settings.proModeEnabled) {
        if (!settings.proModeEnabled) {
            activeProDial = ProDialTarget.NONE
        }
    }

    var prevActiveStockIsEffect by remember { mutableStateOf(activeStockIsEffect) }
    LaunchedEffect(activeStockIsEffect) {
        if (prevActiveStockIsEffect && !activeStockIsEffect) {
            effectCustomizerOpen = false
        }
        if (activeStockIsEffect) {
            featureMenuOpen = false
        }
        prevActiveStockIsEffect = activeStockIsEffect
    }

    LaunchedEffect(zoomExpanded, zoomDragging, uiZoomRatio) {
        if (zoomExpanded && !zoomDragging) {
            delay(1600L)
            zoomExpanded = false
        }
    }

    LaunchedEffect(uiMessage) {
        if (uiMessage != null) {
            delay(3200L)
            viewModel.uiMessage.value = null
        }
    }

    // 120ms Mirror-Slap Blackout on still capture
    var mirrorSlapActive by remember { mutableStateOf(false) }
    LaunchedEffect(lastPhotoFlashMs) {
        if (lastPhotoFlashMs > 0L) {
            mirrorSlapActive = true
            delay(120L)
            mirrorSlapActive = false
        }
    }

    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val displayRotDeg = when (view.display?.rotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }
    LaunchedEffect(displayRotDeg, configuration.orientation) {
        viewModel.setDisplayRotationDegrees(displayRotDeg)
    }

    BackHandler(
        enabled = feedbackDraft != null ||
            selfTimerCountdownS > 0 ||
            dollyGuideVisible ||
            doubleExposureGuideVisible ||
            dollyAfPromptVisible ||
            dollySheetOpen ||
            featureMenuOpen ||
            effectCustomizerOpen ||
            activeProDial != ProDialTarget.NONE ||
            activeSheet != ActiveSheet.NONE ||
            activeTopStrip != ActiveTopStrip.NONE ||
            zoomExpanded,
    ) {
        when {
            feedbackDraft != null -> viewModel.dismissFeedbackSheet()
            selfTimerCountdownS > 0 -> viewModel.cancelSelfTimer()
            dollyGuideVisible -> viewModel.dismissDollyGuide()
            doubleExposureGuideVisible -> viewModel.dismissDoubleExposureGuide()
            dollyAfPromptVisible -> viewModel.dismissDollyAfPrompt()
            dollySheetOpen -> dollySheetOpen = false
            featureMenuOpen -> featureMenuOpen = false
            effectCustomizerOpen -> effectCustomizerOpen = false
            activeProDial != ProDialTarget.NONE -> activeProDial = ProDialTarget.NONE
            activeSheet != ActiveSheet.NONE -> activeSheet = ActiveSheet.NONE
            activeTopStrip != ActiveTopStrip.NONE -> activeTopStrip = ActiveTopStrip.NONE
            zoomExpanded -> zoomExpanded = false
        }
    }

    val selectCaptureMode: (CaptureMode) -> Unit = { mode ->
        zoomExpanded = false
        activeTopStrip = ActiveTopStrip.NONE
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        viewModel.updateSettings { it.copy(captureMode = mode) }
    }
    val toggleProMode: () -> Unit = {
        zoomExpanded = false
        activeTopStrip = ActiveTopStrip.NONE
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        viewModel.toggleProMode()
    }
    val fixedApertureNotice: () -> Unit = {
        viewModel.uiMessage.value = "Fixed rear lens — using simulated shallow-DOF aperture (f/1.4–f/16)"
    }
    val toggleTopStrip: (ActiveTopStrip) -> Unit = { strip ->
        zoomExpanded = false
        activeSheet = ActiveSheet.NONE
        dollySheetOpen = false
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        activeTopStrip = if (activeTopStrip == strip) ActiveTopStrip.NONE else strip
    }
    val toggleStudioSettings: () -> Unit = {
        activeTopStrip = ActiveTopStrip.NONE
        zoomExpanded = false
        dollySheetOpen = false
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        activeSheet = if (activeSheet == ActiveSheet.STUDIO_SETTINGS) ActiveSheet.NONE else ActiveSheet.STUDIO_SETTINGS
    }
    val openDollyMovesSettings: () -> Unit = {
        activeTopStrip = ActiveTopStrip.NONE
        zoomExpanded = false
        activeSheet = ActiveSheet.NONE
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        dollySheetOpen = true
    }
    val openFilmShelf: () -> Unit = {
        activeTopStrip = ActiveTopStrip.NONE
        zoomExpanded = false
        dollySheetOpen = false
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        activeSheet = ActiveSheet.FILM_SHELF
    }
    val toggleEffectCustomizer: () -> Unit = {
        if (activeStockIsEffect) {
            activeTopStrip = ActiveTopStrip.NONE
            zoomExpanded = false
            dollySheetOpen = false
            featureMenuOpen = false
            activeProDial = ProDialTarget.NONE
            effectCustomizerOpen = !effectCustomizerOpen
        }
    }
    val quickSelectFilmOrFx: (Boolean) -> Unit = { toEffect ->
        activeTopStrip = ActiveTopStrip.NONE
        zoomExpanded = false
        dollySheetOpen = false
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        if (toEffect) {
            if (activeStockIsEffect) {
                effectCustomizerOpen = !effectCustomizerOpen
            } else {
                effectCustomizerOpen = true
                viewModel.quickToggleFilmEffect(toEffect = true)
            }
        } else {
            effectCustomizerOpen = false
            if (activeStockIsEffect || settings.colorPipelineMode != ColorPipelineMode.FILM_STOCK) {
                viewModel.quickToggleFilmEffect(toEffect = false)
            }
        }
    }
    val handleShutterOrRecord: () -> Unit = {
        activeTopStrip = ActiveTopStrip.NONE
        zoomExpanded = false
        featureMenuOpen = false
        activeProDial = ProDialTarget.NONE
        effectCustomizerOpen = false
        if (settings.captureMode == CaptureMode.VIDEO) {
            viewModel.toggleRecording()
        } else {
            viewModel.triggerPhotoShutterWithTimer()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(K1000Obsidian),
    ) {
        val isLandscape = maxWidth > maxHeight
        val isCine = settings.captureMode == CaptureMode.VIDEO
        val previewOpen = activeSheet != ActiveSheet.GALLERY
        val recordingElapsedText = remember(liveElapsedTickMs, isRecording, recordingStartedAtMs) {
            val startedAt = recordingStartedAtMs
            val elapsedMs = if (isRecording && startedAt != null) {
                (liveElapsedTickMs - startedAt).coerceAtLeast(0L)
            } else {
                0L
            }
            RecordingTimerFormatter.formatMinSec(elapsedMs)
        }

        val density = LocalDensity.current
        var topBarHeightDp by remember { mutableStateOf(if (isLandscape) 46.dp else 54.dp) }
        var bottomDeckHeightDp by remember { mutableStateOf(208.dp) }
        val filmShelfOpen = activeSheet == ActiveSheet.FILM_SHELF
        val isCameraLive = engineState.phase == EnginePhase.STREAMING || engineState.phase == EnginePhase.RECORDING
        val isRawSupported = engineState.isRawActive && (activeSensor?.supportsRaw != false)

        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    K1000ViewfinderStage(
                        viewModel = viewModel,
                        previewOpen = previewOpen,
                        settings = settings,
                        activeSensor = activeSensor,
                        liveExposure = liveExposure,
                        isCine = isCine,
                        isRecording = isRecording,
                        timecodeText = recordingElapsedText,
                        mirrorSlapActive = mirrorSlapActive,
                        focusState = focusState,
                        scopeConfigWaveform = scopeConfig.waveform,
                        waveform = waveform,
                        audioLevels = audioLevels,
                        isDollyRunning = dollyRunning || sequenceTransport == SequenceTransport.RUNNING,
                        activeCameraFeature = activeCameraFeature,
                        featureMenuOpen = featureMenuOpen,
                        selfTimerDurationS = selfTimerDurationS,
                        selfTimerCountdownS = selfTimerCountdownS,
                        activeTopStrip = activeTopStrip,
                        zoomExpanded = zoomExpanded,
                        activeProDial = activeProDial,
                        activeStockKey = activeStock?.key,
                        activeStockIsEffect = activeStockIsEffect,
                        effectCustomizerOpen = effectCustomizerOpen,
                        activeSheet = activeSheet,
                        feedbackOpen = feedbackDraft != null,
                        uiMessage = uiMessage,
                        engineState = engineState,
                        pendingCrash = pendingCrash,
                        insetSides = WindowInsetsSides.Start,
                        isLandscape = true,
                        topOverlayOffset = topBarHeightDp,
                        bottomOverlayOffset = 0.dp,
                        deviceOrientationDeg = 0,
                        onDismissOverlays = {
                            activeTopStrip = ActiveTopStrip.NONE
                            zoomExpanded = false
                            featureMenuOpen = false
                            activeProDial = ProDialTarget.NONE
                            effectCustomizerOpen = false
                        },
                        onCloseTopStrip = { activeTopStrip = ActiveTopStrip.NONE },
                        onDismissBannerUi = { viewModel.uiMessage.value = null },
                        onDismissCrash = { viewModel.dismissPendingCrash() },
                        onRetryStream = { viewModel.retryCameraStream() },
                        onReportIssue = { err, crash -> viewModel.openFeedbackSheet(IssueKind.BUG_REPORT, err, crash) },
                        onOpenSettings = toggleStudioSettings,
                        onToggleFeatureMenu = {
                            activeTopStrip = ActiveTopStrip.NONE
                            zoomExpanded = false
                            activeProDial = ProDialTarget.NONE
                            effectCustomizerOpen = false
                            featureMenuOpen = !featureMenuOpen
                        },
                        onSelectFeature = { feature ->
                            featureMenuOpen = false
                            viewModel.setActiveCameraFeature(feature)
                        },
                        onToggleDolly = { viewModel.toggleDollyMove() },
                        onOpenDollySettings = openDollyMovesSettings,
                        onSelectProDial = {
                            if (it != ProDialTarget.NONE) effectCustomizerOpen = false
                            activeProDial = it
                        },
                        onSetIso = { iso, commit -> viewModel.setIsoFromDial(iso, commit) },
                        onSetShutter = { ns, commit -> viewModel.setShutterFromDial(ns, commit) },
                        onSetAperture = { ap, commit -> viewModel.setApertureFromDial(ap, commit) },
                        onSetFocusDiopters = { d, commit -> viewModel.setManualFocusDiopters(d, commit) },
                        onFixedApertureInfo = fixedApertureNotice,
                        onUpdateEffectCustomization = { viewModel.updateEffectCustomization(it) },
                        onCloseEffectCustomizer = { effectCustomizerOpen = false },
                        onFeatureMenuBounds = { coachTargetBounds[CoachMarkTarget.FEATURE_MENU_BTN] = it },
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (!filmShelfOpen) {
                        K1000TopIconBezel(
                            settings = settings,
                            activeTopStrip = activeTopStrip,
                            activeSheet = activeSheet,
                            compact = true,
                            insetSides = WindowInsetsSides.Top + WindowInsetsSides.Start,
                            onToggleStrip = toggleTopStrip,
                            onOpenSettings = toggleStudioSettings,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .onGloballyPositioned { coords ->
                                    coachTargetBounds[CoachMarkTarget.TOP_BAR] = coords.boundsInRoot()
                                }
                                .onSizeChanged { size ->
                                    topBarHeightDp = with(density) { size.height.toDp() }
                                },
                        )
                    }
                }

                if (!filmShelfOpen) {
                    K1000ChromeTrimDivider(vertical = true)

                    K1000LandscapeThumbGrip(
                        captureMode = settings.captureMode,
                        isCine = isCine,
                        isRecording = isRecording,
                        isCapturingPhoto = isCapturingPhoto,
                        settings = settings,
                        activeStock = activeStock,
                        activeStockIsEffect = activeStockIsEffect,
                        lastFilmName = lastFilmName,
                        lastEffectName = lastEffectName,
                        effectCustomizerOpen = effectCustomizerOpen,
                        stackedThumbs = stackedThumbs,
                        zoomTopology = zoomTopology,
                        uiZoomRatio = uiZoomRatio,
                        equivFocalMm = equivFocalMm,
                        onOpenFilmShelf = openFilmShelf,
                        onQuickSelectFilmOrFx = quickSelectFilmOrFx,
                        onToggleEffectCustomizer = toggleEffectCustomizer,
                        onZoomDrag = { viewModel.setZoomFromSlider(it, commitSensor = false) },
                        onZoomCommit = { viewModel.setZoomFromSlider(it, commitSensor = true) },
                        onSelectOpticalStop = { viewModel.selectOpticalStop(it) },
                        onExpandVernier = { zoomExpanded = it; zoomDragging = it },
                        onShutterOrRecord = handleShutterOrRecord,
                        onModeSelect = selectCaptureMode,
                        onTogglePro = toggleProMode,
                        onOpenGallery = { activeSheet = ActiveSheet.GALLERY },
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                // Full-height live camera viewfinder behind translucent black top bar & bottom deck
                K1000ViewfinderStage(
                    viewModel = viewModel,
                    previewOpen = previewOpen,
                    settings = settings,
                    activeSensor = activeSensor,
                    liveExposure = liveExposure,
                    isCine = isCine,
                    isRecording = isRecording,
                    timecodeText = recordingElapsedText,
                    mirrorSlapActive = mirrorSlapActive,
                    focusState = focusState,
                    scopeConfigWaveform = scopeConfig.waveform,
                    waveform = waveform,
                    audioLevels = audioLevels,
                    isDollyRunning = dollyRunning || sequenceTransport == SequenceTransport.RUNNING,
                    activeCameraFeature = activeCameraFeature,
                    featureMenuOpen = featureMenuOpen,
                    selfTimerDurationS = selfTimerDurationS,
                    selfTimerCountdownS = selfTimerCountdownS,
                    activeTopStrip = activeTopStrip,
                    zoomExpanded = zoomExpanded,
                    activeProDial = activeProDial,
                    activeStockKey = activeStock?.key,
                    activeStockIsEffect = activeStockIsEffect,
                    effectCustomizerOpen = effectCustomizerOpen,
                    activeSheet = activeSheet,
                    feedbackOpen = feedbackDraft != null,
                    uiMessage = uiMessage,
                    engineState = engineState,
                    pendingCrash = pendingCrash,
                    insetSides = WindowInsetsSides.Horizontal,
                    isLandscape = false,
                    topOverlayOffset = topBarHeightDp,
                    bottomOverlayOffset = if (filmShelfOpen) 0.dp else bottomDeckHeightDp,
                    deviceOrientationDeg = deviceOrientationDeg,
                    onDismissOverlays = {
                        activeTopStrip = ActiveTopStrip.NONE
                        zoomExpanded = false
                        featureMenuOpen = false
                        activeProDial = ProDialTarget.NONE
                        effectCustomizerOpen = false
                    },
                    onCloseTopStrip = { activeTopStrip = ActiveTopStrip.NONE },
                    onDismissBannerUi = { viewModel.uiMessage.value = null },
                    onDismissCrash = { viewModel.dismissPendingCrash() },
                    onRetryStream = { viewModel.retryCameraStream() },
                    onReportIssue = { err, crash -> viewModel.openFeedbackSheet(IssueKind.BUG_REPORT, err, crash) },
                    onOpenSettings = toggleStudioSettings,
                    onToggleFeatureMenu = {
                        activeTopStrip = ActiveTopStrip.NONE
                        zoomExpanded = false
                        activeProDial = ProDialTarget.NONE
                        effectCustomizerOpen = false
                        featureMenuOpen = !featureMenuOpen
                    },
                    onSelectFeature = { feature ->
                        featureMenuOpen = false
                        viewModel.setActiveCameraFeature(feature)
                    },
                    onToggleDolly = { viewModel.toggleDollyMove() },
                    onOpenDollySettings = openDollyMovesSettings,
                    onSelectProDial = {
                        if (it != ProDialTarget.NONE) effectCustomizerOpen = false
                        activeProDial = it
                    },
                    onSetIso = { iso, commit -> viewModel.setIsoFromDial(iso, commit) },
                    onSetShutter = { ns, commit -> viewModel.setShutterFromDial(ns, commit) },
                    onSetAperture = { ap, commit -> viewModel.setApertureFromDial(ap, commit) },
                    onSetFocusDiopters = { d, commit -> viewModel.setManualFocusDiopters(d, commit) },
                    onFixedApertureInfo = fixedApertureNotice,
                    onUpdateEffectCustomization = { viewModel.updateEffectCustomization(it) },
                    onCloseEffectCustomizer = { effectCustomizerOpen = false },
                    onFeatureMenuBounds = { coachTargetBounds[CoachMarkTarget.FEATURE_MENU_BTN] = it },
                    modifier = Modifier.fillMaxSize(),
                )

                // ZONE 1: TRANSLUCENT BLACK ICON TOP BAR
                if (!filmShelfOpen) {
                    K1000TopIconBezel(
                        settings = settings,
                        activeTopStrip = activeTopStrip,
                        activeSheet = activeSheet,
                        compact = false,
                        insetSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                        onToggleStrip = toggleTopStrip,
                        onOpenSettings = toggleStudioSettings,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .onGloballyPositioned { coords ->
                                coachTargetBounds[CoachMarkTarget.TOP_BAR] = coords.boundsInRoot()
                            }
                            .onSizeChanged { size ->
                                topBarHeightDp = with(density) { size.height.toDp() }
                            },
                    )
                }

                // ZONE 3: BLACK-TO-TRANSPARENT GRADIENT CONTROL DECK BELOW TELEMETRY STRIP
                if (!filmShelfOpen) {
                    K1000PortraitThumbDeck(
                        captureMode = settings.captureMode,
                        isCine = isCine,
                        isRecording = isRecording,
                        isCapturingPhoto = isCapturingPhoto,
                        settings = settings,
                        activeSensor = activeSensor,
                        liveExposure = liveExposure,
                        activeProDial = activeProDial,
                        activeStock = activeStock,
                        activeStockIsEffect = activeStockIsEffect,
                        lastFilmName = lastFilmName,
                        lastEffectName = lastEffectName,
                        effectCustomizerOpen = effectCustomizerOpen,
                        stackedThumbs = stackedThumbs,
                        zoomTopology = zoomTopology,
                        uiZoomRatio = uiZoomRatio,
                        equivFocalMm = equivFocalMm,
                        isRawSupported = isRawSupported,
                        isFrontFacing = isFrontFacing,
                        canSwitchCamera = canSwitchCamera,
                        onSelectStillFormat = { viewModel.setStillFormat(it) },
                        onSelectVideoMode = { viewModel.setOutputMode(it) },
                        onToggleCameraFacing = { viewModel.toggleCameraFacing() },
                        onTogglePro = toggleProMode,
                        onSelectProDial = {
                            if (it != ProDialTarget.NONE) effectCustomizerOpen = false
                            activeProDial = it
                        },
                        onSetIso = { iso, commit -> viewModel.setIsoFromDial(iso, commit) },
                        onSetShutter = { ns, commit -> viewModel.setShutterFromDial(ns, commit) },
                        onSetAperture = { ap, commit -> viewModel.setApertureFromDial(ap, commit) },
                        onSetFocusDiopters = { d, commit -> viewModel.setManualFocusDiopters(d, commit) },
                        onFixedApertureInfo = fixedApertureNotice,
                        onUpdateEffectCustomization = { viewModel.updateEffectCustomization(it) },
                        onQuickSelectFilmOrFx = quickSelectFilmOrFx,
                        onToggleEffectCustomizer = toggleEffectCustomizer,
                        onCloseEffectCustomizer = { effectCustomizerOpen = false },
                        onOpenFilmShelf = openFilmShelf,
                        onZoomDrag = { viewModel.setZoomFromSlider(it, commitSensor = false) },
                        onZoomCommit = { viewModel.setZoomFromSlider(it, commitSensor = true) },
                        onSelectOpticalStop = { viewModel.selectOpticalStop(it) },
                        onExpandVernier = { zoomExpanded = it; zoomDragging = it },
                        onShutterOrRecord = handleShutterOrRecord,
                        onModeSelect = selectCaptureMode,
                        onOpenGallery = { activeSheet = ActiveSheet.GALLERY },
                        onFilmBounds = { coachTargetBounds[CoachMarkTarget.FILM_CANISTER] = it },
                        onModeRowBounds = { coachTargetBounds[CoachMarkTarget.MODE_ROW] = it },
                        onCaptureModeBounds = { coachTargetBounds[CoachMarkTarget.PRO_MODE_PILL] = it },
                        onShutterBounds = { coachTargetBounds[CoachMarkTarget.SHUTTER] = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { size ->
                                bottomDeckHeightDp = with(density) { size.height.toDp() }
                            },
                    )
                }
            }
        }

        SheetHostOverlay(
            activeSheet = activeSheet,
            openSettingsToStudio = false,
            isLandscape = isLandscape,
            isCameraLive = isCameraLive,
            viewModel = viewModel,
            onDismiss = {
                activeSheet = ActiveSheet.NONE
            },
        )

        // Non-modal translucent Effects bottom sheet (no dim backdrop — upper viewfinder stays clear & live)
        AnimatedVisibility(
            visible = effectCustomizerOpen && activeStockIsEffect && activeStock != null && activeSheet == ActiveSheet.NONE,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(150)),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            activeStock?.let { stock ->
                K1000EffectBottomSheet(
                    effectKey = stock.key,
                    customization = settings.effectCustomization,
                    onUpdate = { viewModel.updateEffectCustomization(it) },
                    onClose = { effectCustomizerOpen = false },
                )
            }
        }

        if (dollySheetOpen) {
            DollyConfigSheet(
                initialConfig = dollyConfig,
                defaultConfig = viewModel.defaultDollyConfig(),
                onSave = { config ->
                    viewModel.saveDollyConfig(config)
                    dollySheetOpen = false
                },
                onSaveAndRun = { config ->
                    dollySheetOpen = false
                    viewModel.runDollyMove(config)
                },
                onDismiss = { dollySheetOpen = false },
            )
        }

        if (dollyGuideVisible) {
            DollyZoomGuideOverlay(
                onDismiss = { viewModel.dismissDollyGuide() },
            )
        }

        if (doubleExposureGuideVisible) {
            DoubleExposureGuideOverlay(
                onDismiss = { viewModel.dismissDoubleExposureGuide() },
            )
        }

        if (dollyAfPromptVisible) {
            DollyAfLockPromptOverlay(
                onLockFirst = { viewModel.dismissDollyAfPrompt() },
                onRunAnyway = { viewModel.runDollyIgnoringAfLock() },
            )
        }

        feedbackDraft?.let { draft ->
            FeedbackSheet(
                draft = draft,
                viewModel = viewModel,
                onDismiss = { viewModel.dismissFeedbackSheet() },
            )
        }

        if (
            rebrandNoticeSeen &&
            !coachMarksCompleted &&
            activeSheet == ActiveSheet.NONE &&
            !dollySheetOpen &&
            !dollyGuideVisible &&
            !doubleExposureGuideVisible &&
            !dollyAfPromptVisible &&
            feedbackDraft == null
        ) {
            CameraCoachMarksOverlay(
                targetBounds = coachTargetBounds,
                onComplete = { viewModel.completeCoachMarks() },
            )
        }

        if (!rebrandNoticeSeen) {
            RebrandNoticeDialog(
                onDismiss = { viewModel.dismissRebrandNotice() },
            )
        }
    }
}

/**
 * ZONE 1: Consolidated 7-Shortcut Top Bar styled as a recessed instrument glass pill
 * matching K1000PrimeLensPill:
 *   Aspect | Flash | WB | Grain | Halation | NR | Settings
 */
@Composable
private fun K1000TopIconBezel(
    settings: CaptureSettings,
    activeTopStrip: ActiveTopStrip,
    activeSheet: ActiveSheet,
    compact: Boolean,
    insetSides: WindowInsetsSides,
    onToggleStrip: (ActiveTopStrip) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flashIcon = when (settings.flashMode) {
        FlashMode.AUTO -> LumilithIcons.FlashAuto
        FlashMode.ON -> LumilithIcons.FlashOn
        FlashMode.ALWAYS_ON -> LumilithIcons.FlashlightOn
        FlashMode.OFF -> LumilithIcons.FlashOff
    }
    val currentAspect = AspectGuide.fromRatio(settings.guideAspect)
    val aspectNonDefault = currentAspect != AspectGuide.FULL
    val wbActive = abs(settings.wbWarmthOffset) > 0.04f
    val kelvinApprox = (5500 + (settings.wbWarmthOffset * 850f)).roundToInt().coerceIn(2800, 8000)
    val wbLabel = if (wbActive) "${kelvinApprox}K" else "WB"
    val flashShort = when (settings.flashMode) {
        FlashMode.OFF -> "OFF"
        FlashMode.AUTO -> "AUTO"
        FlashMode.ON -> "ON"
        FlashMode.ALWAYS_ON -> "TORCH"
    }
    val grainShort = when (settings.grainLevel) {
        GrainLevel.OFF -> "OFF"
        GrainLevel.FINE -> "FINE"
        GrainLevel.STOCK -> "GRAIN"
        GrainLevel.STRONG -> "HVY"
    }
    val halationShort = when (settings.halationLevel) {
        HalationLevel.OFF -> "OFF"
        HalationLevel.SUBTLE -> "SUB"
        HalationLevel.STOCK -> "HALO"
        HalationLevel.STRONG -> "STR"
    }
    val nrShort = settings.noiseReductionLevel.label

    val topBarScrim = remember {
        Brush.verticalGradient(
            0f to K1000Obsidian.copy(alpha = 0.82f),
            0.78f to K1000Obsidian.copy(alpha = 0.45f),
            1f to Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(topBarScrim),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(insetSides))
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            RecessedGaugeWell(
                radius = 999.dp,
                borderColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 40.dp else 44.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 3.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TopBezelIconButton(
                        icon = LumilithIcons.GridOn,
                        valueLabel = currentAspect.label,
                        contentDescription = "Select aspect ratio",
                        highlighted = aspectNonDefault,
                        stripExpanded = activeTopStrip == ActiveTopStrip.ASPECT,
                        compact = compact,
                        onClick = { onToggleStrip(ActiveTopStrip.ASPECT) },
                        modifier = Modifier.weight(1f),
                    )
                    TopBezelIconButton(
                        icon = flashIcon,
                        valueLabel = flashShort,
                        contentDescription = "Flash ${settings.flashMode.label.lowercase(Locale.US)}",
                        highlighted = settings.flashMode != FlashMode.OFF,
                        stripExpanded = activeTopStrip == ActiveTopStrip.FLASH,
                        compact = compact,
                        onClick = { onToggleStrip(ActiveTopStrip.FLASH) },
                        modifier = Modifier.weight(1f),
                    )
                    TopBezelIconButton(
                        icon = LumilithIcons.WhiteBalance,
                        valueLabel = wbLabel,
                        contentDescription = "White balance ${if (wbActive) "${kelvinApprox}K" else "auto"}",
                        highlighted = wbActive,
                        stripExpanded = activeTopStrip == ActiveTopStrip.WB,
                        compact = compact,
                        onClick = { onToggleStrip(ActiveTopStrip.WB) },
                        modifier = Modifier.weight(1f),
                    )
                    TopBezelIconButton(
                        icon = LumilithIcons.FilmGrain,
                        valueLabel = grainShort,
                        contentDescription = "Film grain ${settings.grainLevel.label.lowercase(Locale.US)}",
                        highlighted = settings.grainLevel != GrainLevel.STOCK,
                        stripExpanded = activeTopStrip == ActiveTopStrip.GRAIN,
                        compact = compact,
                        onClick = { onToggleStrip(ActiveTopStrip.GRAIN) },
                        modifier = Modifier.weight(1f),
                    )
                    TopBezelIconButton(
                        icon = LumilithIcons.HalationGlow,
                        valueLabel = halationShort,
                        contentDescription = "Film halation ${settings.halationLevel.label.lowercase(Locale.US)}",
                        highlighted = settings.halationLevel != HalationLevel.STOCK,
                        stripExpanded = activeTopStrip == ActiveTopStrip.HALATION,
                        compact = compact,
                        onClick = { onToggleStrip(ActiveTopStrip.HALATION) },
                        modifier = Modifier.weight(1f),
                    )
                    TopBezelIconButton(
                        icon = LumilithIcons.NoiseReduction,
                        valueLabel = nrShort,
                        contentDescription = "Noise reduction ${settings.noiseReductionLevel.label.lowercase(Locale.US)}",
                        highlighted = settings.noiseReductionLevel != NoiseReductionLevel.OFF,
                        stripExpanded = activeTopStrip == ActiveTopStrip.NR,
                        compact = compact,
                        onClick = { onToggleStrip(ActiveTopStrip.NR) },
                        modifier = Modifier.weight(1f),
                    )
                    TopBezelIconButton(
                        icon = LumilithIcons.Settings,
                        valueLabel = "MENU",
                        contentDescription = "Camera and studio settings",
                        highlighted = false,
                        stripExpanded = activeSheet == ActiveSheet.STUDIO_SETTINGS,
                        compact = compact,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBezelIconButton(
    icon: ImageVector,
    valueLabel: String,
    contentDescription: String,
    highlighted: Boolean,
    stripExpanded: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val bgColor = when {
        stripExpanded -> K1000WarmAmber
        highlighted -> K1000WarmAmber.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val tint = when {
        stripExpanded -> K1000OnWarmAmber
        highlighted -> K1000WarmAmber
        else -> K1000EngravedWhite.copy(alpha = 0.86f)
    }
    val labelColor = when {
        stripExpanded -> K1000OnWarmAmber
        highlighted -> K1000WarmAmber
        else -> K1000MutedInk
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(if (compact) 14.dp else 15.dp),
            )
            Text(
                text = valueLabel,
                color = labelColor,
                fontSize = if (compact) 7.sp else 7.5.sp,
                fontFamily = JetBrainsMono,
                fontWeight = if (stripExpanded || highlighted) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = 0.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Expandable top bezel overlay strips anchored cleanly at top of the viewfinder:
 *   - ASPECT:   `FULL`, `4:3`, `1:1`, `16:9`
 *   - FLASH:    `AUTO`, `ON`, `ALWAYS ON`, `OFF`
 *   - WB:       Kelvin presets (`AUTO`, `3200K`–`7500K`) + `WB COLD <-> WARM` gradient slider
 *   - GRAIN:    `OFF`, `FINE`, `STOCK`, `HEAVY`
 *   - HALATION: `OFF`, `SUBTLE`, `STOCK`, `STRONG`
 *   - NR:       `OFF`, `LOW`, `MED`, `HIGH`
 */
@Composable
private fun K1000ExpandableTopStrips(
    activeTopStrip: ActiveTopStrip,
    settings: CaptureSettings,
    activeSensor: SensorInfo?,
    viewModel: MainViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Aspect Ratio Strip
        AnimatedVisibility(
            visible = activeTopStrip == ActiveTopStrip.ASPECT,
            enter = fadeIn(tween(110)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            val currentAspect = AspectGuide.fromRatio(settings.guideAspect)
            TopStripContainer {
                RecessedGaugeWell(
                    radius = 999.dp,
                    borderColor = Color.Transparent,
                    modifier = Modifier.height(38.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TOP_STRIP_ASPECTS.forEach { aspect ->
                            TopStripOptionPill(
                                label = aspect.label,
                                selected = currentAspect == aspect,
                                onClick = {
                                    viewModel.updateSettings {
                                        it.copy(guideAspect = aspect.ratio, cropAspectInCapture = true)
                                    }
                                    onClose()
                                },
                            )
                        }
                    }
                }
            }
        }

        // Flash Mode Strip
        AnimatedVisibility(
            visible = activeTopStrip == ActiveTopStrip.FLASH,
            enter = fadeIn(tween(110)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            TopStripContainer {
                RecessedGaugeWell(
                    radius = 999.dp,
                    borderColor = Color.Transparent,
                    modifier = Modifier.height(38.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FlashMode.entries.forEach { mode ->
                            TopStripOptionPill(
                                label = mode.label,
                                selected = settings.flashMode == mode,
                                onClick = {
                                    viewModel.updateSettings { it.copy(flashMode = mode) }
                                    onClose()
                                },
                            )
                        }
                    }
                }
            }
        }

        // White Balance Strip (Kelvin Preset Pill + Cold-to-Warm Gradient Slider Pill)
        AnimatedVisibility(
            visible = activeTopStrip == ActiveTopStrip.WB,
            enter = fadeIn(tween(110)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            val kelvinApprox = (5500 + (settings.wbWarmthOffset * 850f)).roundToInt().coerceIn(2800, 8000)
            TopStripContainer {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Row 1: Quick Kelvin Presets
                    RecessedGaugeWell(
                        radius = 999.dp,
                        borderColor = Color.Transparent,
                        modifier = Modifier.height(38.dp),
                    ) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 5.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(WB_KELVIN_PRESETS) { (label, offset) ->
                                val isAuto = label == "AUTO"
                                val selected = if (isAuto) {
                                    abs(settings.wbWarmthOffset) <= 0.04f
                                } else {
                                    label != "5500K" && abs(settings.wbWarmthOffset - offset) <= 0.25f
                                }
                                TopStripOptionPill(
                                    label = label,
                                    selected = selected,
                                    onClick = {
                                        viewModel.updateSettings { it.copy(wbWarmthOffset = offset) }
                                    },
                                )
                            }
                        }
                    }

                    // Row 2: WB Cold-to-Warm Gradient Slider
                    RecessedGaugeWell(
                        radius = 999.dp,
                        borderColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "COLD",
                                color = K1000WbColdBlue,
                                fontSize = 9.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Medium,
                            )
                            K1000WarmthGradientSlider(
                                value = settings.wbWarmthOffset.coerceIn(-3.0f, 3.0f),
                                onValueChange = { v ->
                                    val stepped = (v * 10f).roundToInt() / 10f
                                    viewModel.updateSettings { it.copy(wbWarmthOffset = stepped) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp),
                            )
                            Text(
                                text = "WARM",
                                color = K1000WarmAmber,
                                fontSize = 9.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${kelvinApprox}K",
                                color = K1000EngravedWhite,
                                fontSize = 9.5.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.width(40.dp),
                            )
                        }
                    }
                }
            }
        }

        // Film Grain Quick Strip
        AnimatedVisibility(
            visible = activeTopStrip == ActiveTopStrip.GRAIN,
            enter = fadeIn(tween(110)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            TopStripContainer {
                RecessedGaugeWell(
                    radius = 999.dp,
                    borderColor = Color.Transparent,
                    modifier = Modifier.height(38.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GrainLevel.entries.forEach { level ->
                            TopStripOptionPill(
                                label = level.label.uppercase(Locale.US),
                                selected = settings.grainLevel == level,
                                onClick = {
                                    viewModel.updateSettings { it.copy(grainLevel = level) }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Halation Quick Strip
        AnimatedVisibility(
            visible = activeTopStrip == ActiveTopStrip.HALATION,
            enter = fadeIn(tween(110)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            TopStripContainer {
                RecessedGaugeWell(
                    radius = 999.dp,
                    borderColor = Color.Transparent,
                    modifier = Modifier.height(38.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HalationLevel.entries.forEach { level ->
                            TopStripOptionPill(
                                label = level.label.uppercase(Locale.US),
                                selected = settings.halationLevel == level,
                                onClick = {
                                    viewModel.updateSettings { it.copy(halationLevel = level) }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Edge-Preserving Noise Reduction Quick Strip
        AnimatedVisibility(
            visible = activeTopStrip == ActiveTopStrip.NR,
            enter = fadeIn(tween(110)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            TopStripContainer {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RecessedGaugeWell(
                        radius = 999.dp,
                        borderColor = Color.Transparent,
                        modifier = Modifier.height(38.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 5.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NoiseReductionLevel.entries.forEach { level ->
                                TopStripOptionPill(
                                    label = level.label,
                                    selected = settings.noiseReductionLevel == level,
                                    onClick = {
                                        viewModel.updateSettings {
                                            it.copy(
                                                noiseReductionLevel = level,
                                                processing = it.processing.copy(
                                                    noiseReduction = level != NoiseReductionLevel.OFF,
                                                ),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        text = when (settings.noiseReductionLevel) {
                            NoiseReductionLevel.OFF -> "Process Zero · NR bypassed"
                            NoiseReductionLevel.LOW -> "Filmic · ISO chroma & light temporal"
                            NoiseReductionLevel.MEDIUM -> "Filmic · ISO chroma, temporal & 4f night burst"
                            NoiseReductionLevel.HIGH -> "Deep shadow chroma, temporal & 6f night burst"
                        },
                        color = K1000MutedInk.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMono,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopStripContainer(
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
private fun TopStripOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) K1000WarmAmber else Color.Transparent)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = if (selected) 11.dp else 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) K1000OnWarmAmber else K1000MutedInk,
            fontSize = 10.sp,
            fontFamily = JetBrainsMono,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Custom Cold (#60A5FA) -> Neutral (#EAE6DF) -> Warm (#F5A623) horizontal scrub bar matching Stitch `#wb-slider`. */
@Composable
private fun K1000WarmthGradientSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val norm = ((value + 3.0f) / 6.0f).coerceIn(0f, 1f)
    var widthPx by remember { mutableFloatStateOf(1f) }
    val latestOnChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = modifier
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(widthPx) {
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    latestOnChange(-3.0f + frac * 6.0f)
                }
            }
            .pointerInput(widthPx) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                    latestOnChange(-3.0f + frac * 6.0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = 6.dp.toPx()
            val cy = size.height * 0.5f
            val r = trackH * 0.5f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    0.0f to K1000WbColdBlue,
                    0.5f to Color(0xFFEAE6DF),
                    1.0f to K1000WarmAmber,
                ),
                topLeft = Offset(0f, cy - r),
                size = androidx.compose.ui.geometry.Size(size.width, trackH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            )
            // Center neutral detent notch (5500K)
            drawLine(
                color = K1000Obsidian.copy(alpha = 0.6f),
                start = Offset(size.width * 0.5f, cy - r),
                end = Offset(size.width * 0.5f, cy + r),
                strokeWidth = 1.dp.toPx(),
            )
            val thumbR = 7.dp.toPx()
            val tx = (thumbR + norm * (size.width - thumbR * 2f)).coerceIn(thumbR, size.width - thumbR)
            drawCircle(color = K1000Obsidian, radius = thumbR + 1.2.dp.toPx(), center = Offset(tx, cy))
            drawCircle(color = K1000EngravedWhite, radius = thumbR, center = Offset(tx, cy))
        }
    }
}

/**
 * ZONE 2: Direct-Manipulation Optical Viewfinder containing live Camera2 feed, framing masks,
 * microprism reticle + vertical EV indicator, expandable top strips, 120ms mirror-slap blackout,
 * 0.8s leader-threading overlay, and the 50% transparent centered telemetry strip (with `● AF-C`).
 */
@Composable
private fun K1000ViewfinderStage(
    viewModel: MainViewModel,
    previewOpen: Boolean,
    settings: CaptureSettings,
    activeSensor: SensorInfo?,
    liveExposure: com.lumilith.domain.LiveExposureReadout,
    isCine: Boolean,
    isRecording: Boolean,
    timecodeText: String,
    mirrorSlapActive: Boolean,
    focusState: FocusPointState,
    scopeConfigWaveform: Boolean,
    waveform: com.lumilith.domain.WaveformData?,
    audioLevels: FloatArray,
    isDollyRunning: Boolean,
    activeCameraFeature: CameraToolFeature,
    featureMenuOpen: Boolean,
    selfTimerDurationS: Int,
    selfTimerCountdownS: Int,
    activeTopStrip: ActiveTopStrip,
    zoomExpanded: Boolean,
    activeProDial: ProDialTarget,
    activeStockKey: String?,
    activeStockIsEffect: Boolean,
    effectCustomizerOpen: Boolean,
    activeSheet: ActiveSheet,
    feedbackOpen: Boolean,
    uiMessage: String?,
    engineState: com.lumilith.domain.EngineState,
    pendingCrash: com.lumilith.camera.diagnostics.CrashRecord?,
    insetSides: WindowInsetsSides,
    isLandscape: Boolean,
    topOverlayOffset: Dp = 0.dp,
    bottomOverlayOffset: Dp = 0.dp,
    deviceOrientationDeg: Int = 0,
    onDismissOverlays: () -> Unit,
    onCloseTopStrip: () -> Unit,
    onDismissBannerUi: () -> Unit,
    onDismissCrash: () -> Unit,
    onRetryStream: () -> Unit,
    onReportIssue: (String?, com.lumilith.camera.diagnostics.CrashRecord?) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFeatureMenu: () -> Unit,
    onSelectFeature: (CameraToolFeature) -> Unit,
    onToggleDolly: () -> Unit,
    onOpenDollySettings: () -> Unit,
    onSelectProDial: (ProDialTarget) -> Unit,
    onSetIso: (Int?, Boolean) -> Unit,
    onSetShutter: (Long?, Boolean) -> Unit,
    onSetAperture: (Float?, Boolean) -> Unit,
    onSetFocusDiopters: (Float?, Boolean) -> Unit,
    onFixedApertureInfo: () -> Unit,
    onUpdateEffectCustomization: ((EffectCustomization) -> EffectCustomization) -> Unit,
    onCloseEffectCustomizer: () -> Unit,
    onFeatureMenuBounds: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val previewRotDeg by viewModel.previewRotationDeg.collectAsState()
    val doubleExposure by viewModel.doubleExposure.collectAsState()
    val showChromeOverlays = activeSheet != ActiveSheet.FILM_SHELF
    val isSideways = !isLandscape && (deviceOrientationDeg == 90 || deviceOrientationDeg == 270)
    val scopeRotation = when {
        isLandscape -> 0f
        deviceOrientationDeg == 90 -> -90f
        deviceOrientationDeg == 270 -> 90f
        else -> 0f
    }

    Box(modifier = modifier.background(K1000Obsidian)) {
        if (previewOpen) {
            ViewfinderPreviewLayer(
                viewModel = viewModel,
                guideAspect = settings.guideAspect,
                rawWidth = engineState.rawWidth.takeIf { it > 0 } ?: 4096,
                rawHeight = engineState.rawHeight.takeIf { it > 0 } ?: 3072,
                previewRotDeg = previewRotDeg,
                mirrorSlapActive = mirrorSlapActive,
                isRecording = isRecording,
                focusState = focusState,
                evBias = settings.filmPushEv,
                ghostOverlayBitmap = doubleExposure.frame1Preview,
                interactive = showChromeOverlays,
                showOverlays = showChromeOverlays,
                onTapFocus = { nx, ny, w, h, lock ->
                    viewModel.tapToFocus(nx, ny, w, h, lock)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topOverlayOffset),
            )
        }

        // Translucent large countdown numeral while Self-Timer ticks down
        if (selfTimerCountdownS > 0 && showChromeOverlays) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topOverlayOffset, bottom = bottomOverlayOffset),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = selfTimerCountdownS.toString(),
                    color = K1000EngravedWhite.copy(alpha = 0.90f),
                    fontSize = 112.sp,
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2).sp,
                )
            }
        }

        // Dismiss top strips / feature context menu / pro dial / effect customizer / vernier zoom on outside tap
        if (activeSheet == ActiveSheet.NONE && !feedbackOpen &&
            (activeTopStrip != ActiveTopStrip.NONE || zoomExpanded || featureMenuOpen || activeProDial != ProDialTarget.NONE || effectCustomizerOpen)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onDismissOverlays,
                    ),
            )
        }

        if (showChromeOverlays) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(insetSides)),
            ) {
                val viewfinderHeightDp = (maxHeight - topOverlayOffset - bottomOverlayOffset).coerceAtLeast(0.dp)

                // Scopes oriented cleanly to landscape and placed side by side in the top-left corner
                if (isLandscape) {
                    if (scopeConfigWaveform || isCine) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = topOverlayOffset + 10.dp, start = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            if (scopeConfigWaveform) {
                                WaveformOverlay(
                                    data = waveform,
                                    compact = true,
                                    onClick = onOpenSettings,
                                )
                            }
                            if (isCine) {
                                VuMeter(
                                    levels = audioLevels,
                                    compact = true,
                                    modifier = Modifier
                                        .width(88.dp)
                                        .height(44.dp),
                                )
                            }
                        }
                    }
                } else if (isSideways) {
                    // Phone is portrait-locked but tilted sideways: place Waveform & Audio Monitor side by side
                    // at the physical top-left corner of the landscape frame (90° -> TopStart, 270° -> BottomEnd).
                    if (scopeConfigWaveform || isCine) {
                        val scopeCorner = if (deviceOrientationDeg == 90) Alignment.TopStart else Alignment.BottomEnd
                        val scopePadding = if (deviceOrientationDeg == 90) {
                            Modifier.padding(top = topOverlayOffset + 10.dp, start = 10.dp)
                        } else {
                            Modifier.padding(bottom = bottomOverlayOffset + 46.dp, end = 10.dp)
                        }
                        Row(
                            modifier = Modifier
                                .align(scopeCorner)
                                .then(scopePadding)
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        Constraints(
                                            minWidth = 0,
                                            maxWidth = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.maxWidth,
                                            minHeight = 0,
                                            maxHeight = constraints.maxWidth,
                                        ),
                                    )
                                    layout(placeable.height, placeable.width) {
                                        val x = (placeable.height - placeable.width) / 2
                                        val y = (placeable.width - placeable.height) / 2
                                        placeable.placeRelativeWithLayer(x, y) {
                                            rotationZ = scopeRotation
                                        }
                                    }
                                },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            if (scopeConfigWaveform) {
                                WaveformOverlay(
                                    data = waveform,
                                    compact = true,
                                    onClick = onOpenSettings,
                                )
                            }
                            if (isCine) {
                                VuMeter(
                                    levels = audioLevels,
                                    compact = true,
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(44.dp),
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = topOverlayOffset + 10.dp, end = 10.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (scopeConfigWaveform) {
                            WaveformOverlay(
                                data = waveform,
                                compact = true,
                                onClick = onOpenSettings,
                            )
                        }
                        if (isCine) {
                            VuMeter(
                                levels = audioLevels,
                                compact = true,
                                modifier = Modifier.width(96.dp),
                            )
                        }
                    }
                }

                if (focusState.locked && activeTopStrip == ActiveTopStrip.NONE) {
                    AfLockBadge(
                        focusDiopters = focusState.focusDiopters,
                        onUnlock = { viewModel.unlockFocus() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = topOverlayOffset + 10.dp),
                    )
                }

                CameraStatusBannerHost(
                    uiMessage = uiMessage,
                    engineState = engineState,
                    pendingCrash = pendingCrash,
                    onDismissUiMessage = onDismissBannerUi,
                    onDismissCrash = onDismissCrash,
                    onRetry = onRetryStream,
                    onReport = onReportIssue,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topOverlayOffset + if (focusState.locked) 46.dp else 10.dp),
                )

                // Expandable Top Bezel Strips (Aspect / Flash / WB / Grain / Halation / NR)
                K1000ExpandableTopStrips(
                    activeTopStrip = activeTopStrip,
                    settings = settings,
                    activeSensor = activeSensor,
                    viewModel = viewModel,
                    onClose = onCloseTopStrip,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topOverlayOffset),
                )

                // Telemetry strip stays horizontal in true landscape (effectiveDeg = 0),
                // and stretches cleanly along the physical bottom edge when portrait-locked & tilted sideways.
                val effectiveTelemetryDeg = if (isLandscape) 0 else deviceOrientationDeg
                var settledTelemetryDeg by remember { mutableStateOf(effectiveTelemetryDeg) }
                LaunchedEffect(effectiveTelemetryDeg) {
                    if (effectiveTelemetryDeg != settledTelemetryDeg) {
                        delay(180L)
                        settledTelemetryDeg = effectiveTelemetryDeg
                    }
                }
                val telemetryAlignment = when (settledTelemetryDeg) {
                    90 -> Alignment.CenterEnd
                    270 -> Alignment.CenterStart
                    else -> Alignment.BottomCenter
                }
                K1000ViewfinderTelemetryStrip(
                    isCine = isCine,
                    isRecording = isRecording,
                    timecodeText = timecodeText,
                    settings = settings,
                    activeSensor = activeSensor,
                    liveExposure = liveExposure,
                    isRawActive = engineState.isRawActive && (activeSensor?.supportsRaw != false),
                    deviceOrientationDeg = effectiveTelemetryDeg,
                    stripLengthDp = viewfinderHeightDp,
                    modifier = Modifier
                        .align(telemetryAlignment)
                        .padding(
                            top = if (settledTelemetryDeg == 90 || settledTelemetryDeg == 270) topOverlayOffset else 0.dp,
                            bottom = if (settledTelemetryDeg == 90 || settledTelemetryDeg == 270) {
                                bottomOverlayOffset
                            } else {
                                bottomOverlayOffset + 8.dp
                            },
                        ),
                )

                // Suppress unused parameter lint while FX tuning uses the root non-modal bottom sheet.
                @Suppress("UNUSED_EXPRESSION")
                onUpdateEffectCustomization
                @Suppress("UNUSED_EXPRESSION")
                onCloseEffectCustomizer

                // Landscape Pro manual controls strip positioned above the telemetry strip
                if (isLandscape && settings.proModeEnabled && activeSheet == ActiveSheet.NONE && !isRecording && !(effectCustomizerOpen && activeStockIsEffect)) {
                    K1000ProManualStrip(
                        settings = settings,
                        activeSensor = activeSensor,
                        liveExposure = liveExposure,
                        activeDial = activeProDial,
                        onSelectDial = onSelectProDial,
                        onSetIso = onSetIso,
                        onSetShutter = onSetShutter,
                        onSetAperture = onSetAperture,
                        onSetFocusDiopters = onSetFocusDiopters,
                        onFixedApertureInfo = onFixedApertureInfo,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 64.dp, bottom = 44.dp),
                    )
                }

                // Unified Camera Features context menu + vertical floating control rail
                // anchored on the right edge directly above the front-camera toggle.
                // Hide Tools button when FX mode is active; keep Dolly Zoom accessible while recording video.
                if (activeSheet == ActiveSheet.NONE && !activeStockIsEffect && (!isRecording || isCine)) {
                    CameraFeatureMenuAndRail(
                        activeFeature = activeCameraFeature,
                        menuOpen = featureMenuOpen,
                        isCine = isCine,
                        isRecording = isRecording,
                        isDollyRunning = isDollyRunning,
                        doubleExposure = doubleExposure,
                        selfTimerDurationS = selfTimerDurationS,
                        selfTimerCountdownS = selfTimerCountdownS,
                        onToggleMenu = onToggleFeatureMenu,
                        onSelectFeature = onSelectFeature,
                        onToggleDolly = onToggleDolly,
                        onReverseDolly = { viewModel.reverseDollyConfig() },
                        onOpenDollyGuide = { viewModel.openDollyGuide() },
                        onOpenDollySettings = onOpenDollySettings,
                        onToggleDoubleExposure = { viewModel.toggleDoubleExposure() },
                        onSetDoubleExposureBlend = { viewModel.setDoubleExposureBlend(it) },
                        onResetDoubleExposure = { viewModel.cancelDoubleExposure(disableMode = false) },
                        onOpenDoubleExposureGuide = { viewModel.openDoubleExposureGuide() },
                        onSetSelfTimer = { viewModel.setSelfTimerDuration(it) },
                        onTriggerBounds = onFeatureMenuBounds,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = when {
                                    isLandscape -> 12.dp
                                    settledTelemetryDeg == 90 -> 42.dp
                                    else -> 16.dp
                                },
                                bottom = if (isLandscape) 12.dp else bottomOverlayOffset + 12.dp,
                            ),
                    )
                }
            }
        }
    }
}

/**
 * ZONE 3 (Portrait): Black-to-transparent gradient control deck overlaid below telemetry strip:
 *   Row 1: Format left (`JPG/RAW/R+J` or `MP4/DNG`) | Zoom Selector center | Selfie/Rear toggle right
 *   Row 2: Centered `PHOTO / VIDEO` pill (exact same height as zoom selector)
 *   Row 3: Borderless Film Canister (Left) | Brushed Chrome Shutter (Center) | Stacked Frames (Right)
 */
@Composable
private fun K1000PortraitThumbDeck(
    captureMode: CaptureMode,
    isCine: Boolean,
    isRecording: Boolean,
    isCapturingPhoto: Boolean,
    settings: CaptureSettings,
    activeSensor: SensorInfo?,
    liveExposure: com.lumilith.domain.LiveExposureReadout,
    activeProDial: ProDialTarget,
    activeStock: com.lumilith.domain.FilmStock?,
    activeStockIsEffect: Boolean,
    lastFilmName: String?,
    lastEffectName: String?,
    effectCustomizerOpen: Boolean,
    stackedThumbs: List<Bitmap?>,
    zoomTopology: com.lumilith.camera.OpticalZoomMapper.ZoomTopology,
    uiZoomRatio: Float,
    equivFocalMm: Int,
    isRawSupported: Boolean,
    isFrontFacing: Boolean,
    canSwitchCamera: Boolean,
    onSelectStillFormat: (StillCaptureFormat) -> Unit,
    onSelectVideoMode: (OutputMode) -> Unit,
    onToggleCameraFacing: () -> Unit,
    onTogglePro: () -> Unit,
    onSelectProDial: (ProDialTarget) -> Unit,
    onSetIso: (Int?, Boolean) -> Unit,
    onSetShutter: (Long?, Boolean) -> Unit,
    onSetAperture: (Float?, Boolean) -> Unit,
    onSetFocusDiopters: (Float?, Boolean) -> Unit,
    onFixedApertureInfo: () -> Unit,
    onUpdateEffectCustomization: ((EffectCustomization) -> EffectCustomization) -> Unit,
    onQuickSelectFilmOrFx: (Boolean) -> Unit,
    onToggleEffectCustomizer: () -> Unit,
    onCloseEffectCustomizer: () -> Unit,
    onOpenFilmShelf: () -> Unit,
    onZoomDrag: (Float) -> Unit,
    onZoomCommit: (Float) -> Unit,
    onSelectOpticalStop: (com.lumilith.camera.OpticalZoomMapper.OpticalStop) -> Unit,
    onExpandVernier: (Boolean) -> Unit,
    onShutterOrRecord: () -> Unit,
    onModeSelect: (CaptureMode) -> Unit,
    onOpenGallery: () -> Unit,
    onFilmBounds: (Rect) -> Unit = {},
    onModeRowBounds: (Rect) -> Unit = {},
    onCaptureModeBounds: (Rect) -> Unit = {},
    onShutterBounds: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val bottomDeckGradient = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.38f to Color(0xB8000000),
            1f to Color.Black,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bottomDeckGradient),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(start = 16.dp, end = 16.dp, top = if (settings.proModeEnabled) 10.dp else 20.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (settings.proModeEnabled) 12.dp else 14.dp),
        ) {
            // Effects customization is presented via the root non-modal translucent bottom sheet.
            @Suppress("UNUSED_EXPRESSION")
            effectCustomizerOpen
            @Suppress("UNUSED_EXPRESSION")
            onUpdateEffectCustomization
            @Suppress("UNUSED_EXPRESSION")
            onCloseEffectCustomizer

            // Pro manual controls strip placed between the zoom toggles and the telemetry strip
            AnimatedVisibility(
                visible = settings.proModeEnabled,
                enter = fadeIn(tween(140)) + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                K1000ProManualStrip(
                    settings = settings,
                    activeSensor = activeSensor,
                    liveExposure = liveExposure,
                    activeDial = activeProDial,
                    onSelectDial = onSelectProDial,
                    onSetIso = onSetIso,
                    onSetShutter = onSetShutter,
                    onSetAperture = onSetAperture,
                    onSetFocusDiopters = onSetFocusDiopters,
                    onFixedApertureInfo = onFixedApertureInfo,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }

            // Row 1: Left-aligned Format Picker (JPG/RAW/R+J or MP4/DNG) | Centered Zoom Selector | Right-aligned Camera Switch (retained disabled in Pro mode)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords -> onModeRowBounds(coords.boundsInRoot()) },
            ) {
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    if (isCine) {
                        K1000VideoFormatButton(
                            selectedMode = settings.outputMode,
                            isRawSupported = isRawSupported,
                            enabled = !isRecording,
                            onSelectMode = onSelectVideoMode,
                        )
                    } else {
                        K1000StillFormatButton(
                            selectedFormat = settings.stillFormat,
                            isRawSupported = isRawSupported,
                            onSelectFormat = onSelectStillFormat,
                        )
                    }
                }

                K1000PrimeLensPill(
                    topology = zoomTopology,
                    currentZoom = uiZoomRatio,
                    equivFocalMm = equivFocalMm,
                    onZoomDrag = onZoomDrag,
                    onZoomCommit = onZoomCommit,
                    onSelectOpticalStop = onSelectOpticalStop,
                    onExpandVernier = onExpandVernier,
                    modifier = Modifier.align(Alignment.Center),
                )

                if (canSwitchCamera) {
                    K1000CameraFacingButton(
                        isFrontFacing = isFrontFacing,
                        enabled = !isRecording && !settings.proModeEnabled,
                        disabledReason = "Camera flip disabled in Pro mode (rear camera only)",
                        onClick = onToggleCameraFacing,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }

            // Row 2: Centered PHOTO / VIDEO / PRO Mode Pill (consistent height with zoom selector)
            K1000CaptureModePill(
                captureMode = captureMode,
                isRecording = isRecording,
                onSelect = onModeSelect,
                proModeEnabled = settings.proModeEnabled,
                onTogglePro = onTogglePro,
                modifier = Modifier.onGloballyPositioned { coords ->
                    onCaptureModeBounds(coords.boundsInRoot())
                },
            )

            // Row 3: 3-Column Thumb-Arc Primary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        K1000FilmFxTogglePill(
                            isEffectActive = activeStockIsEffect,
                            lastFilmName = lastFilmName,
                            lastEffectName = lastEffectName,
                            onSelectFilm = { onQuickSelectFilmOrFx(false) },
                            onSelectFx = { onQuickSelectFilmOrFx(true) },
                        )
                        K1000FilmCanisterButton(
                            settings = settings,
                            activeStock = activeStock,
                            expanded = false,
                            onClick = onOpenFilmShelf,
                            buttonSize = 76.dp,
                            onCustomizeEffect = if (activeStockIsEffect) onToggleEffectCustomizer else null,
                            customizeExpanded = effectCustomizerOpen,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                onFilmBounds(coords.boundsInRoot())
                            },
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    K1000ChromeShutterButton(
                        isCine = isCine,
                        isRecording = isRecording,
                        busy = isCapturingPhoto,
                        onClick = onShutterOrRecord,
                        buttonSize = 80.dp,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            onShutterBounds(coords.boundsInRoot())
                        },
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    K1000StackedGalleryButton(
                        thumbs = stackedThumbs,
                        onClick = onOpenGallery,
                        buttonSize = 76.dp,
                    )
                }
            }
        }
    }
}

/**
 * ZONE 3 (Landscape): Symmetrical Right-Hand Leatherette Thumb Grip preserving full wide viewfinder.
 */
@Composable
private fun K1000LandscapeThumbGrip(
    captureMode: CaptureMode,
    isCine: Boolean,
    isRecording: Boolean,
    isCapturingPhoto: Boolean,
    settings: CaptureSettings,
    activeStock: com.lumilith.domain.FilmStock?,
    activeStockIsEffect: Boolean,
    lastFilmName: String?,
    lastEffectName: String?,
    effectCustomizerOpen: Boolean,
    stackedThumbs: List<Bitmap?>,
    zoomTopology: com.lumilith.camera.OpticalZoomMapper.ZoomTopology,
    uiZoomRatio: Float,
    equivFocalMm: Int,
    onOpenFilmShelf: () -> Unit,
    onQuickSelectFilmOrFx: (Boolean) -> Unit,
    onToggleEffectCustomizer: () -> Unit,
    onZoomDrag: (Float) -> Unit,
    onZoomCommit: (Float) -> Unit,
    onSelectOpticalStop: (com.lumilith.camera.OpticalZoomMapper.OpticalStop) -> Unit,
    onExpandVernier: (Boolean) -> Unit,
    onShutterOrRecord: () -> Unit,
    onModeSelect: (CaptureMode) -> Unit,
    onTogglePro: () -> Unit,
    onOpenGallery: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxHeight()
            .background(K1000DeckBase)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Top + WindowInsetsSides.Bottom)),
    ) {
        K1000LeatheretteDeckBackground(
            modifier = Modifier.matchParentSize(),
            topChromeRail = false,
        )
        val compactH = maxHeight < 370.dp
        val sideBtnSize = if (compactH) 56.dp else 64.dp
        val shutterSize = if (compactH) 62.dp else 70.dp

        Column(
            modifier = Modifier
                .width(136.dp)
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                K1000FilmFxTogglePill(
                    isEffectActive = activeStockIsEffect,
                    lastFilmName = lastFilmName,
                    lastEffectName = lastEffectName,
                    onSelectFilm = { onQuickSelectFilmOrFx(false) },
                    onSelectFx = { onQuickSelectFilmOrFx(true) },
                    compact = true,
                )
                K1000FilmCanisterButton(
                    settings = settings,
                    activeStock = activeStock,
                    expanded = false,
                    onClick = onOpenFilmShelf,
                    buttonSize = sideBtnSize,
                    onCustomizeEffect = if (activeStockIsEffect) onToggleEffectCustomizer else null,
                    customizeExpanded = effectCustomizerOpen,
                )
            }

            K1000PrimeLensPill(
                topology = zoomTopology,
                currentZoom = uiZoomRatio,
                equivFocalMm = equivFocalMm,
                onZoomDrag = onZoomDrag,
                onZoomCommit = onZoomCommit,
                onSelectOpticalStop = onSelectOpticalStop,
                onExpandVernier = onExpandVernier,
                compact = true,
            )

            K1000ChromeShutterButton(
                isCine = isCine,
                isRecording = isRecording,
                busy = isCapturingPhoto,
                onClick = onShutterOrRecord,
                buttonSize = shutterSize,
            )

            K1000CaptureModePill(
                captureMode = captureMode,
                isRecording = isRecording,
                onSelect = onModeSelect,
                compact = true,
                proModeEnabled = settings.proModeEnabled,
                onTogglePro = onTogglePro,
            )

            K1000StackedGalleryButton(
                thumbs = stackedThumbs,
                onClick = onOpenGallery,
                buttonSize = sideBtnSize,
            )
        }
    }
}

@Composable
private fun ViewfinderPreviewLayer(
    viewModel: MainViewModel,
    guideAspect: Float,
    rawWidth: Int,
    rawHeight: Int,
    previewRotDeg: Int,
    mirrorSlapActive: Boolean,
    isRecording: Boolean,
    focusState: FocusPointState,
    evBias: Float,
    ghostOverlayBitmap: android.graphics.Bitmap? = null,
    interactive: Boolean = true,
    showOverlays: Boolean = true,
    onTapFocus: (Float, Float, Int, Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }
    var evDragging by remember { mutableStateOf(false) }
    var dragEvAccumulator by remember { mutableFloatStateOf(evBias) }
    val currentEvUpdated by rememberUpdatedState(evBias)
    val evDragSpanPx = with(density) { 200.dp.toPx() }

    val gestureModifier = if (interactive) {
        Modifier
            .pointerInput(surfaceSize) {
                detectTapGestures(
                    onTap = { pos ->
                        if (surfaceSize.width > 0 && surfaceSize.height > 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTapFocus(
                                (pos.x / surfaceSize.width).coerceIn(0f, 1f),
                                (pos.y / surfaceSize.height).coerceIn(0f, 1f),
                                surfaceSize.width,
                                surfaceSize.height,
                                false,
                            )
                        }
                    },
                    onDoubleTap = { pos ->
                        if (surfaceSize.width > 0 && surfaceSize.height > 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTapFocus(
                                (pos.x / surfaceSize.width).coerceIn(0f, 1f),
                                (pos.y / surfaceSize.height).coerceIn(0f, 1f),
                                surfaceSize.width,
                                surfaceSize.height,
                                true,
                            )
                        }
                    },
                )
            }
            .pointerInput(surfaceSize, evDragSpanPx) {
                detectVerticalDragGestures(
                    onDragStart = {
                        evDragging = true
                        dragEvAccumulator = currentEvUpdated
                        viewModel.holdFocusReticle(true)
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val prevStep = kotlin.math.round(dragEvAccumulator * 2f)
                        val nextEv = ExposureCompensationMapper.applyVerticalDragEv(
                            currentEv = dragEvAccumulator,
                            dragDeltaY = dragAmount,
                            dragSpanPx = evDragSpanPx,
                        )
                        dragEvAccumulator = nextEv
                        if (kotlin.math.round(nextEv * 2f) != prevStep) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        viewModel.setLiveViewfinderEv(nextEv)
                    },
                    onDragEnd = {
                        evDragging = false
                        viewModel.commitViewfinderEv()
                        viewModel.holdFocusReticle(false)
                    },
                    onDragCancel = {
                        evDragging = false
                        viewModel.commitViewfinderEv()
                        viewModel.holdFocusReticle(false)
                    },
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .onSizeChanged { surfaceSize = it }
            .then(gestureModifier),
    ) {
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            val surface = holder.surface
                            if (surface != null && surface.isValid) {
                                viewModel.onPreviewSurfaceAvailable(surface)
                            }
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                            val surface = holder.surface
                            if (surface != null && surface.isValid && width > 0 && height > 0) {
                                viewModel.onPreviewSurfaceAvailable(surface)
                            }
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            viewModel.onPreviewSurfaceDestroyed()
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Exact viewport-matched Double Exposure Frame 1 ghost overlay across every aspect ratio
        if (ghostOverlayBitmap != null && surfaceSize.width > 0 && surfaceSize.height > 0) {
            val vp = com.lumilith.engine.TapFocusMapper.computePreviewViewport(
                surfaceW = surfaceSize.width,
                surfaceH = surfaceSize.height,
                rawW = rawWidth.coerceAtLeast(1),
                rawH = rawHeight.coerceAtLeast(1),
                previewRotDeg = previewRotDeg,
                cropAspect = guideAspect,
            )
            val vpWidthDp = with(density) { vp.width.toDp() }
            val vpHeightDp = with(density) { vp.height.toDp() }
            Image(
                bitmap = ghostOverlayBitmap.asImageBitmap(),
                contentDescription = "Double exposure Frame 1 ghost overlay",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            vp.x.roundToInt(),
                            vp.y.roundToInt(),
                        )
                    }
                    .size(width = vpWidthDp, height = vpHeightDp)
                    .alpha(0.42f),
            )
        }

        if (showOverlays) {
            FramingGuideOverlay(
                guideAspect = guideAspect,
                rawWidth = rawWidth,
                rawHeight = rawHeight,
                previewRotDeg = previewRotDeg,
                modifier = Modifier.fillMaxSize(),
            )

            K1000MicroprismReticleOverlay(
                focusState = focusState,
                evBias = evBias,
                evDragging = evDragging,
                surfaceSize = surfaceSize,
            )

            // 120ms Mirror-Slap Blackout matching Stitch `#shutter-blackout`
            val blackoutAlpha by animateFloatAsState(
                targetValue = if (mirrorSlapActive) 0.96f else 0f,
                animationSpec = tween(durationMillis = 120),
                label = "mirrorSlapBlackout",
            )
            if (blackoutAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(blackoutAlpha)
                        .background(K1000Obsidian),
                )
            }

            if (isRecording) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, K1000SafelightRed.copy(alpha = 0.78f)),
                )
            }
        }
    }
}

/**
 * Tap-at-Point Microprism Reticle + Discoverable Vertical EV Indicator matching Stitch `#reticle-group`:
 *   - 80dp circular outer ring (`border-warm-amber/75`) with 4 cardinal hairline dashes
 *   - 36dp inner microprism dot-grid circle (`border-engraved-white/75`)
 *   - Compact dark bordered vertical EV gauge (`Sun` icon + 2dp x 40dp Warm Amber fill bar) right beside the reticle.
 */
@Composable
private fun K1000MicroprismReticleOverlay(
    focusState: FocusPointState,
    evBias: Float,
    evDragging: Boolean,
    surfaceSize: IntSize,
) {
    if (surfaceSize.width <= 0 || surfaceSize.height <= 0) return

    val targetNormX = if (focusState.status == AfPointStatus.CONTINUOUS) 0.5f else focusState.normX.coerceIn(0f, 1f)
    val targetNormY = if (focusState.status == AfPointStatus.CONTINUOUS) 0.5f else focusState.normY.coerceIn(0f, 1f)

    val animNormX by animateFloatAsState(
        targetValue = targetNormX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "reticleNormX",
    )
    val animNormY by animateFloatAsState(
        targetValue = targetNormY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "reticleNormY",
    )

    val reticleSizeDp = 80.dp
    val density = LocalDensity.current
    val reticlePx = with(density) { reticleSizeDp.toPx() }
    val halfPx = reticlePx * 0.5f
    val padPx = with(density) { 48.dp.toPx() }
    val cx = (animNormX * surfaceSize.width).coerceIn(padPx, (surfaceSize.width - padPx).coerceAtLeast(padPx))
    val cy = (animNormY * surfaceSize.height).coerceIn(padPx, (surfaceSize.height - padPx).coerceAtLeast(padPx))

    val pulseScale by animateFloatAsState(
        targetValue = when (focusState.status) {
            AfPointStatus.SEARCHING -> 1.12f
            AfPointStatus.LOCKED -> 0.94f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "focusReticleScale",
    )

    val ringColor = when (focusState.status) {
        AfPointStatus.LOCKED -> K1000WarmAmber
        AfPointStatus.FOCUSED -> LiveGreen
        AfPointStatus.FAILED -> K1000SafelightRed
        AfPointStatus.SEARCHING -> K1000WarmAmber
        AfPointStatus.CONTINUOUS -> K1000WarmAmber.copy(alpha = 0.78f)
    }

    val evNorm = ((evBias - ExposureCompensationMapper.MIN_EV) /
        (ExposureCompensationMapper.MAX_EV - ExposureCompensationMapper.MIN_EV)).coerceIn(0f, 1f)
    val placeEvOnLeft = cx > surfaceSize.width * 0.76f

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.offset {
                val evBlockW = if (placeEvOnLeft) with(density) { 30.dp.toPx() } else 0f
                IntOffset(
                    x = (cx - halfPx - evBlockW).toInt(),
                    y = (cy - halfPx).toInt(),
                )
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (placeEvOnLeft) {
                ReticleEvPill(evNorm = evNorm, evBias = evBias, evDragging = evDragging)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(
                    modifier = Modifier
                        .size(reticleSizeDp)
                        .scale(pulseScale),
                ) {
                    val r = size.minDimension * 0.44f
                    val rInner = size.minDimension * 0.225f
                    val midX = size.width * 0.5f
                    val midY = size.height * 0.5f
                    val strokePx = 1.2.dp.toPx()
                    val dashLen = 8.dp.toPx()
                    val dashOut = 5.dp.toPx()

                    // Outer Warm Amber ring
                    drawCircle(
                        color = ringColor,
                        radius = r,
                        center = Offset(midX, midY),
                        style = Stroke(width = strokePx),
                    )

                    // 4 Cardinal hairline calibration ticks
                    drawLine(ringColor, Offset(midX, midY - r - dashOut), Offset(midX, midY - r - dashOut + dashLen), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(midX, midY + r + dashOut - dashLen), Offset(midX, midY + r + dashOut), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(midX - r - dashOut, midY), Offset(midX - r - dashOut + dashLen, midY), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(midX + r + dashOut - dashLen, midY), Offset(midX + r + dashOut, midY), strokeWidth = strokePx, cap = StrokeCap.Round)

                    // Inner microprism dot-grid pattern (.microprism-grid)
                    val dotStep = 3.2.dp.toPx()
                    val dotR = 0.65.dp.toPx()
                    var dx = -rInner
                    while (dx <= rInner) {
                        var dy = -rInner
                        while (dy <= rInner) {
                            if (dx * dx + dy * dy <= (rInner - dotR) * (rInner - dotR)) {
                                drawCircle(
                                    color = K1000EngravedWhite.copy(alpha = 0.24f),
                                    radius = dotR,
                                    center = Offset(midX + dx, midY + dy),
                                )
                            }
                            dy += dotStep
                        }
                        dx += dotStep
                    }

                    // Inner engraved-white microprism border
                    drawCircle(
                        color = K1000EngravedWhite.copy(alpha = 0.78f),
                        radius = rInner,
                        center = Offset(midX, midY),
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    if (focusState.status == AfPointStatus.LOCKED) {
                        drawCircle(color = K1000WarmAmber, radius = 2.4.dp.toPx(), center = Offset(midX, midY))
                    }
                }

                val tag = when (focusState.status) {
                    AfPointStatus.LOCKED -> "AF LOCK"
                    AfPointStatus.FOCUSED -> "AF"
                    AfPointStatus.SEARCHING -> "..."
                    AfPointStatus.FAILED -> "AF"
                    AfPointStatus.CONTINUOUS -> if (evDragging) String.format(Locale.US, "%+.1f EV", evBias) else ""
                }
                if (tag.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(K1000Obsidian.copy(alpha = 0.85f))
                            .border(0.75.dp, ringColor.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (focusState.status == AfPointStatus.LOCKED) {
                            Icon(
                                imageVector = LumilithIcons.Lock,
                                contentDescription = null,
                                tint = ringColor,
                                modifier = Modifier.size(9.dp),
                            )
                        }
                        Text(
                            text = tag,
                            color = ringColor,
                            fontSize = 9.sp,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (!placeEvOnLeft) {
                ReticleEvPill(evNorm = evNorm, evBias = evBias, evDragging = evDragging)
            }
        }
    }
}

@Composable
private fun ReticleEvPill(
    evNorm: Float,
    evBias: Float,
    evDragging: Boolean,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(K1000Obsidian.copy(alpha = if (evDragging) 0.90f else 0.72f))
            .border(
                width = 0.9.dp,
                color = if (evDragging || abs(evBias) > 0.04f) K1000WarmAmber.copy(alpha = 0.85f) else K1000Outline,
                shape = RoundedCornerShape(3.dp),
            )
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = LumilithIcons.Sun,
            contentDescription = "Exposure Compensation",
            tint = K1000WarmAmber,
            modifier = Modifier.size(12.dp),
        )
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(K1000Gunmetal),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(evNorm.coerceIn(0.04f, 1f))
                    .background(K1000WarmAmber),
            )
        }
    }
}

@Composable
private fun AfLockBadge(
    focusDiopters: Float,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (focusDiopters > 0.01f) {
        val m = 1f / focusDiopters
        "AF LOCK · ${"%.2f".format(Locale.US, m)}m"
    } else if (focusDiopters == 0f) {
        "AF LOCK · INF"
    } else {
        "AF LOCK"
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(SpecPillRadius))
            .background(K1000Obsidian.copy(alpha = 0.88f))
            .border(1.dp, K1000WarmAmber.copy(alpha = 0.85f), RoundedCornerShape(SpecPillRadius))
            .clickable(onClick = onUnlock)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = LumilithIcons.Lock,
            contentDescription = "Focus Locked — tap to unlock",
            tint = K1000WarmAmber,
            modifier = Modifier.size(12.dp),
        )
        MonoText(label, color = K1000WarmAmber, size = 10, weight = FontWeight.Bold)
        MonoText("UNLOCK", color = K1000MutedInk, size = 9, weight = FontWeight.Medium)
    }
}

@Composable
private fun CameraFeatureMenuAndRail(
    activeFeature: CameraToolFeature,
    menuOpen: Boolean,
    isCine: Boolean,
    isRecording: Boolean,
    isDollyRunning: Boolean,
    doubleExposure: com.lumilith.camera.DoubleExposureState,
    selfTimerDurationS: Int,
    selfTimerCountdownS: Int,
    onToggleMenu: () -> Unit,
    onSelectFeature: (CameraToolFeature) -> Unit,
    onToggleDolly: () -> Unit,
    onReverseDolly: () -> Unit,
    onOpenDollyGuide: () -> Unit,
    onOpenDollySettings: () -> Unit,
    onToggleDoubleExposure: () -> Unit,
    onSetDoubleExposureBlend: (DoubleExposureBlend) -> Unit,
    onResetDoubleExposure: () -> Unit,
    onOpenDoubleExposureGuide: () -> Unit,
    onSetSelfTimer: (Int) -> Unit,
    onTriggerBounds: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hasActiveState = activeFeature != CameraToolFeature.NONE ||
        isDollyRunning ||
        doubleExposure.enabled ||
        selfTimerDurationS > 0 ||
        selfTimerCountdownS > 0

    // Keep Dolly Zoom controls available while recording video, even if the user didn't pre-open the rail.
    val effectiveRailFeature = when {
        activeFeature == CameraToolFeature.NONE && (isDollyRunning || (isRecording && isCine)) -> {
            CameraToolFeature.DOLLY_ZOOM
        }
        else -> activeFeature
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Vertical floating control rail for the currently selected feature
        AnimatedVisibility(
            visible = !menuOpen && effectiveRailFeature != CameraToolFeature.NONE,
            enter = fadeIn(tween(130)) + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(K1000Obsidian.copy(alpha = 0.84f))
                    .border(1.dp, K1000Outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (effectiveRailFeature) {
                    CameraToolFeature.DOLLY_ZOOM -> {
                        RailChipButton(
                            label = if (isDollyRunning) "STOP" else "GO",
                            active = isDollyRunning,
                            activeBg = if (isDollyRunning) K1000SafelightRed else K1000WarmAmber,
                            activeFg = if (isDollyRunning) Color.White else K1000OnWarmAmber,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleDolly()
                            },
                        )
                        RailChipButton(
                            label = "⇄",
                            active = false,
                            activeBg = Color(0xFF1B1D22),
                            activeFg = K1000WarmAmber,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onReverseDolly()
                            },
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B1D22))
                                .border(1.dp, K1000Outline, CircleShape)
                                .clickable(role = Role.Button) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenDollyGuide()
                                }
                                .semantics { contentDescription = "Dolly zoom guide" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "?",
                                color = K1000WarmAmber,
                                fontSize = 13.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B1D22))
                                .border(1.dp, K1000Outline, CircleShape)
                                .clickable(role = Role.Button) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenDollySettings()
                                }
                                .semantics { contentDescription = "Dolly zoom settings" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = LumilithIcons.Settings,
                                contentDescription = null,
                                tint = K1000EngravedWhite,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    CameraToolFeature.DOUBLE_EXPOSURE -> {
                        if (isCine) {
                            Text(
                                text = "PHOTO",
                                color = K1000MutedInk,
                                fontSize = 8.5.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        RailChipButton(
                            label = when {
                                !doubleExposure.enabled -> "2X OFF"
                                doubleExposure.frame1Preview != null -> "2X F2"
                                else -> "2X F1"
                            },
                            active = doubleExposure.enabled,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleDoubleExposure()
                            },
                        )
                        if (doubleExposure.lockedOrientationDeg != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(K1000WarmAmber.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = LumilithIcons.Lock,
                                    contentDescription = "Orientation locked for double exposure Frame 2",
                                    tint = K1000WarmAmber,
                                    modifier = Modifier.size(9.dp),
                                )
                                Text(
                                    text = "LOCKED",
                                    color = K1000WarmAmber,
                                    fontSize = 8.sp,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp,
                                )
                            }
                        }
                        if (doubleExposure.enabled) {
                            DoubleExposureBlend.entries.forEach { mode ->
                                val selected = doubleExposure.blendMode == mode
                                RailChipButton(
                                    label = mode.label,
                                    active = selected,
                                    activeBg = Color(0xFF2D281D),
                                    activeFg = K1000GoldenYellow,
                                    borderColor = if (selected) K1000GoldenYellow else Color.Transparent,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetDoubleExposureBlend(mode)
                                    },
                                )
                            }
                            if (doubleExposure.frame1Preview != null) {
                                RailChipButton(
                                    label = "RESET",
                                    active = true,
                                    activeBg = Color(0xFF3A1D1D),
                                    activeFg = Color(0xFFFF8F8F),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onResetDoubleExposure()
                                    },
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B1D22))
                                .border(1.dp, K1000Outline, CircleShape)
                                .clickable(role = Role.Button) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenDoubleExposureGuide()
                                }
                                .semantics { contentDescription = "Double exposure guide" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "?",
                                color = K1000WarmAmber,
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    CameraToolFeature.SELF_TIMER -> {
                        listOf(0 to "OFF", 3 to "3S", 10 to "10S").forEach { (secs, label) ->
                            val selected = selfTimerDurationS == secs
                            RailChipButton(
                                label = label,
                                active = selected,
                                activeBg = if (selected && secs > 0) K1000WarmAmber else if (selected) Color(0xFF262930) else Color.Transparent,
                                activeFg = if (selected && secs > 0) K1000OnWarmAmber else K1000EngravedWhite,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetSelfTimer(secs)
                                },
                            )
                        }
                    }

                    CameraToolFeature.NONE -> Unit
                }
            }
        }

        // Context Menu Popover opening upward above the trigger button
        AnimatedVisibility(
            visible = menuOpen,
            enter = fadeIn(tween(130)) + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            Column(
                modifier = Modifier
                    .width(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(K1000Obsidian.copy(alpha = 0.92f))
                    .border(1.dp, K1000Outline, RoundedCornerShape(14.dp))
                    .padding(vertical = 6.dp),
            ) {
                Text(
                    text = "TOOLS",
                    color = K1000MutedInk,
                    fontSize = 9.5.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                FeatureMenuRow(
                    icon = LumilithIcons.DollyZoom,
                    label = "Dolly Zoom",
                    selected = activeFeature == CameraToolFeature.DOLLY_ZOOM,
                    enabled = isCine,
                    badge = when {
                        !isCine -> "VIDEO"
                        isDollyRunning -> "LIVE"
                        else -> null
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFeature(CameraToolFeature.DOLLY_ZOOM)
                    },
                )
                FeatureMenuRow(
                    icon = LumilithIcons.Layers,
                    label = "Double Exposure",
                    selected = activeFeature == CameraToolFeature.DOUBLE_EXPOSURE,
                    enabled = !isCine && !isRecording,
                    badge = when {
                        isCine -> "PHOTO"
                        doubleExposure.enabled -> "2X"
                        else -> null
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFeature(CameraToolFeature.DOUBLE_EXPOSURE)
                    },
                )
                FeatureMenuRow(
                    icon = LumilithIcons.Timer,
                    label = "Self-Timer",
                    selected = activeFeature == CameraToolFeature.SELF_TIMER,
                    enabled = !isCine && !isRecording,
                    badge = when {
                        isCine -> "PHOTO"
                        selfTimerDurationS > 0 -> "${selfTimerDurationS}S"
                        else -> null
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFeature(CameraToolFeature.SELF_TIMER)
                    },
                )
                if (activeFeature != CameraToolFeature.NONE) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .height(1.dp)
                            .background(K1000Outline.copy(alpha = 0.7f)),
                    )
                    FeatureMenuRow(
                        icon = LumilithIcons.Close,
                        label = "Close Rail",
                        selected = false,
                        badge = null,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectFeature(activeFeature)
                        },
                    )
                }
            }
        }

        // Circular obsidian Feature Menu trigger button aligned directly above the camera-switch button
        Box(
            modifier = Modifier
                .size(38.dp)
                .onGloballyPositioned { coords -> onTriggerBounds(coords.boundsInRoot()) }
                .clip(CircleShape)
                .background(K1000Obsidian.copy(alpha = 0.84f))
                .border(
                    width = 1.dp,
                    color = when {
                        menuOpen || hasActiveState -> K1000GoldenYellow
                        else -> K1000Outline
                    },
                    shape = CircleShape,
                )
                .clickable(role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleMenu()
                }
                .semantics {
                    contentDescription = if (menuOpen) "Close camera features menu" else "Open camera features menu"
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when {
                    menuOpen -> LumilithIcons.Close
                    activeFeature == CameraToolFeature.DOLLY_ZOOM -> LumilithIcons.DollyZoom
                    activeFeature == CameraToolFeature.DOUBLE_EXPOSURE -> LumilithIcons.Layers
                    activeFeature == CameraToolFeature.SELF_TIMER -> LumilithIcons.Timer
                    else -> LumilithIcons.Sliders
                },
                contentDescription = null,
                tint = if (menuOpen || hasActiveState) K1000GoldenYellow else K1000EngravedWhite,
                modifier = Modifier.size(18.dp),
            )
            if (!menuOpen && hasActiveState) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isDollyRunning || selfTimerCountdownS > 0) K1000SafelightRed else K1000GoldenYellow),
                )
            }
        }
    }
}

@Composable
private fun FeatureMenuRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badge: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected && enabled) Color(0xFF2B261A) else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(contentAlpha)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected && enabled) K1000GoldenYellow else K1000EngravedWhite,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            color = if (selected && enabled) K1000GoldenYellow else K1000EngravedWhite,
            fontSize = 11.5.sp,
            fontFamily = BarlowCondensed,
            fontWeight = if (selected && enabled) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.4.sp,
            modifier = Modifier.weight(1f),
        )
        if (!badge.isNullOrBlank()) {
            Text(
                text = badge,
                color = if (enabled) K1000GoldenYellow else K1000MutedInk,
                fontSize = 9.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
            )
        } else if (selected && enabled) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(K1000GoldenYellow),
            )
        }
    }
}

@Composable
private fun RailChipButton(
    label: String,
    active: Boolean,
    activeBg: Color = K1000WarmAmber,
    activeFg: Color = K1000OnWarmAmber,
    borderColor: Color = Color.Transparent,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeBg else Color(0xFF17191E))
            .border(
                width = if (borderColor != Color.Transparent) 1.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) activeFg else Color(0xFFB8BDC7),
            fontSize = 9.5.sp,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun CameraStatusBannerHost(
    uiMessage: String?,
    engineState: com.lumilith.domain.EngineState,
    pendingCrash: com.lumilith.camera.diagnostics.CrashRecord?,
    onDismissUiMessage: () -> Unit,
    onDismissCrash: () -> Unit,
    onRetry: () -> Unit,
    onReport: (errorMessage: String?, crash: com.lumilith.camera.diagnostics.CrashRecord?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bannerCrash = pendingCrash.takeIf {
        engineState.phase != EnginePhase.ERROR && uiMessage == null && it != null
    }
    TransientBanner(
        message = when {
            bannerCrash != null -> "Lumilith recovered from an unexpected close"
            else -> uiMessage ?: engineState.message
        },
        onDismiss = {
            if (bannerCrash != null) onDismissCrash() else onDismissUiMessage()
        },
        actionLabel = when {
            engineState.phase == EnginePhase.ERROR -> "RETRY"
            bannerCrash != null -> "REPORT"
            else -> null
        },
        onAction = {
            if (bannerCrash != null) onReport(null, bannerCrash) else onRetry()
        },
        secondaryActionLabel = when {
            engineState.phase == EnginePhase.ERROR -> "REPORT"
            bannerCrash != null -> "DISMISS"
            else -> null
        },
        onSecondaryAction = {
            if (engineState.phase == EnginePhase.ERROR) onReport(engineState.message, null) else if (bannerCrash != null) onDismissCrash()
        },
        modifier = modifier,
    )
}

@Composable
private fun TransientBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(SpecPillRadius))
                .background(K1000Obsidian.copy(alpha = 0.92f))
                .border(1.dp, K1000WarmAmber.copy(alpha = 0.80f), RoundedCornerShape(SpecPillRadius))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LabelText(
                text = message ?: "",
                color = K1000EngravedWhite,
                size = 12,
                maxLines = 2,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(K1000WarmAmber)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MonoText(actionLabel, color = K1000OnWarmAmber, size = 10, weight = FontWeight.Bold)
                }
            }
            if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CardSurface)
                        .border(1.dp, K1000Outline, RoundedCornerShape(6.dp))
                        .clickable(onClick = onSecondaryAction)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoText(secondaryActionLabel, color = K1000EngravedWhite, size = 10, weight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DismissibleTranslucentOverlay(
    onDismiss: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.16f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
        content = content,
    )
}

private fun BoxScope.sheetPlacementModifier(
    isLandscape: Boolean,
    portraitHeightFraction: Float,
    landscapeWidthFraction: Float,
): Modifier = if (isLandscape) {
    Modifier
        .align(Alignment.CenterEnd)
        .fillMaxHeight()
        .fillMaxWidth(landscapeWidthFraction)
} else {
    Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .fillMaxHeight(portraitHeightFraction)
}

@Composable
private fun Modifier.consumeSheetTaps(): Modifier = clickable(
    indication = null,
    interactionSource = remember { MutableInteractionSource() },
    onClick = {},
)

@Composable
private fun SheetHostOverlay(
    activeSheet: ActiveSheet,
    openSettingsToStudio: Boolean,
    isLandscape: Boolean,
    isCameraLive: Boolean,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
) {
    when (activeSheet) {
        ActiveSheet.NONE -> Unit
        ActiveSheet.FILM_SHELF -> FilmShelfSheet(
            viewModel = viewModel,
            isLandscape = isLandscape,
            isCameraLive = isCameraLive,
            onDismiss = onDismiss,
            modifier = Modifier.fillMaxSize(),
        )
        ActiveSheet.STUDIO_SETTINGS -> StudioSettingsSheet(
            viewModel = viewModel,
            isLandscape = isLandscape,
            initialOpenStudio = openSettingsToStudio,
            onDismiss = onDismiss,
        )
        ActiveSheet.GALLERY -> GalleryScreen(
            viewModel = viewModel,
            onDismiss = onDismiss,
        )
    }
}

private fun loadThumbBitmap(
    context: android.content.Context,
    item: GalleryItem,
    maxDim: Int,
): Bitmap? = runCatching {
    val path = item.filePath
    val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (path != null && File(path).exists()) {
        BitmapFactory.decodeFile(path, optsBounds)
        val scale = maxOf(1, maxOf(optsBounds.outWidth, optsBounds.outHeight) / maxDim)
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = scale })
    } else if (item.uri.isNotBlank()) {
        val uri = android.net.Uri.parse(item.uri)
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, optsBounds)
        }
        val scale = maxOf(1, maxOf(optsBounds.outWidth, optsBounds.outHeight) / maxDim)
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = scale })
        }
    } else {
        null
    }
}.getOrNull()
