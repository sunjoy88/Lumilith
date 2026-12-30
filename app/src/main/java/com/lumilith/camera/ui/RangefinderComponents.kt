package com.lumilith.camera.ui

import android.graphics.Bitmap
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.lumilith.camera.OpticalZoomMapper
import com.lumilith.domain.AfPointStatus
import com.lumilith.domain.AsciiColorMode
import com.lumilith.domain.AsciiGlyphMode
import com.lumilith.domain.CaptureMode
import com.lumilith.domain.CaptureSettings
import com.lumilith.domain.ColorPipelineMode
import com.lumilith.domain.CrtPvmMode
import com.lumilith.domain.DitherColorPreset
import com.lumilith.domain.EffectCustomization
import com.lumilith.domain.FilmCategory
import com.lumilith.domain.FilmStock
import com.lumilith.domain.FocusPointState
import com.lumilith.domain.LiveExposureReadout
import com.lumilith.domain.LogProfile
import com.lumilith.domain.OutputMode
import com.lumilith.domain.RgbEchoMode
import com.lumilith.domain.RuttEtraColorMode
import com.lumilith.domain.RuttEtraPhosphor
import com.lumilith.domain.SensorInfo
import com.lumilith.domain.SilkscreenMode
import com.lumilith.domain.StillCaptureFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Engraved machined chassis plate seam (1dp shadow above 1dp chrome outline). */
@Composable
fun MachinedSeamDivider(
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    if (vertical) {
        Row(modifier = modifier.fillMaxHeight().width(2.dp)) {
            Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(SeamShadow))
            Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(K1000OutlineSubtle))
        }
    } else {
        Column(modifier = modifier.fillMaxWidth().height(2.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SeamShadow))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(K1000OutlineSubtle))
        }
    }
}

/** Pentax K1000 Classic Chrome 2dp solid #C8CDD4 trim rail. */
@Composable
fun K1000ChromeTrimDivider(
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    if (vertical) {
        Row(modifier = modifier.fillMaxHeight().width(2.dp)) {
            Box(modifier = Modifier.fillMaxHeight().width(2.dp).background(K1000SecondaryChrome))
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(K1000SecondaryChrome),
        )
    }
}

/**
 * Brushed gunmetal-chrome chassis surface (`.brushed-chassis` from Stitch K1000 Classic Chrome):
 * horizontal metallic reflection sweep with 1dp alternating brushed striations and top specular edge.
 */
@Composable
fun BrushedChassisBackground(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.horizontalGradient(
                0.00f to K1000ChassisStop0,
                0.26f to K1000ChassisStop1,
                0.50f to K1000ChassisStop2,
                0.76f to K1000ChassisStop3,
                1.00f to K1000ChassisStop4,
            ),
        )
        val band = 1.dp.toPx().coerceAtLeast(1f)
        var y = 0f
        var row = 0
        while (y < size.height) {
            drawRect(
                color = if (row % 2 == 0) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.12f),
                topLeft = Offset(0f, y),
                size = Size(size.width, band),
            )
            y += band
            row++
        }
        // Top specular rim & bottom recessed shadow
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(0f, 0.5f),
            end = Offset(size.width, 0.5f),
            strokeWidth = 1.dp.toPx(),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                startY = (size.height - 4.dp.toPx()).coerceAtLeast(0f),
                endY = size.height,
            ),
            topLeft = Offset(0f, (size.height - 4.dp.toPx()).coerceAtLeast(0f)),
            size = Size(size.width, 4.dp.toPx()),
        )
    }
}

/**
 * Pentax K1000 pebble-grain black vulcanite leatherette deck (`.brushed-deck` from Stitch):
 * deep #16171A textured leatherette with vertical shading and inset top shadow beneath the
 * 2dp `#C8CDD4` classic chrome trim rail.
 */
@Composable
fun K1000LeatheretteDeckBackground(
    modifier: Modifier = Modifier,
    topChromeRail: Boolean = true,
) {
    Canvas(modifier = modifier.background(K1000DeckBase)) {
        val step = 6.5.dp.toPx()
        val r = 1.35.dp.toPx()
        val cols = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        for (row in 0..rows) {
            val rowOffset = if (row % 2 == 0) 0f else step * 0.5f
            val y = row * step
            for (col in 0..cols) {
                val hash = ((row * 73856093) xor (col * 19349663)) and 0xFF
                val jitterX = ((hash and 0x0F) / 15f - 0.5f) * step * 0.34f
                val jitterY = (((hash shr 4) and 0x0F) / 15f - 0.5f) * step * 0.34f
                val x = col * step + rowOffset + jitterX
                val py = y + jitterY
                drawCircle(
                    color = K1000VulcanitePebbleLo,
                    radius = r * 1.15f,
                    center = Offset(x + 0.5f, py + 0.7f),
                )
                drawCircle(
                    color = if ((hash and 1) == 0) K1000VulcanitePebbleHi else Color(0xFF1A1C21),
                    radius = r,
                    center = Offset(x, py),
                )
            }
        }
        // Stitch vertical vignette overlay
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Black.copy(alpha = 0.30f),
                0.20f to Color.Black.copy(alpha = 0.08f),
                1.00f to Color.Black.copy(alpha = 0.36f),
            ),
        )
        // Inset top shadow under the chrome trim rail
        val shadowH = 6.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                startY = 0f,
                endY = shadowH,
            ),
            size = Size(size.width, shadowH),
        )
        if (topChromeRail) {
            drawRect(
                color = K1000SecondaryChrome,
                topLeft = Offset.Zero,
                size = Size(size.width, 2.dp.toPx()),
            )
        }
    }
}

/** Recessed instrument glass surface (`.recessed-glass` from Stitch). */
@Composable
fun RecessedGaugeWell(
    modifier: Modifier = Modifier,
    radius: Dp = 6.dp,
    borderColor: Color = K1000Outline,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(K1000RecessedTop, K1000RecessedBottom)),
            )
            .drawWithContent {
                drawContent()
                val shadowH = 4.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x99000000), Color.Transparent),
                        startY = 0f,
                        endY = shadowH,
                    ),
                    size = Size(size.width, shadowH),
                )
            }
            .let { if (borderColor != Color.Transparent) it.border(1.dp, borderColor, shape) else it },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Centered Above Shutter: Prime Lens Detent Pill (`recessed-glass`, rounded-full).
 * Shows the device's real 35mm-equivalent optical focal stops (e.g. `15mm · 24mm · 50mm · 100mm`).
 * Tap any focal length to jump cleanly; drag horizontally across the pill to open continuous Vernier zoom.
 */
@Composable
fun K1000PrimeLensPill(
    topology: OpticalZoomMapper.ZoomTopology,
    currentZoom: Float,
    equivFocalMm: Int,
    onZoomDrag: (Float) -> Unit,
    onZoomCommit: (Float) -> Unit,
    onSelectOpticalStop: (OpticalZoomMapper.OpticalStop) -> Unit,
    onExpandVernier: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val marks = remember(topology.quickMarks, topology.stops, topology.defaultEquivFocalMm) {
        val list = topology.quickMarks.take(4).ifEmpty { listOf(1.0f, 2.0f) }
        list.map { zoomMark ->
            val opticalStop = topology.stops.firstOrNull { abs(it.opticalZoom - zoomMark) < 0.08f }
            val mm = opticalStop?.equivFocalMm ?: (topology.defaultEquivFocalMm * zoomMark).roundToInt()
            Triple(zoomMark, mm, opticalStop)
        }
    }

    val minZ = (marks.firstOrNull()?.first ?: topology.minZoom).coerceAtLeast(0.4f)
    val maxZ = maxOf(topology.maxZoom, marks.lastOrNull()?.first ?: minZ)
    val activeIdx = remember(marks, currentZoom) {
        marks.withIndex().minByOrNull { abs(it.value.first - currentZoom) }?.index ?: 0
    }

    var widthPx by remember { mutableFloatStateOf(1f) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    var dragZoom by remember { mutableFloatStateOf(currentZoom) }
    val latestZoom by rememberUpdatedState(currentZoom)
    val latestOnDrag by rememberUpdatedState(onZoomDrag)
    val latestOnCommit by rememberUpdatedState(onZoomCommit)
    val latestExpand by rememberUpdatedState(onExpandVernier)
    val hPadPx = with(LocalDensity.current) { 10.dp.toPx() }

    RecessedGaugeWell(
        modifier = modifier
            .height(if (compact) 34.dp else 38.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(marks, minZ, maxZ, widthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        dragZoom = latestZoom
                        lastHapticBucket = -1
                        val usable = (widthPx - hPadPx * 2f).coerceAtLeast(1f)
                        val frac = ((startOffset.x - hPadPx) / usable).coerceIn(0f, 1f)
                        val z = OpticalZoomMapper.fractionToZoom(frac, minZ, maxZ)
                        dragZoom = z
                        latestExpand(false)
                        latestOnDrag(z)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usable = (widthPx - hPadPx * 2f).coerceAtLeast(1f)
                        val frac = ((change.position.x - hPadPx) / usable).coerceIn(0f, 1f)
                        val z = OpticalZoomMapper.fractionToZoom(frac, minZ, maxZ)
                        val bucket = (frac * 28f).roundToInt()
                        if (bucket != lastHapticBucket) {
                            lastHapticBucket = bucket
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        dragZoom = z
                        latestOnDrag(z)
                    },
                    onDragEnd = {
                        latestOnCommit(dragZoom)
                        latestExpand(false)
                    },
                    onDragCancel = {
                        latestOnCommit(dragZoom)
                        latestExpand(false)
                    },
                )
            }
            .semantics {
                contentDescription = "Focal length selector ${equivFocalMm}mm. Tap stop or hold and drag horizontally to zoom smoothly."
            },
        radius = 999.dp,
        borderColor = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(
                    horizontal = if (compact) 4.dp else 5.dp,
                    vertical = 3.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            marks.forEachIndexed { idx, (zoomMark, mm, opticalStop) ->
                val isAct = idx == activeIdx
                val displayedMm = if (isAct && abs(currentZoom - zoomMark) > 0.15f) {
                    "${equivFocalMm}mm"
                } else {
                    "${mm}mm"
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isAct) K1000WarmAmber else Color.Transparent)
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (opticalStop != null) onSelectOpticalStop(opticalStop) else latestOnCommit(zoomMark)
                        }
                        .padding(
                            horizontal = if (isAct) (if (compact) 7.dp else 10.dp) else (if (compact) 5.dp else 7.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = displayedMm,
                        color = if (isAct) K1000OnWarmAmber else K1000MutedInk,
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = if (isAct) FontWeight.SemiBold else FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Compact capture-format pill positioned to the left of the zoom selector.
 * Displays the active still format (`JPG`, `RAW`, or `R+J`) and opens a 3-choice popover.
 */
@Composable
fun K1000StillFormatButton(
    selectedFormat: StillCaptureFormat,
    isRawSupported: Boolean,
    onSelectFormat: (StillCaptureFormat) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    val effectiveFormat = if (isRawSupported) selectedFormat else StillCaptureFormat.JPEG
    val highlighted = expanded || effectiveFormat != StillCaptureFormat.JPEG
    val density = LocalDensity.current
    val popupOffsetY = with(density) { (-168).dp.roundToPx() }

    Box(modifier = modifier) {
        RecessedGaugeWell(
            modifier = Modifier
                .size(38.dp)
                .clickable(role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = !expanded
                }
                .semantics {
                    contentDescription = "Picture format ${effectiveFormat.label}. Tap to choose JPG, RAW, or RAW plus JPG."
                },
            radius = 999.dp,
            borderColor = Color.Transparent,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = effectiveFormat.shortLabel,
                    color = if (highlighted) K1000GoldenYellow else K1000EngravedWhite,
                    fontSize = 9.5.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(210.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xEB101215))
                        .border(1.dp, K1000Outline.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StillCaptureFormat.entries.forEach { format ->
                        val enabled = isRawSupported || format == StillCaptureFormat.JPEG
                        val selected = effectiveFormat == format
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (selected) K1000GoldenYellow.copy(alpha = 0.16f) else Color.Transparent,
                                )
                                .clickable(enabled = enabled, role = Role.Button) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectFormat(format)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = format.label,
                                    color = when {
                                        selected -> K1000GoldenYellow
                                        !enabled -> K1000MutedInk.copy(alpha = 0.45f)
                                        else -> K1000EngravedWhite
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (!enabled) "RAW sensor required" else format.subtitle,
                                    color = K1000MutedInk.copy(alpha = if (enabled) 0.85f else 0.45f),
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMono,
                                    maxLines = 1,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = LumilithIcons.Check,
                                    contentDescription = null,
                                    tint = K1000GoldenYellow,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact video-format button positioned on the left side of the zoom row in Video mode.
 * Displays `MP4` or `DNG` (CinemaDNG) and opens a 2-choice popover.
 */
@Composable
fun K1000VideoFormatButton(
    selectedMode: OutputMode,
    isRawSupported: Boolean,
    enabled: Boolean = true,
    onSelectMode: (OutputMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    val effectiveMode = if (isRawSupported) selectedMode else OutputMode.VIDEO
    val highlighted = expanded || effectiveMode == OutputMode.CINEMA_DNG
    val shortLabel = if (effectiveMode == OutputMode.CINEMA_DNG) "DNG" else "MP4"
    val density = LocalDensity.current
    val popupOffsetY = with(density) { (-124).dp.roundToPx() }
    val options = listOf(
        Triple(OutputMode.VIDEO, "MP4", "Encoded video file"),
        Triple(OutputMode.CINEMA_DNG, "CinemaDNG", "Uncompressed RAW frames"),
    )

    Box(modifier = modifier) {
        RecessedGaugeWell(
            modifier = Modifier
                .size(38.dp)
                .clickable(enabled = enabled, role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = !expanded
                }
                .semantics {
                    contentDescription = "Video format $shortLabel. Tap to choose MP4 or CinemaDNG."
                },
            radius = 999.dp,
            borderColor = Color.Transparent,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = shortLabel,
                    color = when {
                        !enabled -> K1000MutedInk.copy(alpha = 0.45f)
                        highlighted -> K1000GoldenYellow
                        else -> K1000EngravedWhite
                    },
                    fontSize = 9.5.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(214.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xEB101215))
                        .border(1.dp, K1000Outline.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEach { (mode, label, subtitle) ->
                        val choiceEnabled = isRawSupported || mode == OutputMode.VIDEO
                        val selected = effectiveMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (selected) K1000GoldenYellow.copy(alpha = 0.16f) else Color.Transparent,
                                )
                                .clickable(enabled = choiceEnabled, role = Role.Button) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectMode(mode)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = label,
                                    color = when {
                                        selected -> K1000GoldenYellow
                                        !choiceEnabled -> K1000MutedInk.copy(alpha = 0.45f)
                                        else -> K1000EngravedWhite
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (!choiceEnabled) "RAW sensor required" else subtitle,
                                    color = K1000MutedInk.copy(alpha = if (choiceEnabled) 0.85f else 0.45f),
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMono,
                                    maxLines = 1,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = LumilithIcons.Check,
                                    contentDescription = null,
                                    tint = K1000GoldenYellow,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Borderless front/rear camera switch button placed to the right of the zoom selector pill.
 */
@Composable
fun K1000CameraFacingButton(
    isFrontFacing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    disabledReason: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val tint = when {
        !enabled -> K1000MutedInk.copy(alpha = 0.35f)
        isFrontFacing -> K1000GoldenYellow
        else -> K1000EngravedWhite
    }
    RecessedGaugeWell(
        modifier = modifier
            .size(38.dp)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .semantics {
                contentDescription = when {
                    !enabled && disabledReason != null -> disabledReason
                    isFrontFacing -> "Front camera active. Tap to switch to rear camera."
                    else -> "Rear camera active. Tap to switch to front camera."
                }
            },
        radius = 999.dp,
        borderColor = Color.Transparent,
    ) {
        Icon(
            imageVector = if (isFrontFacing) LumilithIcons.SelfieCameraLine else LumilithIcons.RearCameraLine,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Bottom-Left Thumb-Arc Button (`w-20 h-20`, `rounded-md`, `bg-gunmetal`):
 * Realistic 35mm film canister dynamically dressed with the active stock's emulsion palette & ASA.
 */
/** Crisp 1px geometric line icon rendered for each GPU creative effect (replaces canister when active). */
@Composable
fun EffectLineIcon(
    effectKey: String,
    tint: Color = K1000EngravedWhite,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sw = 1.dp.toPx().coerceAtLeast(1f)
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (effectKey) {
            "fx_dither" -> {
                // Thin circular frame + sparse-to-dense stipple matrix dots
                drawCircle(
                    color = tint.copy(alpha = 0.88f),
                    radius = minOf(w, h) * 0.42f,
                    center = Offset(cx, cy),
                    style = Stroke(width = sw),
                )
                val grid = 5
                val span = minOf(w, h) * 0.56f
                val step = span / (grid - 1)
                val startX = cx - span / 2f
                val startY = cy - span / 2f
                for (r in 0 until grid) {
                    for (c in 0 until grid) {
                        val dx = (c - (grid - 1) / 2f)
                        val dy = (r - (grid - 1) / 2f)
                        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                        if (dist > 2.35f) continue
                        // Denser/brighter dots toward upper-left highlight like stipple shading
                        val lit = 1f - ((r + c).toFloat() / ((grid - 1) * 2f))
                        if (lit > 0.22f || (r + c) % 2 == 0) {
                            drawCircle(
                                color = tint.copy(alpha = (0.35f + lit * 0.65f).coerceIn(0f, 1f)),
                                radius = (sw * (0.65f + lit * 0.72f)),
                                center = Offset(startX + c * step, startY + r * step),
                            )
                        }
                    }
                }
            }
            "fx_ascii" -> {
                // Minimal 1px frame + crisp '#' glyph crossbars
                val pad = minOf(w, h) * 0.16f
                val rectSize = Size(w - pad * 2f, h - pad * 2f)
                drawRoundRect(
                    color = tint.copy(alpha = 0.55f),
                    topLeft = Offset(pad, pad),
                    size = rectSize,
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = sw),
                )
                val inner = minOf(w, h) * 0.24f
                val off = minOf(w, h) * 0.11f
                // Vertical strokes tilted slightly like '#'
                drawLine(tint, Offset(cx - off + 1.5.dp.toPx(), cy - inner), Offset(cx - off - 1.5.dp.toPx(), cy + inner), strokeWidth = sw)
                drawLine(tint, Offset(cx + off + 1.5.dp.toPx(), cy - inner), Offset(cx + off - 1.5.dp.toPx(), cy + inner), strokeWidth = sw)
                // Horizontal strokes
                drawLine(tint, Offset(cx - inner, cy - off), Offset(cx + inner, cy - off), strokeWidth = sw)
                drawLine(tint, Offset(cx - inner, cy + off), Offset(cx + inner, cy + off), strokeWidth = sw)
            }
            "fx_rutt_etra" -> {
                // Stacked analogue oscilloscope scanlines with smooth topographic peak deflection
                val padX = w * 0.12f
                val spanW = w - padX * 2f
                val rowCount = 5
                val startY = h * 0.30f
                val rowGap = (h * 0.50f) / (rowCount - 1)
                val segs = 18
                for (row in 0 until rowCount) {
                    val baseY = startY + row * rowGap
                    val rowWeight = 0.55f + 0.45f * (row.toFloat() / (rowCount - 1))
                    val path = Path()
                    for (i in 0..segs) {
                        val t = i.toFloat() / segs
                        val x = padX + t * spanW
                        val d0 = (t - 0.5f) / 0.22f
                        val d1 = (t - 0.27f) / 0.12f
                        val bell = kotlin.math.exp(-(d0 * d0))
                        val side = 0.35f * kotlin.math.exp(-(d1 * d1))
                        val y = baseY - (bell * 0.90f + side) * h * 0.17f * rowWeight
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = tint.copy(alpha = (0.45f + 0.55f * (row.toFloat() / (rowCount - 1))).coerceIn(0f, 1f)),
                        style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
            "fx_crt_pvm" -> {
                // Rounded broadcast CRT tube bezel with crisp horizontal scanlines
                val padX = w * 0.12f
                val padY = h * 0.18f
                val tubeW = w - padX * 2f
                val tubeH = h - padY * 2f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(padX, padY),
                    size = Size(tubeW, tubeH),
                    cornerRadius = CornerRadius(minOf(w, h) * 0.18f, minOf(w, h) * 0.18f),
                    style = Stroke(width = sw * 1.1f),
                )
                for (i in 1..4) {
                    val sy = padY + tubeH * (i / 5f)
                    drawLine(
                        color = tint.copy(alpha = if (i % 2 == 0) 0.85f else 0.45f),
                        start = Offset(padX + sw * 1.8f, sy),
                        end = Offset(padX + tubeW - sw * 1.8f, sy),
                        strokeWidth = sw * 0.8f,
                    )
                }
            }
            "fx_rgb_echo" -> {
                // Three offset chromatic rings depicting live time-echo motion trails
                val r = minOf(w, h) * 0.22f
                val dx = w * 0.13f
                drawCircle(
                    color = Color(0xFFFF4B3A).copy(alpha = 0.78f),
                    radius = r,
                    center = Offset(cx - dx, cy),
                    style = Stroke(width = sw * 1.05f),
                )
                drawCircle(
                    color = Color(0xFF39E58C).copy(alpha = 0.82f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = sw * 1.05f),
                )
                drawCircle(
                    color = Color(0xFF5AB8FF).copy(alpha = 0.90f),
                    radius = r,
                    center = Offset(cx + dx, cy),
                    style = Stroke(width = sw * 1.05f),
                )
            }
            "fx_silkscreen" -> {
                // Layered misregistered ink plates symbolizing 4-colour poster screenprint
                val s = minOf(w, h) * 0.46f
                val off = minOf(w, h) * 0.08f
                drawRect(
                    color = Color(0xFFC89B3C).copy(alpha = 0.90f),
                    topLeft = Offset(cx - s / 2f + off, cy - s / 2f - off),
                    size = Size(s, s),
                    style = Stroke(width = sw),
                )
                drawRect(
                    color = Color(0xFFD93626).copy(alpha = 0.90f),
                    topLeft = Offset(cx - s / 2f - off, cy - s / 2f + off),
                    size = Size(s, s),
                    style = Stroke(width = sw),
                )
                drawRect(
                    color = tint,
                    topLeft = Offset(cx - s / 2f, cy - s / 2f),
                    size = Size(s, s),
                    style = Stroke(width = sw * 1.1f),
                )
            }
            else -> {
                // Blob tracking: 1px open corner brackets + fine crosshair + center dot
                val left = w * 0.16f
                val right = w * 0.84f
                val top = h * 0.16f
                val bottom = h * 0.84f
                val arm = minOf(w, h) * 0.2f
                // TL
                drawLine(tint, Offset(left, top), Offset(left + arm, top), strokeWidth = sw)
                drawLine(tint, Offset(left, top), Offset(left, top + arm), strokeWidth = sw)
                // TR
                drawLine(tint, Offset(right, top), Offset(right - arm, top), strokeWidth = sw)
                drawLine(tint, Offset(right, top), Offset(right, top + arm), strokeWidth = sw)
                // BL
                drawLine(tint, Offset(left, bottom), Offset(left + arm, bottom), strokeWidth = sw)
                drawLine(tint, Offset(left, bottom), Offset(left, bottom - arm), strokeWidth = sw)
                // BR
                drawLine(tint, Offset(right, bottom), Offset(right - arm, bottom), strokeWidth = sw)
                drawLine(tint, Offset(right, bottom), Offset(right, bottom - arm), strokeWidth = sw)
                // Center crosshair
                val cArm = minOf(w, h) * 0.11f
                drawLine(tint.copy(alpha = 0.7f), Offset(cx - cArm, cy), Offset(cx + cArm, cy), strokeWidth = sw)
                drawLine(tint.copy(alpha = 0.7f), Offset(cx, cy - cArm), Offset(cx, cy + cArm), strokeWidth = sw)
                drawCircle(color = tint, radius = sw * 1.15f, center = Offset(cx, cy))
            }
        }
    }
}

/**
 * Compact recessed-glass `FILM | FX` quick-toggle pill seated directly above the
 * film canister / effect line-icon button for one-tap switching between the user's
 * last-used Film stock and last-used GPU Effect.
 */
@Composable
fun K1000FilmFxTogglePill(
    isEffectActive: Boolean,
    lastFilmName: String?,
    lastEffectName: String?,
    onSelectFilm: () -> Unit,
    onSelectFx: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val pillHeight = if (compact) 20.dp else 22.dp
    val fontSize = if (compact) 8.sp else 8.5.sp
    val hPad = if (compact) 7.dp else 8.dp
    val filmTargetDesc = if (lastFilmName.isNullOrBlank()) {
        "Switch to last-used film stock"
    } else {
        "Switch to $lastFilmName film stock"
    }
    val fxTargetDesc = if (lastEffectName.isNullOrBlank()) {
        "Switch to last-used effect"
    } else {
        "Switch to $lastEffectName effect"
    }

    RecessedGaugeWell(
        modifier = modifier.height(pillHeight),
        radius = 999.dp,
        borderColor = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (!isEffectActive) K1000WarmAmber else Color.Transparent)
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFilm()
                    }
                    .semantics {
                        contentDescription = if (!isEffectActive) {
                            "Film mode active"
                        } else {
                            filmTargetDesc
                        }
                    }
                    .padding(horizontal = hPad),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "FILM",
                    color = if (!isEffectActive) K1000OnWarmAmber else K1000MutedInk,
                    fontSize = fontSize,
                    fontFamily = JetBrainsMono,
                    fontWeight = if (!isEffectActive) FontWeight.SemiBold else FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isEffectActive) K1000WarmAmber else Color.Transparent)
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFx()
                    }
                    .semantics {
                        contentDescription = if (isEffectActive) {
                            "Effects mode active. Tap to toggle effect customizer."
                        } else {
                            fxTargetDesc
                        }
                    }
                    .padding(horizontal = hPad),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "FX",
                    color = if (isEffectActive) K1000OnWarmAmber else K1000MutedInk,
                    fontSize = fontSize,
                    fontFamily = JetBrainsMono,
                    fontWeight = if (isEffectActive) FontWeight.SemiBold else FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun K1000FilmCanisterButton(
    settings: CaptureSettings,
    activeStock: FilmStock?,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 76.dp,
    onCustomizeEffect: (() -> Unit)? = null,
    customizeExpanded: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val isFilm = settings.colorPipelineMode == ColorPipelineMode.FILM_STOCK && activeStock != null
    val isEffect = isFilm && activeStock!!.group.equals("EFFECTS", ignoreCase = true)
    if (isEffect) {
        val fxKey = activeStock!!.key
        val fxTint = when (fxKey) {
            "fx_dither" -> Color(settings.effectCustomization.ditherColor.hex)
            "fx_ascii" -> if (settings.effectCustomization.asciiColorMode.isMonochrome) {
                Color(settings.effectCustomization.asciiColorMode.hex)
            } else {
                K1000EngravedWhite
            }
            "fx_rutt_etra" -> if (settings.effectCustomization.ruttEtraColorMode == RuttEtraColorMode.MONOTONE) {
                Color(settings.effectCustomization.resolvedRuttEtraHex())
            } else {
                K1000EngravedWhite
            }
            "fx_crt_pvm" -> Color(0xFF5A9E8F)
            "fx_rgb_echo" -> Color(0xFF6CE5FF)
            "fx_silkscreen" -> Color(settings.effectCustomization.silkscreenMode.swatches[2])
            else -> K1000EngravedWhite
        }
        val fxShort = when (fxKey) {
            "fx_dither" -> "DITHER"
            "fx_ascii" -> "ASCII"
            "fx_rutt_etra" -> "RUTT"
            "fx_crt_pvm" -> "CRT PVM"
            "fx_rgb_echo" -> "RGB ECHO"
            "fx_silkscreen" -> "SCREEN"
            else -> "EFFECT"
        }
        Column(
            modifier = modifier.width(buttonSize),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .size((buttonSize - 24.dp).coerceAtLeast(38.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                    .semantics {
                        contentDescription = "Active effect $fxShort. Tap to switch effect or film stock."
                    },
                contentAlignment = Alignment.Center,
            ) {
                EffectLineIcon(
                    effectKey = fxKey,
                    tint = fxTint,
                    modifier = Modifier.size((buttonSize - 32.dp).coerceAtLeast(30.dp)),
                )
            }
            Text(
                text = fxShort,
                color = K1000MutedInk,
                fontSize = 8.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
            )
            if (onCustomizeEffect != null) {
                RecessedGaugeWell(
                    modifier = Modifier
                        .height(18.dp)
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCustomizeEffect()
                        }
                        .semantics {
                            contentDescription = if (customizeExpanded) "Close effect customizer" else "Customize $fxShort effect"
                        },
                    radius = 999.dp,
                    borderColor = if (customizeExpanded) K1000WarmAmber.copy(alpha = 0.85f) else Color.Transparent,
                ) {
                    Row(
                        modifier = Modifier
                            .background(if (customizeExpanded) K1000WarmAmber else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = LumilithIcons.Sliders,
                            contentDescription = null,
                            tint = if (customizeExpanded) K1000OnWarmAmber else K1000EngravedWhite,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }
        }
        return
    }
    val canisterBg = if (isFilm) parseHexColor(activeStock!!.badge.bgHex, K1000WarmAmber) else K1000SurfaceContainerHigh
    val canisterBand = if (isFilm) parseHexColor(activeStock!!.badge.bandHex, K1000Obsidian) else K1000Obsidian
    val canisterAccent = if (isFilm) parseHexColor(activeStock!!.badge.accentHex, K1000SafelightRed) else LiveGreen
    val canisterFg = contrastForegroundFor(canisterBg)
    val brandShort = if (isFilm) {
        activeStock!!.brand.uppercase(Locale.US).take(7)
    } else {
        "LUMILITH"
    }
    val stockShort = if (isFilm) {
        activeStock!!.name.uppercase(Locale.US)
            .replace("CINESTILL ", "")
            .replace("FUJICHROME ", "")
            .replace("KODAK ", "")
            .replace("ILFORD ", "")
            .replace("AEROCHROME III", "AERO III")
            .take(8)
    } else {
        settings.logProfile.name.take(6)
    }
    val asaText = if (isFilm) "${activeStock!!.boxIso}" else "LOG"
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Switch 35mm film stock, current $stockShort ISO $asaText"
            }
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Floating borderless film canister without background well
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                // Sprocketed 35mm leader tongue peeking out on the left
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
                        .background(Color(0xFF3E2B1E))
                        .border(0.6.dp, Color(0xFF5D4331), RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val hole = 2.dp.toPx()
                        drawRect(K1000Obsidian, Offset(2.dp.toPx(), 3.dp.toPx()), Size(hole, hole))
                        drawRect(K1000Obsidian, Offset(2.dp.toPx(), size.height - 5.dp.toPx()), Size(hole, hole))
                        drawRect(K1000Obsidian, Offset(6.dp.toPx(), 3.dp.toPx()), Size(hole, hole))
                        drawRect(K1000Obsidian, Offset(6.dp.toPx(), size.height - 5.dp.toPx()), Size(hole, hole))
                    }
                }

                // 3D cylindrical 35mm cartridge body
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Protruding top spool spindle
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 5.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2B2F36), Color(0xFF6B727D), Color(0xFF1F2228)),
                                ),
                            ),
                    )
                    // Top metallic black crimped cap
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 4.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF16181C), Color(0xFF474D57), Color(0xFF121418)),
                                ),
                            ),
                    )
                    // Main wrapped emulsion cylinder
                    Box(
                        modifier = Modifier
                            .size(width = 42.dp, height = 44.dp)
                            .background(canisterBg),
                    ) {
                        // Top color band & accent stripe
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.fillMaxWidth().height(7.dp).background(canisterBand))
                            Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(canisterAccent))
                            Spacer(modifier = Modifier.weight(1f))
                            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(canisterBand.copy(alpha = 0.85f)))
                        }
                        // Cylindrical specular highlight & shadow overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.00f to Color.Black.copy(alpha = 0.34f),
                                        0.26f to Color.White.copy(alpha = 0.24f),
                                        0.52f to Color.Transparent,
                                        1.00f to Color.Black.copy(alpha = 0.42f),
                                    ),
                                ),
                        )
                        // Printed cassette label
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 2.dp, vertical = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = brandShort,
                                color = contrastForegroundFor(canisterBand),
                                fontSize = 5.5.sp,
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stockShort,
                                    color = canisterFg,
                                    fontSize = 8.sp,
                                    fontFamily = BarlowCondensed,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                )
                                Text(
                                    text = asaText,
                                    color = canisterFg,
                                    fontSize = 10.sp,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                    // Bottom metallic crimped cap
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 4.dp)
                            .clip(RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF16181C), Color(0xFF474D57), Color(0xFF121418)),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Center Thumb-Arc Button (`w-20 h-20`):
 * Simple Round Brushed Chrome Shutter Release matching Stitch `.shutter-chrome-outer` + `.shutter-chrome-cap`
 * with conic metallic sheen, radial satin-chrome plunger cap, dark threaded cable-release pinhole,
 * and `ring-2 ring-safelight-red` active recording state in Video mode.
 */
@Composable
fun K1000ChromeShutterButton(
    isCine: Boolean,
    isRecording: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 80.dp,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val outerScale by animateFloatAsState(
        targetValue = if (pressed || busy) 0.94f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "k1000ShutterScale",
    )
    val capScale by animateFloatAsState(
        targetValue = if (pressed || busy) 0.92f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "k1000ShutterCapScale",
    )
    val ringColor by animateColorAsState(
        targetValue = if (isCine && isRecording) K1000SafelightRed else K1000SecondaryChrome.copy(alpha = 0.72f),
        animationSpec = tween(160),
        label = "k1000ShutterRing",
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .scale(outerScale)
            .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .semantics {
                contentDescription = if (isCine) {
                    if (isRecording) "Stop Video Recording" else "Start Video Recording"
                } else {
                    "Capture 35mm frame"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rOuter = size.minDimension * 0.49f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)

            // .shutter-chrome-outer conic metallic chrome collar
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color(0xFF7B818A),
                    0.15f to Color(0xFFD8DCE2),
                    0.33f to Color(0xFF8E959F),
                    0.56f to Color(0xFFE6E9EE),
                    0.78f to Color(0xFF747A82),
                    0.92f to Color(0xFFCFD4DB),
                    1.00f to Color(0xFF7B818A),
                    center = center,
                ),
                radius = rOuter,
                center = center,
            )
            // Outer rim highlight or Safelight Red recording ring
            drawCircle(
                color = ringColor,
                radius = rOuter - 1.dp.toPx(),
                center = center,
                style = Stroke(width = if (isCine && isRecording) 2.5.dp.toPx() else 1.2.dp.toPx()),
            )
            // Recessed groove around inner plunger
            val rCap = rOuter * 0.77f * capScale
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = rCap + 1.5.dp.toPx(),
                center = center,
            )

            if (isCine && isRecording) {
                // Active recording stop square inside dark chrome well
                drawCircle(color = K1000Obsidian, radius = rCap, center = center)
                val sq = rCap * 0.78f
                drawRoundRect(
                    color = K1000SafelightRed,
                    topLeft = Offset(center.x - sq * 0.5f, center.y - sq * 0.5f),
                    size = Size(sq, sq),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            } else {
                // .shutter-chrome-cap radial satin-chrome plunger cap
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to Color(0xFFF4F6F8),
                        0.42f to Color(0xFFCFD4DC),
                        0.82f to Color(0xFF9AA1AB),
                        1.00f to Color(0xFF767C85),
                        center = Offset(center.x - rCap * 0.24f, center.y - rCap * 0.36f),
                        radius = rCap * 1.45f,
                    ),
                    radius = rCap,
                    center = center,
                )
                drawCircle(
                    color = K1000Outline.copy(alpha = 0.65f),
                    radius = rCap,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
                // Center threaded cable-release pinhole (or Safelight Red tally dot in VIDEO standby)
                val pinR = if (isCine) rCap * 0.24f else rCap * 0.16f
                drawCircle(
                    color = if (isCine) K1000SafelightRed else K1000Obsidian.copy(alpha = 0.82f),
                    radius = pinR,
                    center = center,
                )
                drawCircle(
                    color = K1000Outline.copy(alpha = 0.55f),
                    radius = pinR,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }
        }
    }
}

/**
 * Bottom-Right Thumb-Arc Button (`w-20 h-20`):
 * 3D Stacked Last 3 Frames Gallery Button matching Stitch Universal Gallery Muscle Memory
 * (`-2` back frame +8°, `-1` middle frame +4°, front latest frame -2°).
 */
@Composable
fun K1000StackedGalleryButton(
    thumbs: List<Bitmap?>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 76.dp,
) {
    val frameSize = buttonSize * 0.72f
    val backBmp = thumbs.getOrNull(2) ?: thumbs.getOrNull(1) ?: thumbs.getOrNull(0)
    val midBmp = thumbs.getOrNull(1) ?: thumbs.getOrNull(0)
    val frontBmp = thumbs.getOrNull(0)

    Box(
        modifier = modifier
            .size(buttonSize)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Open Darkroom Contact Sheet" },
        contentAlignment = Alignment.Center,
    ) {
        // Back Frame (-2)
        StackedFrameCard(
            bitmap = backBmp,
            borderColor = K1000OutlineSubtle,
            frameSize = frameSize,
            modifier = Modifier
                .graphicsLayer {
                    translationX = 7.dp.toPx()
                    translationY = (-7).dp.toPx()
                    rotationZ = 8f
                    rotationY = -12f
                    cameraDistance = 12f * density
                }
                .alpha(0.60f),
        )
        // Middle Frame (-1)
        StackedFrameCard(
            bitmap = midBmp,
            borderColor = K1000Outline,
            frameSize = frameSize,
            modifier = Modifier
                .graphicsLayer {
                    translationX = 3.dp.toPx()
                    translationY = (-3).dp.toPx()
                    rotationZ = 4f
                    rotationY = -7f
                    cameraDistance = 12f * density
                }
                .alpha(0.85f),
        )
        // Front Frame (Latest)
        StackedFrameCard(
            bitmap = frontBmp,
            borderColor = K1000EngravedWhite.copy(alpha = 0.55f),
            frameSize = frameSize,
            showPlaceholderIcon = frontBmp == null,
            modifier = Modifier.graphicsLayer {
                translationX = (-3).dp.toPx()
                translationY = 3.dp.toPx()
                rotationZ = -2f
                rotationY = -3f
                cameraDistance = 12f * density
            },
        )
    }
}

@Composable
private fun StackedFrameCard(
    bitmap: Bitmap?,
    borderColor: Color,
    frameSize: Dp,
    modifier: Modifier = Modifier,
    showPlaceholderIcon: Boolean = false,
) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = modifier
            .size(frameSize)
            .shadow(elevation = 4.dp, shape = shape, clip = false)
            .clip(shape)
            .background(K1000Obsidian)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (showPlaceholderIcon) {
            Icon(
                imageVector = LumilithIcons.GalleryGrid,
                contentDescription = null,
                tint = K1000MutedInk,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(K1000SurfaceContainer),
            )
        }
    }
}

/**
 * Bottom-Centered Photo / Video Mode Toggle Pill (`recessed-glass`, rounded-full):
 * PHOTO highlights in Warm Amber (`#F5A623`); VIDEO highlights in Safelight Red (`#D9381E`).
 */
enum class ProDialTarget {
    NONE,
    ISO,
    APERTURE,
    SHUTTER,
    FOCUS,
}

private val STANDARD_ISO_STOPS = listOf(
    50, 64, 80, 100, 125, 160, 200, 250, 320, 400, 500, 640,
    800, 1000, 1250, 1600, 2000, 2500, 3200, 4000, 5000, 6400, 12800,
)

private val STANDARD_SHUTTER_STOPS_NS: List<Pair<Long, String>> = listOf(
    125_000L to "1/8000",
    250_000L to "1/4000",
    500_000L to "1/2000",
    1_000_000L to "1/1000",
    2_000_000L to "1/500",
    4_000_000L to "1/250",
    8_000_000L to "1/125",
    16_666_667L to "1/60",
    33_333_333L to "1/30",
    66_666_667L to "1/15",
    125_000_000L to "1/8",
    250_000_000L to "1/4",
    500_000_000L to "1/2",
    1_000_000_000L to "1s",
    2_000_000_000L to "2s",
)

@Composable
fun K1000CaptureModePill(
    captureMode: CaptureMode,
    isRecording: Boolean,
    onSelect: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    proModeEnabled: Boolean = false,
    onTogglePro: (() -> Unit)? = null,
) {
    val isVideo = captureMode == CaptureMode.VIDEO
    val haptics = LocalHapticFeedback.current
    RecessedGaugeWell(
        modifier = modifier.height(if (compact) 34.dp else 38.dp),
        radius = 999.dp,
        borderColor = if (proModeEnabled) K1000WarmAmber.copy(alpha = 0.72f) else Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (!isVideo) K1000WarmAmber else Color.Transparent)
                    .clickable(enabled = !isRecording, role = Role.Tab) { onSelect(CaptureMode.PHOTO) }
                    .padding(horizontal = if (compact) 6.dp else 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (compact) "P" else "PHOTO",
                    color = if (!isVideo) K1000OnWarmAmber else K1000MutedInk,
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isVideo) K1000SafelightRed else Color.Transparent)
                    .clickable(enabled = !isRecording, role = Role.Tab) { onSelect(CaptureMode.VIDEO) }
                    .padding(horizontal = if (compact) 6.dp else 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (compact) "V" else "VIDEO",
                    color = if (isVideo) Color.White else K1000MutedInk,
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                )
            }
            if (onTogglePro != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (proModeEnabled) Color(0xFF2D281D) else Color.Transparent)
                        .border(
                            width = if (proModeEnabled) 1.dp else 0.dp,
                            color = if (proModeEnabled) K1000GoldenYellow else Color.Transparent,
                            shape = RoundedCornerShape(999.dp),
                        )
                        .clickable(enabled = !isRecording, role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePro()
                        }
                        .padding(horizontal = if (compact) 7.dp else 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "PRO",
                        color = if (proModeEnabled) K1000GoldenYellow else K1000MutedInk,
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    )
                }
            }
        }
    }
}

/**
 * Circular Photo/Video quick toggle that replaces the front/rear camera toggle on the right end
 * of the zoom row while rear-camera-only Pro mode is active.
 */
@Composable
fun K1000ProQuickModeButton(
    isCine: Boolean,
    enabled: Boolean,
    onToggleCaptureMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val accent = if (isCine) K1000SafelightRed else K1000GoldenYellow
    RecessedGaugeWell(
        modifier = modifier
            .size(38.dp)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleCaptureMode()
            }
            .semantics {
                contentDescription = if (isCine) {
                    "Pro Video active. Tap to switch to Pro Photo."
                } else {
                    "Pro Photo active. Tap to switch to Pro Video."
                }
            },
        radius = 999.dp,
        borderColor = accent.copy(alpha = 0.8f),
    ) {
        Icon(
            imageVector = if (isCine) LumilithIcons.CineCamera else LumilithIcons.StillCamera,
            contentDescription = null,
            tint = if (enabled) accent else K1000MutedInk.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Rear-camera Pro mode manual controls strip positioned between the zoom toggles and telemetry strip:
 * compact ISO, F-stop (interactive on variable-aperture lenses, read-only badge on fixed lenses),
 * Shutter Speed, and AF/MF chips with a tap-to-expand horizontal dial directly above the row.
 */
@Composable
fun K1000ProManualStrip(
    settings: CaptureSettings,
    activeSensor: SensorInfo?,
    liveExposure: LiveExposureReadout,
    activeDial: ProDialTarget,
    onSelectDial: (ProDialTarget) -> Unit,
    onSetIso: (Int?, Boolean) -> Unit,
    onSetShutter: (Long?, Boolean) -> Unit,
    onSetAperture: (Float?, Boolean) -> Unit,
    onSetFocusDiopters: (Float?, Boolean) -> Unit,
    onFixedApertureInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val isCine = settings.captureMode == CaptureMode.VIDEO
    val manualOk = activeSensor?.hasManualSensor == true
    val apertures = activeSensor?.availableApertures.orEmpty()
    val hasVariableAperture = apertures.size > 1
    val isAf = settings.focusDiopters < 0f
    val maxFocusD = (activeSensor?.minFocusDiopters ?: 0f).coerceAtLeast(0f)
    val canManualFocus = maxFocusD > 0.05f

    val isoDisplay = if (settings.exposure.auto) {
        if (liveExposure.iso > 0) "A ${liveExposure.iso}" else "AUTO"
    } else {
        "${settings.exposure.iso}"
    }
    val effectiveShutterNs = when {
        !settings.exposure.auto -> settings.exposure.effectiveShutterNs(settings.fps)
        liveExposure.shutterNs > 0L -> liveExposure.shutterNs
        else -> settings.exposure.effectiveShutterNs(settings.fps)
    }
    val shutterDisplay = formatShutterSpeed(effectiveShutterNs).removeSuffix("s")
    val activeAperture = when {
        settings.exposure.aperture > 0f -> settings.exposure.aperture
        activeSensor?.aperture != null && activeSensor.aperture > 0.4f -> activeSensor.aperture
        else -> 0f
    }
    val apertureDisplay = if (activeAperture > 0.4f) {
        String.format(Locale.US, "f/%.1f", activeAperture)
    } else {
        "f/—"
    }
    val focusDisplay = if (isAf) {
        "AF"
    } else if (settings.focusDiopters <= 0.02f) {
        "MF ∞"
    } else {
        String.format(Locale.US, "MF %.1fD", settings.focusDiopters)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Expandable horizontal dial ruler styled identically to K1000PrimeLensPill
        androidx.compose.animation.AnimatedVisibility(
            visible = activeDial != ProDialTarget.NONE,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120)) +
                androidx.compose.animation.expandVertically(expandFrom = Alignment.Bottom),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)) +
                androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            RecessedGaugeWell(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                radius = 999.dp,
                borderColor = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (activeDial) {
                        ProDialTarget.ISO -> {
                            val minIso = activeSensor?.isoMin ?: 50
                            val maxIso = activeSensor?.isoMax ?: 6400
                            val isoStops = remember(minIso, maxIso) {
                                STANDARD_ISO_STOPS.filter { it in minIso..maxIso }
                                    .ifEmpty { listOf(minIso, maxIso).distinct() }
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item {
                                    ProDialStopChip(
                                        label = "AUTO",
                                        selected = settings.exposure.auto,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetIso(null, true)
                                        },
                                    )
                                }
                                items(isoStops) { stop ->
                                    val selected = !settings.exposure.auto &&
                                        kotlin.math.abs(settings.exposure.iso - stop) <= (stop * 0.12f).coerceAtLeast(10f)
                                    ProDialStopChip(
                                        label = stop.toString(),
                                        selected = selected,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetIso(stop, true)
                                        },
                                    )
                                }
                            }
                        }

                        ProDialTarget.APERTURE -> {
                            val dialStops = if (hasVariableAperture) {
                                apertures
                            } else {
                                com.lumilith.camera.MainViewModel.VIRTUAL_APERTURE_STOPS
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item {
                                    ProDialStopChip(
                                        label = if (hasVariableAperture) "AUTO" else "NATIVE",
                                        selected = settings.exposure.aperture <= 0f,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetAperture(null, true)
                                        },
                                    )
                                }
                                items(dialStops) { stop ->
                                    val selected = settings.exposure.aperture > 0f &&
                                        kotlin.math.abs(settings.exposure.aperture - stop) < 0.05f
                                    ProDialStopChip(
                                        label = String.format(Locale.US, "f/%.1f", stop),
                                        selected = selected,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetAperture(stop, true)
                                        },
                                    )
                                }
                            }
                        }

                        ProDialTarget.SHUTTER -> {
                            val minExp = activeSensor?.exposureMinNs ?: 100_000L
                            val maxExp = if (isCine) {
                                minOf(activeSensor?.exposureMaxNs ?: 100_000_000L, (1_000_000_000L / settings.fps) - 200_000L)
                            } else {
                                minOf(activeSensor?.exposureMaxNs ?: 2_000_000_000L, 2_000_000_000L)
                            }.coerceAtLeast(minExp)
                            val shutterStops = remember(minExp, maxExp) {
                                STANDARD_SHUTTER_STOPS_NS.filter { it.first in minExp..maxExp }
                                    .ifEmpty { listOf(minExp to formatShutterSpeed(minExp).removeSuffix("s")) }
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item {
                                    ProDialStopChip(
                                        label = "AUTO",
                                        selected = settings.exposure.auto,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetShutter(null, true)
                                        },
                                    )
                                }
                                items(shutterStops) { (ns, label) ->
                                    val selected = !settings.exposure.auto &&
                                        kotlin.math.abs(effectiveShutterNs - ns) <= (ns * 0.22f)
                                    ProDialStopChip(
                                        label = label,
                                        selected = selected,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetShutter(ns, true)
                                        },
                                    )
                                }
                            }
                        }

                        ProDialTarget.FOCUS -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ProDialStopChip(
                                    label = "AF",
                                    selected = isAf,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetFocusDiopters(null, true)
                                    },
                                )
                                Text(
                                    text = "∞",
                                    color = K1000MutedInk,
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMono,
                                )
                                androidx.compose.material3.Slider(
                                    value = settings.focusDiopters.coerceIn(0f, maxFocusD.coerceAtLeast(0.5f)),
                                    onValueChange = { d -> onSetFocusDiopters(d, false) },
                                    onValueChangeFinished = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetFocusDiopters(settings.focusDiopters.coerceAtLeast(0f), true)
                                    },
                                    valueRange = 0f..maxFocusD.coerceAtLeast(0.5f),
                                    enabled = canManualFocus,
                                    colors = androidx.compose.material3.SliderDefaults.colors(
                                        thumbColor = K1000WarmAmber,
                                        activeTrackColor = K1000WarmAmber,
                                        inactiveTrackColor = Color(0xFF343842),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp),
                                )
                                Text(
                                    text = "MAC",
                                    color = K1000MutedInk,
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        ProDialTarget.NONE -> Unit
                    }
                }
            }
        }

        // Compact Pro parameter chip strip matching K1000PrimeLensPill recessed-glass capsule
        RecessedGaugeWell(
            modifier = Modifier.height(38.dp),
            radius = 999.dp,
            borderColor = Color.Transparent,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProParamChip(
                    label = "ISO",
                    value = isoDisplay,
                    selected = activeDial == ProDialTarget.ISO,
                    manualActive = !settings.exposure.auto,
                    enabled = manualOk,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDial(if (activeDial == ProDialTarget.ISO) ProDialTarget.NONE else ProDialTarget.ISO)
                    },
                )
                ProParamChip(
                    label = if (hasVariableAperture) "F" else "vF",
                    value = apertureDisplay,
                    selected = activeDial == ProDialTarget.APERTURE,
                    manualActive = settings.exposure.aperture > 0f,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDial(
                            if (activeDial == ProDialTarget.APERTURE) ProDialTarget.NONE else ProDialTarget.APERTURE,
                        )
                        if (!hasVariableAperture && activeDial != ProDialTarget.APERTURE) {
                            onFixedApertureInfo()
                        }
                    },
                )
                ProParamChip(
                    label = "S",
                    value = shutterDisplay,
                    selected = activeDial == ProDialTarget.SHUTTER,
                    manualActive = !settings.exposure.auto,
                    enabled = manualOk,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDial(if (activeDial == ProDialTarget.SHUTTER) ProDialTarget.NONE else ProDialTarget.SHUTTER)
                    },
                )
                ProParamChip(
                    label = if (isAf) "AF" else "MF",
                    value = if (isAf) "AUTO" else focusDisplay.removePrefix("MF "),
                    selected = activeDial == ProDialTarget.FOCUS,
                    manualActive = !isAf,
                    enabled = canManualFocus,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isAf) {
                            onSetFocusDiopters(0.5f.coerceAtMost(maxFocusD), true)
                            onSelectDial(ProDialTarget.FOCUS)
                        } else if (activeDial == ProDialTarget.FOCUS) {
                            onSetFocusDiopters(null, true)
                            onSelectDial(ProDialTarget.NONE)
                        } else {
                            onSelectDial(ProDialTarget.FOCUS)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ProParamChip(
    label: String,
    value: String,
    selected: Boolean,
    manualActive: Boolean,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        selected -> K1000WarmAmber
        manualActive -> K1000WarmAmber.copy(alpha = 0.22f)
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> K1000MutedInk.copy(alpha = 0.42f)
        selected -> K1000OnWarmAmber
        manualActive -> K1000WarmAmber
        readOnly -> K1000MutedInk.copy(alpha = 0.78f)
        else -> K1000MutedInk
    }
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            color = fg.copy(alpha = if (selected) 0.85f else 0.75f),
            fontSize = 8.5.sp,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = value,
            color = fg,
            fontSize = 10.sp,
            fontFamily = JetBrainsMono,
            fontWeight = if (selected || manualActive) FontWeight.SemiBold else FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun ProDialStopChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) K1000WarmAmber else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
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

/**
 * Inline recessed-glass Effect Customizer panel matching the zoom toggle capsule language.
 * Exposes monochrome color presets, dot pitch & contrast for Stipple Dither, cell scale for ASCII,
 * and sensitivity threshold for Blob Tracking.
 */
/**
 * Non-modal translucent Effects bottom sheet anchored cleanly to the bottom edge.
 * Leaves the upper viewfinder completely clear, bright, and tappable while tuning
 * Monotone/Color mode, custom hue swatches, Negative toggle, and effect parameters.
 */
@Composable
fun K1000EffectBottomSheet(
    effectKey: String,
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val isNegativeActive = when (effectKey) {
        "fx_dither" -> customization.ditherInvert
        "fx_ascii" -> customization.asciiInvert
        "fx_rutt_etra" -> customization.ruttEtraInvert
        else -> false
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(sheetShape)
                .background(Color(0xDC0E1014))
                .border(1.dp, Color(0xFF2B3038), sheetShape)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                )
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // Grab handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF474E59)),
            )

            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (effectKey) {
                            "fx_dither" -> "STIPPLE DITHER"
                            "fx_ascii" -> "ASCII ART"
                            "fx_rutt_etra" -> "RUTT-ETRA"
                            "fx_crt_pvm" -> "CRT PVM"
                            "fx_rgb_echo" -> "RGB ECHO"
                            "fx_silkscreen" -> "SILKSCREEN"
                            else -> "EFFECT"
                        },
                        color = K1000EngravedWhite,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                    )
                    if (isNegativeActive) {
                        Text(
                            text = "NEG",
                            color = Color(0xFF0D0D0D),
                            fontSize = 8.5.sp,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(K1000WarmAmber)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF1D2127))
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClose()
                        }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "DONE",
                        color = K1000WarmAmber,
                        fontSize = 9.5.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            when (effectKey) {
                "fx_dither" -> DitherControlTray(customization = customization, onUpdate = onUpdate)
                "fx_ascii" -> AsciiControlTray(customization = customization, onUpdate = onUpdate)
                "fx_rutt_etra" -> RuttEtraControlTray(customization = customization, onUpdate = onUpdate)
                "fx_crt_pvm" -> CrtPvmControlTray(customization = customization, onUpdate = onUpdate)
                "fx_rgb_echo" -> RgbEchoControlTray(customization = customization, onUpdate = onUpdate)
                "fx_silkscreen" -> SilkscreenControlTray(customization = customization, onUpdate = onUpdate)
                else -> {
                    EffectTuneSliderRow(
                        label = "AMOUNT",
                        valueText = "${(customization.secondaryParam * 100f).roundToInt()}%",
                        value = customization.secondaryParam,
                        range = 0f..1f,
                        onChange = { v -> onUpdate { it.copy(secondaryParam = v) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun DitherControlTray(
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
) {
    val activeHex = customization.resolvedDitherHex()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EffectModeAndNegativeRow(
            colorMode = customization.ditherColorMode,
            isNegative = customization.ditherInvert,
            onColorModeChange = { mode -> onUpdate { it.copy(ditherColorMode = mode) } },
            onToggleNegative = { onUpdate { it.copy(ditherInvert = !it.ditherInvert) } },
        )

        AnimatedVisibility(
            visible = customization.ditherColorMode == RuttEtraColorMode.MONOTONE,
            enter = expandVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeIn(tween(150)),
            exit = shrinkVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeOut(tween(120)),
        ) {
            EffectColorPickerWell(
                swatches = DitherColorPreset.entries.map { Triple(it.label, it.hex, !customization.ditherUseCustomColor && customization.ditherColor == it) },
                useCustom = customization.ditherUseCustomColor,
                customHue = customization.ditherCustomHue,
                onSelectSwatchIndex = { idx ->
                    val preset = DitherColorPreset.entries[idx]
                    onUpdate { it.copy(ditherColor = preset, ditherUseCustomColor = false) }
                },
                onSelectCustom = {
                    onUpdate { it.copy(ditherUseCustomColor = true) }
                },
                onHueChange = { newHue ->
                    onUpdate { it.copy(ditherCustomHue = newHue, ditherUseCustomColor = true) }
                },
                activeHex = activeHex,
            )
        }

        EffectTuneSliderRow(
            label = "DOT",
            valueText = String.format(Locale.US, "%.1fx", customization.ditherDotScale),
            value = customization.ditherDotScale,
            range = 0.6f..2.5f,
            onChange = { v -> onUpdate { it.copy(ditherDotScale = v) } },
        )
        EffectTuneSliderRow(
            label = "CONTRAST",
            valueText = "${(customization.ditherContrast * 100f).roundToInt()}%",
            value = customization.ditherContrast,
            range = 0f..1f,
            onChange = { v -> onUpdate { it.copy(ditherContrast = v) } },
        )
    }
}

@Composable
private fun AsciiControlTray(
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isColor = !customization.asciiUseCustomColor && !customization.asciiColorMode.isMonochrome
    val monoPresets = remember { AsciiColorMode.entries.filter { it.isMonochrome } }
    val activeMode = if (isColor) RuttEtraColorMode.COLOR else RuttEtraColorMode.MONOTONE
    val activeHex = customization.resolvedAsciiHex()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EffectModeAndNegativeRow(
            colorMode = activeMode,
            isNegative = customization.asciiInvert,
            onColorModeChange = { mode ->
                onUpdate {
                    if (mode == RuttEtraColorMode.COLOR) {
                        it.copy(asciiColorMode = AsciiColorMode.COLOR, asciiUseCustomColor = false)
                    } else {
                        val nextMono = if (it.asciiColorMode.isMonochrome) it.asciiColorMode else AsciiColorMode.AMBER
                        it.copy(asciiColorMode = nextMono)
                    }
                }
            },
            onToggleNegative = { onUpdate { it.copy(asciiInvert = !it.asciiInvert) } },
        )

        AnimatedVisibility(
            visible = activeMode == RuttEtraColorMode.MONOTONE,
            enter = expandVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeIn(tween(150)),
            exit = shrinkVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeOut(tween(120)),
        ) {
            EffectColorPickerWell(
                swatches = monoPresets.map { Triple(it.label, it.hex, !customization.asciiUseCustomColor && customization.asciiColorMode == it) },
                useCustom = customization.asciiUseCustomColor,
                customHue = customization.asciiCustomHue,
                onSelectSwatchIndex = { idx ->
                    val preset = monoPresets[idx]
                    onUpdate { it.copy(asciiColorMode = preset, asciiUseCustomColor = false) }
                },
                onSelectCustom = {
                    onUpdate { it.copy(asciiUseCustomColor = true) }
                },
                onHueChange = { newHue ->
                    onUpdate { it.copy(asciiCustomHue = newHue, asciiUseCustomColor = true) }
                },
                activeHex = activeHex,
            )
        }

        // Glyph set toggle (SYMBOLS | BINARY)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0D0D0D))
                .border(1.dp, Color(0xFF262626), RoundedCornerShape(8.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AsciiGlyphMode.entries.forEach { mode ->
                val active = customization.asciiGlyphMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) Color(0xFF2B2F36) else Color.Transparent)
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdate { it.copy(asciiGlyphMode = mode) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        color = if (active) K1000EngravedWhite else K1000MutedInk,
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        EffectTuneSliderRow(
            label = "GLYPH",
            valueText = "${(customization.secondaryParam * 100f).roundToInt()}%",
            value = customization.secondaryParam,
            range = 0f..1f,
            onChange = { v -> onUpdate { it.copy(secondaryParam = v) } },
        )
    }
}

@Composable
private fun RuttEtraControlTray(
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
) {
    val view = LocalView.current
    var lastReliefPct by remember { mutableIntStateOf((customization.ruttEtraRelief * 100f).roundToInt()) }
    var lastLineCount by remember { mutableIntStateOf(customization.ruttEtraLineCount) }
    val presetEntries = remember { RuttEtraPhosphor.entries.filter { it != RuttEtraPhosphor.CUSTOM } }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EffectModeAndNegativeRow(
            colorMode = customization.ruttEtraColorMode,
            isNegative = customization.ruttEtraInvert,
            onColorModeChange = { mode -> onUpdate { it.copy(ruttEtraColorMode = mode) } },
            onToggleNegative = { onUpdate { it.copy(ruttEtraInvert = !it.ruttEtraInvert) } },
        )

        AnimatedVisibility(
            visible = customization.ruttEtraColorMode == RuttEtraColorMode.MONOTONE,
            enter = expandVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeIn(tween(150)),
            exit = shrinkVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeOut(tween(120)),
        ) {
            EffectColorPickerWell(
                swatches = presetEntries.map { Triple(it.label, it.hex, customization.ruttEtraPhosphor == it) },
                useCustom = customization.ruttEtraPhosphor == RuttEtraPhosphor.CUSTOM,
                customHue = customization.ruttEtraCustomHue,
                onSelectSwatchIndex = { idx ->
                    onUpdate { it.copy(ruttEtraPhosphor = presetEntries[idx]) }
                },
                onSelectCustom = {
                    onUpdate { it.copy(ruttEtraPhosphor = RuttEtraPhosphor.CUSTOM) }
                },
                onHueChange = { newHue ->
                    onUpdate { it.copy(ruttEtraCustomHue = newHue, ruttEtraPhosphor = RuttEtraPhosphor.CUSTOM) }
                },
                activeHex = customization.resolvedRuttEtraHex(),
            )
        }

        EffectTuneSliderRow(
            label = "RELIEF",
            valueText = "${(customization.ruttEtraRelief * 100f).roundToInt()}%",
            value = customization.ruttEtraRelief,
            range = 0f..1f,
            onChange = { v ->
                val clamped = v.coerceIn(0f, 1f)
                val pct = (clamped * 100f).roundToInt()
                if (pct != lastReliefPct && pct % 2 == 0) {
                    lastReliefPct = pct
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                onUpdate { it.copy(ruttEtraRelief = clamped) }
            },
        )

        EffectTuneSliderRow(
            label = "LINES",
            valueText = "${customization.ruttEtraLineCount}",
            value = customization.ruttEtraLineCount.toFloat(),
            range = 64f..160f,
            onChange = { v ->
                val count = v.roundToInt().coerceIn(64, 160)
                if (count != lastLineCount) {
                    lastLineCount = count
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                onUpdate { it.copy(ruttEtraLineCount = count) }
            },
        )
    }
}

@Composable
private fun DetentSegmentedRail(
    options: List<Pair<String, List<Long>?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val view = LocalView.current
    val brassColor = Color(0xFFC89B3C)
    val trayBg = Color(0xFF0D0D0D)
    val trayBorder = Color(0xFF262626)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(trayBg)
            .border(1.dp, trayBorder, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { idx, (label, swatchDots) ->
            val active = idx == selectedIndex
            val bgColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (active) brassColor else Color.Transparent,
                animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow),
                label = "detent_bg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(bgColor)
                    .clickable(role = Role.Button) {
                        if (!active) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(idx)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    swatchDots?.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(hex))
                                .border(0.5.dp, Color(0x88000000), RoundedCornerShape(999.dp)),
                        )
                    }
                    Text(
                        text = label,
                        color = if (active) Color(0xFF0D0D0D) else K1000MutedInk,
                        fontSize = 9.5.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun KnurledPrecisionSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val view = LocalView.current
    var localValue by remember { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    var dragging by remember { mutableStateOf(false) }
    var lastTickPct by remember { mutableIntStateOf((value * 100f).roundToInt()) }
    LaunchedEffect(value) {
        if (!dragging) {
            localValue = value.coerceIn(0f, 1f)
        }
    }

    EffectTuneSliderRow(
        label = label,
        valueText = "${(localValue * 100f).roundToInt()}%",
        value = localValue,
        range = 0f..1f,
        onChange = { v ->
            dragging = true
            val clamped = v.coerceIn(0f, 1f)
            localValue = clamped
            val pct = (clamped * 100f).roundToInt()
            if (pct != lastTickPct && pct % 2 == 0) {
                lastTickPct = pct
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            onValueChange(clamped)
            dragging = false
        },
    )
}

@Composable
private fun CrtPvmControlTray(
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
) {
    val modes = remember { CrtPvmMode.entries }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetentSegmentedRail(
            options = modes.map { it.label to null },
            selectedIndex = modes.indexOf(customization.crtPvmMode).coerceAtLeast(0),
            onSelect = { idx -> onUpdate { it.copy(crtPvmMode = modes[idx]) } },
        )
        KnurledPrecisionSlider(
            label = "INTENSITY",
            value = customization.crtPvmIntensity,
            onValueChange = { v -> onUpdate { it.copy(crtPvmIntensity = v) } },
        )
    }
}

@Composable
private fun RgbEchoControlTray(
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
) {
    val modes = remember { RgbEchoMode.entries }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetentSegmentedRail(
            options = modes.map { it.label to null },
            selectedIndex = modes.indexOf(customization.rgbEchoMode).coerceAtLeast(0),
            onSelect = { idx -> onUpdate { it.copy(rgbEchoMode = modes[idx]) } },
        )
        KnurledPrecisionSlider(
            label = "TRAIL",
            value = customization.rgbEchoIntensity,
            onValueChange = { v -> onUpdate { it.copy(rgbEchoIntensity = v) } },
        )
    }
}

@Composable
private fun SilkscreenControlTray(
    customization: EffectCustomization,
    onUpdate: ((EffectCustomization) -> EffectCustomization) -> Unit,
) {
    val modes = remember { SilkscreenMode.entries }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetentSegmentedRail(
            options = modes.map { it.label to it.swatches },
            selectedIndex = modes.indexOf(customization.silkscreenMode).coerceAtLeast(0),
            onSelect = { idx -> onUpdate { it.copy(silkscreenMode = modes[idx]) } },
        )
        KnurledPrecisionSlider(
            label = "OFFSET / TEXTURE",
            value = customization.silkscreenIntensity,
            onValueChange = { v -> onUpdate { it.copy(silkscreenIntensity = v) } },
        )
    }
}

@Composable
private fun EffectModeAndNegativeRow(
    colorMode: RuttEtraColorMode,
    isNegative: Boolean,
    onColorModeChange: (RuttEtraColorMode) -> Unit,
    onToggleNegative: () -> Unit,
) {
    val view = LocalView.current
    val brassColor = Color(0xFFC89B3C)
    val trayBg = Color(0xFF0D0D0D)
    val trayBorder = Color(0xFF262626)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(trayBg)
                .border(1.dp, trayBorder, RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RuttEtraColorMode.entries.forEach { mode ->
                val active = colorMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (active) brassColor else Color.Transparent)
                        .clickable(role = Role.Button) {
                            if (!active) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onColorModeChange(mode)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        color = if (active) Color(0xFF0D0D0D) else K1000MutedInk,
                        fontSize = 9.5.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isNegative) K1000EngravedWhite else trayBg)
                .border(1.dp, if (isNegative) K1000EngravedWhite else trayBorder, RoundedCornerShape(10.dp))
                .clickable(role = Role.Button) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleNegative()
                }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "NEGATIVE",
                color = if (isNegative) Color(0xFF0D0D0D) else K1000MutedInk,
                fontSize = 9.sp,
                fontFamily = JetBrainsMono,
                fontWeight = if (isNegative) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun EffectColorPickerWell(
    swatches: List<Triple<String, Long, Boolean>>,
    useCustom: Boolean,
    customHue: Float,
    onSelectSwatchIndex: (Int) -> Unit,
    onSelectCustom: () -> Unit,
    onHueChange: (Float) -> Unit,
    activeHex: Long,
) {
    val view = LocalView.current
    val brassColor = Color(0xFFC89B3C)
    val trayWell = Color(0xFF151515)
    val trayBorder = Color(0xFF262626)
    val customColor = Color(RuttEtraPhosphor.hsvToHex(customHue))
    // Keep parameter referenced for future swatch badge use.
    @Suppress("UNUSED_EXPRESSION")
    activeHex

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(trayWell)
            .border(1.dp, trayBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            swatches.forEachIndexed { idx, (label, hex, active) ->
                val dotColor = Color(hex)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectSwatchIndex(idx)
                        }
                        .semantics { contentDescription = "$label color" },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(28.dp)) {
                        val strokePx = 1.6.dp.toPx()
                        if (active) {
                            drawCircle(
                                color = brassColor,
                                radius = size.minDimension / 2f - strokePx / 2f,
                                style = Stroke(width = strokePx * 1.25f),
                            )
                        } else {
                            drawCircle(
                                color = trayBorder,
                                radius = size.minDimension / 2f - strokePx / 2f,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                        drawCircle(
                            color = dotColor.copy(alpha = if (active) 0.32f else 0.14f),
                            radius = size.minDimension * 0.36f,
                        )
                        drawCircle(
                            color = dotColor,
                            radius = size.minDimension * 0.23f,
                        )
                    }
                }
            }
            // Custom continuous hue wheel swatch
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectCustom()
                    }
                    .semantics { contentDescription = "Custom color picker" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val strokePx = 1.6.dp.toPx()
                    val sweep = Brush.sweepGradient(
                        listOf(
                            Color(0xFFFF3B30),
                            Color(0xFFFFB000),
                            Color(0xFF2BFF52),
                            Color(0xFF6CE5FF),
                            Color(0xFF8B5CF6),
                            Color(0xFFFF3B30),
                        ),
                    )
                    drawCircle(
                        brush = sweep,
                        radius = size.minDimension / 2f - strokePx / 2f,
                        style = Stroke(width = if (useCustom) strokePx * 1.4f else strokePx * 0.9f),
                    )
                    drawCircle(
                        color = customColor.copy(alpha = if (useCustom) 0.32f else 0.14f),
                        radius = size.minDimension * 0.36f,
                    )
                    drawCircle(
                        color = customColor,
                        radius = size.minDimension * 0.23f,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = useCustom,
            enter = expandVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeIn(tween(150)),
            exit = shrinkVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeOut(tween(120)),
        ) {
            RuttEtraHueRail(
                hueDeg = customHue,
                onHueChange = onHueChange,
            )
        }
    }
}

@Composable
private fun RuttEtraHueRail(
    hueDeg: Float,
    onHueChange: (Float) -> Unit,
) {
    val view = LocalView.current
    val currentOnHueChange by rememberUpdatedState(onHueChange)
    var localHue by remember { mutableFloatStateOf(((hueDeg % 360f) + 360f) % 360f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticBucket by remember { mutableIntStateOf((localHue / 10f).roundToInt()) }

    LaunchedEffect(hueDeg, isDragging) {
        if (!isDragging) {
            localHue = ((hueDeg % 360f) + 360f) % 360f
        }
    }

    val spectrumStops = remember {
        (0..12).map { i ->
            Color(RuttEtraPhosphor.hsvToHex(i * 30f, sat = 0.88f, value = 1.0f))
        }
    }
    val activeHex = RuttEtraPhosphor.hsvToHex(localHue, sat = 0.88f, value = 1.0f)
    val readoutText = "${localHue.roundToInt()}° · ${RuttEtraPhosphor.formatHexRgb(activeHex)}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PHOSPHOR HUE",
                color = K1000MutedInk,
                fontSize = 8.5.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = readoutText,
                color = Color(0xFFFFB000),
                fontSize = 9.5.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val next = (frac * 360f).coerceIn(0f, 359.9f)
                        localHue = next
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        currentOnHueChange(next)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val next = (frac * 360f).coerceIn(0f, 359.9f)
                            localHue = next
                            val bucket = (next / 10f).roundToInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            currentOnHueChange(next)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = 8.dp.toPx()
                val cy = size.height / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(spectrumStops),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx()),
                )
                // Calibrated degree ticks below spectrum rail
                for (tick in 0..12) {
                    val tx = (tick / 12f) * size.width
                    val major = tick % 3 == 0
                    val tickTop = cy + trackH / 2f + 3.dp.toPx()
                    val tickLen = if (major) 5.dp.toPx() else 3.dp.toPx()
                    drawLine(
                        color = if (major) K1000EngravedWhite.copy(alpha = 0.45f) else K1000MutedInk.copy(alpha = 0.35f),
                        start = Offset(tx, tickTop),
                        end = Offset(tx, tickTop + tickLen),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                // Machined brass thumb ring filled with active phosphor hue
                val thumbX = (localHue / 360f).coerceIn(0f, 1f) * size.width
                val outerR = 9.dp.toPx()
                drawCircle(color = Color(0xFF0D0D0D), radius = outerR + 1.5.dp.toPx(), center = Offset(thumbX, cy))
                drawCircle(color = Color(activeHex), radius = outerR - 1.5.dp.toPx(), center = Offset(thumbX, cy))
                drawCircle(
                    color = Color(0xFFC89B3C),
                    radius = outerR,
                    center = Offset(thumbX, cy),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun EffectTuneSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = K1000MutedInk,
            fontSize = 9.sp,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(58.dp),
            maxLines = 1,
            softWrap = false,
        )
        androidx.compose.material3.Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = K1000WarmAmber,
                activeTrackColor = K1000WarmAmber,
                inactiveTrackColor = Color(0xFF343842),
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp),
        )
        Text(
            text = valueText,
            color = K1000EngravedWhite,
            fontSize = 9.5.sp,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * 50% Transparent Centered Telemetry Strip directly above the lens/shutter deck:
 *   Photo: `1/250s · f/1.8 · ISO 400 · EV +0.0`
 *   Video: `24 FPS · 180° · ISO 400 · EV +0.0`
 * Hides cleanly during portrait-to-landscape transitions instead of animating mid-air,
 * and stretches the full length of the viewfinder when settled in landscape.
 */
@Composable
fun K1000ViewfinderTelemetryStrip(
    isCine: Boolean,
    isRecording: Boolean,
    timecodeText: String,
    settings: CaptureSettings,
    activeSensor: SensorInfo?,
    liveExposure: LiveExposureReadout,
    modifier: Modifier = Modifier,
    isRawActive: Boolean = activeSensor?.supportsRaw != false,
    deviceOrientationDeg: Int = 0,
    stripLengthDp: Dp = 0.dp,
) {
    val shutterNs = when {
        !settings.exposure.auto -> settings.exposure.effectiveShutterNs(settings.fps)
        liveExposure.shutterNs > 0L -> liveExposure.shutterNs
        else -> 0L
    }
    val shutterStr = formatShutterSpeed(shutterNs)
    val apertureStr = activeSensor?.aperture?.takeIf { it > 0.4f }?.let {
        String.format(Locale.US, "f/%.1f", it)
    } ?: ""
    val isoVal = when {
        !settings.exposure.auto -> settings.exposure.iso
        liveExposure.iso > 0 -> liveExposure.iso
        else -> settings.exposure.iso
    }
    val evStr = String.format(Locale.US, "EV %+.1f", settings.filmPushEv)

    val primaryMetric = if (isCine) {
        if (isRecording) "REC $timecodeText · ${settings.fps} FPS" else "${settings.fps} FPS · ${settings.exposure.shutterAngle.roundToInt()}°"
    } else {
        buildList {
            add(shutterStr.ifEmpty { "AUTO" })
            if (apertureStr.isNotEmpty()) add(apertureStr)
        }.joinToString(" · ")
    }

    var settledOrientationDeg by remember { mutableIntStateOf(deviceOrientationDeg) }
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(deviceOrientationDeg) {
        if (deviceOrientationDeg != settledOrientationDeg) {
            visible = false
            delay(180L)
            settledOrientationDeg = deviceOrientationDeg
            visible = true
        }
    }
    val stripAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "telemetryAlpha",
    )
    val isSideways = settledOrientationDeg == 90 || settledOrientationDeg == 270
    val telemetryShadow = remember {
        Shadow(
            color = Color(0xCC000000),
            offset = Offset(0f, 1f),
            blurRadius = 5f,
        )
    }

    Box(
        modifier = modifier
            .then(
                if (isSideways) {
                    Modifier.layout { measurable, constraints ->
                        val maxLen = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.maxWidth
                        val minLen = if (stripLengthDp > 0.dp) {
                            stripLengthDp.roundToPx().coerceAtMost(maxLen)
                        } else {
                            0
                        }
                        val placeable = measurable.measure(
                            Constraints(
                                minWidth = minLen,
                                maxWidth = maxLen,
                                minHeight = 0,
                                maxHeight = constraints.maxWidth,
                            ),
                        )
                        layout(placeable.height, placeable.width) {
                            val x = (placeable.height - placeable.width) / 2
                            val y = (placeable.width - placeable.height) / 2
                            placeable.placeRelativeWithLayer(x, y) {
                                rotationZ = if (settledOrientationDeg == 90) -90f else 90f
                                alpha = stripAlpha
                            }
                        }
                    }
                } else {
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationZ = if (settledOrientationDeg == 180) 180f else 0f
                            alpha = stripAlpha
                        }
                },
            )
            .heightIn(min = 32.dp)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = primaryMetric,
                color = if (isCine && isRecording) K1000SafelightRed else K1000EngravedWhite,
                fontSize = 10.sp,
                fontFamily = JetBrainsMono,
                fontWeight = if (isCine && isRecording) FontWeight.Bold else FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum", shadow = telemetryShadow),
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = "·",
                color = K1000MutedInk,
                fontSize = 10.sp,
                style = TextStyle(shadow = telemetryShadow),
            )
            Text(
                text = if (isoVal > 0) "ISO $isoVal" else "ISO AUTO",
                color = K1000WarmAmber,
                fontSize = 10.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum", shadow = telemetryShadow),
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = "·",
                color = K1000MutedInk,
                fontSize = 10.sp,
                style = TextStyle(shadow = telemetryShadow),
            )
            Text(
                text = evStr,
                color = if (abs(settings.filmPushEv) > 0.04f) K1000WarmAmber else K1000EngravedWhite,
                fontSize = 10.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum", shadow = telemetryShadow),
                maxLines = 1,
                softWrap = false,
            )
            if (settings.noiseReductionLevel != com.lumilith.domain.NoiseReductionLevel.OFF) {
                Text(
                    text = "·",
                    color = K1000MutedInk,
                    fontSize = 10.sp,
                    style = TextStyle(shadow = telemetryShadow),
                )
                Text(
                    text = "NR ${settings.noiseReductionLevel.label}",
                    color = K1000WarmAmber,
                    fontSize = 10.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(shadow = telemetryShadow),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (!isRawActive) {
                Text(
                    text = "·",
                    color = K1000MutedInk,
                    fontSize = 10.sp,
                    style = TextStyle(shadow = telemetryShadow),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(K1000SurfaceContainerHigh.copy(alpha = 0.72f))
                        .border(
                            width = 0.75.dp,
                            color = K1000SecondaryChrome.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        .semantics {
                            contentDescription = "Standard YUV camera mode, RAW unavailable"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "STD",
                        color = K1000SecondaryChrome,
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * 0.8s Leader-Threading Overlay matching Stitch `#leader-overlay` when switching film stocks.
 */
@Composable
fun K1000LeaderThreadingOverlay(
    stockName: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !stockName.isNullOrBlank(),
        enter = fadeIn(tween(120)) + slideInHorizontally(tween(260)) { it / 2 },
        exit = fadeOut(tween(220)) + slideOutHorizontally(tween(240)) { -it / 2 },
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(K1000Obsidian.copy(alpha = 0.88f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(K1000WarmAmber))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(K1000SurfaceContainerHigh)
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "THREADING LEADER...",
                        color = K1000WarmAmber,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                    )
                    FilmTitleText(
                        text = (stockName ?: "").uppercase(Locale.US),
                        color = K1000EngravedWhite,
                        size = 16,
                        weight = FontWeight.SemiBold,
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(K1000WarmAmber))
            }
        }
    }
}

internal fun formatShutterSpeed(ns: Long): String {
    if (ns <= 0L) return ""
    val sec = ns / 1_000_000_000.0
    return when {
        sec >= 0.99 -> String.format(Locale.US, "%.1f\"", sec)
        sec >= 0.25 -> String.format(Locale.US, "%.2fs", sec)
        else -> {
            val denom = (1_000_000_000.0 / ns).roundToInt().coerceAtLeast(1)
            "1/${denom}s"
        }
    }
}
