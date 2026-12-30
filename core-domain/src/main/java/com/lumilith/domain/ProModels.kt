package com.lumilith.domain

/** One selectable RAW-capable sensor, including BBK-hidden physical ids. */
data class SensorInfo(
    val id: String,
    val hidden: Boolean,
    val facing: String,
    val rawSizes: List<RawSize>,
    val fpsOptions: List<Int>,
    val isoMin: Int,
    val isoMax: Int,
    val exposureMinNs: Long,
    val exposureMaxNs: Long,
    val minFocusDiopters: Float,
    val hasManualSensor: Boolean,
    val cfaPattern: Int,
    val whiteLevel: Int,
    val blackLevel: Int,
    /** LENS_INFO_AVAILABLE_FOCAL_LENGTHS[0], mm. 0f if unavailable. */
    val focalLengthMm: Float = 0f,
    /** SENSOR_INFO_PHYSICAL_SIZE width, mm. 0f if unavailable. */
    val sensorWidthMm: Float = 0f,
    /** SENSOR_INFO_PHYSICAL_SIZE height, mm. 0f if unavailable. */
    val sensorHeightMm: Float = 0f,
    /** CONTROL_ZOOM_RATIO_RANGE lower bound reported by CameraCharacteristics. */
    val minZoomRatio: Float = 1f,
    /** CONTROL_ZOOM_RATIO_RANGE upper bound reported by CameraCharacteristics. */
    val maxDigitalZoom: Float = 4f,
    /** LENS_INFO_AVAILABLE_APERTURES[0], f-stop. 0f if unavailable. */
    val aperture: Float = 0f,
    /** All distinct physical aperture stops reported by LENS_INFO_AVAILABLE_APERTURES. */
    val availableApertures: List<Float> = emptyList(),
    /** True when the sensor provides Camera2 RAW_SENSOR (16-bit Bayer); false for Standard YUV fallback. */
    val supportsRaw: Boolean = true,
    /** Public logical camera ID advertising this physical sub-camera (for OutputConfiguration.setPhysicalCameraId). */
    val logicalParentId: String? = null,
) {
    val label: String
        get() = buildString {
            append(facing.lowercase().replaceFirstChar { it.uppercase() })
            append(" $id")
            if (!supportsRaw) append(" · STD")
            if (hidden) append(" (hidden)")
            rawSizes.maxByOrNull { it.width.toLong() * it.height }?.let {
                append(" · ${(it.width.toLong() * it.height / 1_000_000)}MP")
            }
        }
}

data class RawSize(val width: Int, val height: Int) {
    override fun toString() = "${width}x$height"
}

/**
 * Log encodings applied in the debayer shader. Each is "differential": the
 * curve is parameterized by the selected sensor's usable range
 * (white - black), so different sensors get their own transfer function.
 */
enum class LogProfile { CINE_FLAT, CINE_STD, REC709, ACES_CCT }

/** Output video codec passed through to the native encoder as a MIME type. */
enum class VideoCodec(val mime: String, val label: String) {
    HEVC("video/hevc", "HEVC (H.265)"),
    AVC("video/avc", "H.264"),
}

/** Recording output: an encoded video file, or one uncompressed DNG per RAW frame. */
enum class OutputMode { VIDEO, CINEMA_DNG }

/** true = the HAL correction stage is enabled; all default OFF (Process Zero). */
data class ProcessingToggles(
    val noiseReduction: Boolean = false,
    val edgeEnhancement: Boolean = false,
    val lensShading: Boolean = false,
    val hotPixel: Boolean = false,
    val aberrationCorrection: Boolean = false,
    val distortionCorrection: Boolean = false,
    val forceIdentityTonemap: Boolean = true,
    val videoStabilization: Boolean = false,
)

data class ExposureSettings(
    val auto: Boolean = true,
    val iso: Int = 400,
    /** 0 = derive shutter from [shutterAngle] and fps; else explicit ns. */
    val shutterNs: Long = 0L,
    val shutterAngle: Float = 180f,
    /** 0f = native lens default / auto; > 0f = hardware f-stop (variable-aperture) or virtual DOF f-stop (fixed lenses). */
    val aperture: Float = 0f,
) {
    fun effectiveShutterNs(fps: Int): Long =
        if (shutterNs > 0) shutterNs
        else (1_000_000_000.0 * shutterAngle / 360.0 / fps).toLong()
}

/** Visual backdrop style for the exported photo watermark strip. */
enum class WatermarkTheme(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
}

/**
 * Adaptive image stabilization mode spanning hardware OIS, gyro-guided shutter
 * & low-light still burst stacking, and real-time video EIS.
 */
enum class StabilizationMode(val label: String, val badge: String) {
    OFF("OFF", ""),
    OIS("OIS", "OIS"),
    AUTO("AUTO", "STAB"),
    ACTIVE("ACTIVE", "STAB+"),
}

/** Selectable date formatting presets for the quartz LED date-back stamp. */
enum class DateStampFormat(val label: String, val pattern: String) {
    DD_MM_YYYY("dd/mm/yyyy", "dd/MM/yyyy"),
    DD_MM_YY("dd/mm/yy", "dd/MM/yy"),
    MM_DD_YY("mm/dd/yy", "MM/dd/yy"),
    YYYY_MM_DD("yyyy/mm/dd", "yyyy/MM/dd"),
    DD_MONTH_YYYY("dd-month-yyyy", "dd-MMM-yyyy"),
}

/**
 * Photo watermark strip configuration persisted in settings.json and used
 * as the default template when exporting or sharing frames from the Darkroom.
 * Logo + app name always show when watermark is enabled; film stock info and
 * picture telemetry default to ON while custom signature defaults to OFF.
 */
data class WatermarkSettings(
    val enabled: Boolean = false,
    val theme: WatermarkTheme = WatermarkTheme.LIGHT,
    val showCustomSignature: Boolean = false,
    val customSignature: String = "",
    val showTelemetry: Boolean = true,
    val showFilmStock: Boolean = true,
)

/** Monochrome ink presets for the high-contrast stipple Dither GPU effect. */
enum class DitherColorPreset(
    val label: String,
    val r: Float,
    val g: Float,
    val b: Float,
    val hex: Long,
) {
    WHITE("B&W", 0.98f, 0.98f, 0.96f, 0xFFF9F9F5),
    AMBER("AMBER", 0.98f, 0.67f, 0.14f, 0xFFFAAA24),
    GREEN("GREEN", 0.24f, 0.94f, 0.45f, 0xFF3DF073),
    CYAN("CYAN", 0.22f, 0.85f, 0.98f, 0xFF38D9FA),
    RED("RED", 0.94f, 0.27f, 0.20f, 0xFFF04533),
}

/** Glyph character set options for the ASCII Art GPU effect. */
enum class AsciiGlyphMode(val label: String) {
    SYMBOLS("SYMBOLS"),
    BINARY("BINARY"),
}

/** Color mode options for the ASCII Art GPU effect: true-to-life color or 5 monochrome inks. */
enum class AsciiColorMode(
    val label: String,
    val r: Float,
    val g: Float,
    val b: Float,
    val hex: Long,
    val isMonochrome: Boolean,
) {
    COLOR("COLOR", 1.0f, 1.0f, 1.0f, 0xFFFFFFFF, false),
    WHITE("B&W", 0.98f, 0.98f, 0.96f, 0xFFF9F9F5, true),
    AMBER("AMBER", 0.98f, 0.67f, 0.14f, 0xFFFAAA24, true),
    GREEN("GREEN", 0.24f, 0.94f, 0.45f, 0xFF3DF073, true),
    CYAN("CYAN", 0.22f, 0.85f, 0.98f, 0xFF38D9FA, true),
    RED("RED", 0.94f, 0.27f, 0.20f, 0xFFF04533, true),
}

/** Color rendering mode for the Rutt-Etra live vector oscilloscope effect. */
enum class RuttEtraColorMode(val label: String) {
    MONOTONE("MONOTONE"),
    COLOR("COLOR"),
}

/** Hardware phosphor presets plus custom continuous hue option for Rutt-Etra Monotone mode. */
enum class RuttEtraPhosphor(
    val label: String,
    val r: Float,
    val g: Float,
    val b: Float,
    val hex: Long,
) {
    AMBER("Amber", 1.00f, 0.69f, 0.00f, 0xFFFFB000),
    GREEN("Green", 0.17f, 1.00f, 0.32f, 0xFF2BFF52),
    CYAN("Cyan", 0.42f, 0.90f, 1.00f, 0xFF6CE5FF),
    RED("Red", 0.90f, 0.22f, 0.15f, 0xFFE63926),
    WHITE("White", 0.92f, 0.90f, 0.87f, 0xFFEAE6DF),
    CUSTOM("Custom", 0.77f, 0.40f, 1.00f, 0xFFC466FF);

    companion object {
        /** Convert hue [0..360) to vivid CRT phosphor RGB (S = 0.88, V = 1.0). */
        fun hsvToRgb(hueDeg: Float, sat: Float = 0.88f, value: Float = 1.0f): Triple<Float, Float, Float> {
            val h = ((hueDeg % 360f) + 360f) % 360f
            val c = value * sat
            val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
            val m = value - c
            val (r1, g1, b1) = when {
                h < 60f -> Triple(c, x, 0f)
                h < 120f -> Triple(x, c, 0f)
                h < 180f -> Triple(0f, c, x)
                h < 240f -> Triple(0f, x, c)
                h < 300f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
            return Triple(r1 + m, g1 + m, b1 + m)
        }

        fun hsvToHex(hueDeg: Float, sat: Float = 0.88f, value: Float = 1.0f): Long {
            val (r, g, b) = hsvToRgb(hueDeg, sat, value)
            val ri = (r * 255f).toInt().coerceIn(0, 255)
            val gi = (g * 255f).toInt().coerceIn(0, 255)
            val bi = (b * 255f).toInt().coerceIn(0, 255)
            return 0xFF000000L or (ri.toLong() shl 16) or (gi.toLong() shl 8) or bi.toLong()
        }

        fun formatHexRgb(hex: Long): String {
            val rgb = hex and 0xFFFFFFL
            return "#%06X".format(java.util.Locale.US, rgb)
        }
    }
}

/** Signal mode for the CRT PVM live broadcast monitor effect (0 extra FBOs). */
enum class CrtPvmMode(val id: Int, val label: String) {
    PVM(0, "PVM"),
    VHS(1, "VHS"),
}

/** Chromatic decay preset for the RGB Echo live motion-trail effect (1 ping-pong FBO pair). */
enum class RgbEchoMode(val id: Int, val label: String) {
    CMY(0, "CMY"),
    PRISM(1, "PRISM"),
    GHOST(2, "GHOST"),
}

/** 4-colour curated ink palette for the standalone Silkscreen poster print effect (0 extra FBOs). */
enum class SilkscreenMode(
    val id: Int,
    val label: String,
    val swatches: List<Long>,
) {
    LUMILITH(0, "LUMILITH", listOf(0xFF111111, 0xFFD93626, 0xFFC89B3C, 0xFFF2ECE1)),
    BAUHAUS(1, "BAUHAUS", listOf(0xFF141414, 0xFF1F4E8C, 0xFFE04328, 0xFFF3EDE0)),
    WOODBLOCK(2, "WOODBLOCK", listOf(0xFF17191C, 0xFF264653, 0xFFD49A4A, 0xFFEFE9DC)),
}

/** Per-effect live tuning parameters shared across viewfinder, stills, and video. */
data class EffectCustomization(
    val ditherColor: DitherColorPreset = DitherColorPreset.WHITE,
    /** Dither rendering mode: single-ink monochrome vs. full-scene chroma stipple. */
    val ditherColorMode: RuttEtraColorMode = RuttEtraColorMode.MONOTONE,
    /** True when using [ditherCustomHue] instead of [ditherColor] preset swatch. */
    val ditherUseCustomColor: Boolean = false,
    /** Continuous custom hue (0..360 deg) for Dither monotone mode. */
    val ditherCustomHue: Float = 285f,
    /** Invert tone polarity (Negative) for Stipple Dither. */
    val ditherInvert: Boolean = false,
    /** Dot pitch multiplier (0.6 = ultra-fine, 1.0 = fine default, 2.5 = chunky). */
    val ditherDotScale: Float = 1.0f,
    /** Black-point crush & highlight stipple contrast (0.0..1.0, default high 0.78). */
    val ditherContrast: Float = 0.78f,
    /** Secondary tuning parameter: ASCII glyph scale (0.0..1.0). */
    val secondaryParam: Float = 0.5f,
    /** ASCII character set: 10-symbol density ramp or 0/1 binary glyphs. */
    val asciiGlyphMode: AsciiGlyphMode = AsciiGlyphMode.SYMBOLS,
    /** ASCII color mode: true-to-life boosted color or monochrome ink preset. */
    val asciiColorMode: AsciiColorMode = AsciiColorMode.COLOR,
    /** True when using [asciiCustomHue] in ASCII monotone mode. */
    val asciiUseCustomColor: Boolean = false,
    /** Continuous custom hue (0..360 deg) for ASCII monotone mode. */
    val asciiCustomHue: Float = 285f,
    /** Invert tone/polarity (Negative) for ASCII Art. */
    val asciiInvert: Boolean = false,
    /** Rutt-Etra colour rendering mode: single phosphor vs. full-scene chroma phosphor. */
    val ruttEtraColorMode: RuttEtraColorMode = RuttEtraColorMode.MONOTONE,
    /** Active Rutt-Etra monotone phosphor preset (or CUSTOM using [ruttEtraCustomHue]). */
    val ruttEtraPhosphor: RuttEtraPhosphor = RuttEtraPhosphor.AMBER,
    /** Continuous custom hue (0..360 deg) used when [ruttEtraPhosphor] == CUSTOM. */
    val ruttEtraCustomHue: Float = 285f,
    /** Invert deflection luminance polarity (Negative) for Rutt-Etra. */
    val ruttEtraInvert: Boolean = false,
    /** Vertical Z-deflection intensity (0.0..1.0, default 0.55 -> ~0.154 NDC). */
    val ruttEtraRelief: Float = 0.55f,
    /** Horizontal phosphor scanline instance count (64..160, default 112). */
    val ruttEtraLineCount: Int = 112,
    /** CRT PVM signal mode: PVM broadcast monitor or VHS analog tape. */
    val crtPvmMode: CrtPvmMode = CrtPvmMode.PVM,
    /** CRT PVM overall intensity (warp, scanlines, grille, chroma bleed, bloom) 0..1. */
    val crtPvmIntensity: Float = 0.60f,
    /** RGB Echo chromatic decay preset: CMY, PRISM, or GHOST. */
    val rgbEchoMode: RgbEchoMode = RgbEchoMode.CMY,
    /** RGB Echo trail persistence intensity 0..1. */
    val rgbEchoIntensity: Float = 0.65f,
    /** Silkscreen curated 4-colour ink palette: LUMILITH, BAUHAUS, or WOODBLOCK. */
    val silkscreenMode: SilkscreenMode = SilkscreenMode.LUMILITH,
    /** Silkscreen registration offset & paper tooth texture intensity 0..1. */
    val silkscreenIntensity: Float = 0.50f,
) {
    fun resolvedDitherRgb(): Triple<Float, Float, Float> =
        if (ditherUseCustomColor) {
            RuttEtraPhosphor.hsvToRgb(ditherCustomHue)
        } else {
            Triple(ditherColor.r, ditherColor.g, ditherColor.b)
        }

    fun resolvedDitherHex(): Long =
        if (ditherUseCustomColor) {
            RuttEtraPhosphor.hsvToHex(ditherCustomHue)
        } else {
            ditherColor.hex
        }

    fun resolvedAsciiRgb(): Triple<Float, Float, Float> =
        if (asciiUseCustomColor) {
            RuttEtraPhosphor.hsvToRgb(asciiCustomHue)
        } else {
            Triple(asciiColorMode.r, asciiColorMode.g, asciiColorMode.b)
        }

    fun resolvedAsciiHex(): Long =
        if (asciiUseCustomColor) {
            RuttEtraPhosphor.hsvToHex(asciiCustomHue)
        } else {
            asciiColorMode.hex
        }

    fun resolvedRuttEtraRgb(): Triple<Float, Float, Float> =
        if (ruttEtraPhosphor == RuttEtraPhosphor.CUSTOM) {
            RuttEtraPhosphor.hsvToRgb(ruttEtraCustomHue)
        } else {
            Triple(ruttEtraPhosphor.r, ruttEtraPhosphor.g, ruttEtraPhosphor.b)
        }

    fun resolvedRuttEtraHex(): Long =
        if (ruttEtraPhosphor == RuttEtraPhosphor.CUSTOM) {
            RuttEtraPhosphor.hsvToHex(ruttEtraCustomHue)
        } else {
            ruttEtraPhosphor.hex
        }
}

data class CaptureSettings(
    /** null = engine picks the best RAW sensor. */
    val sensorId: String? = null,
    /** 0x0 = auto (largest binned RAW size). Open gate = full readout, always. */
    val rawWidth: Int = 0,
    val rawHeight: Int = 0,
    val fps: Int = 30,
    /** Framing-guide aspect (w/h) drawn over the open-gate frame; 0 = none. */
    val guideAspect: Float = 0f,
    val exposure: ExposureSettings = ExposureSettings(),
    /** < 0 = continuous AF; >= 0 = manual focus in diopters. */
    val focusDiopters: Float = -1f,
    val processing: ProcessingToggles = ProcessingToggles(),
    val logProfile: LogProfile = LogProfile.CINE_FLAT,
    /** Encode at full sensor resolution instead of half (2x2 debayer scale). */
    val encodeFullRes: Boolean = false,
    val bitrateMbps: Int = 120,
    /** Output video codec; native encoder falls back to HEVC if unavailable. */
    val codec: VideoCodec = VideoCodec.HEVC,
    /** VIDEO encodes to a single file; CINEMA_DNG writes one DNG per RAW frame. */
    val outputMode: OutputMode = OutputMode.VIDEO,
    /** Apply the sensor IDT (camera RGB -> ACES AP1) before the log curve. */
    val acesIdt: Boolean = true,
    /** Installed .cube LUT name to preview-grade the viewfinder; null = off. */
    val previewLutName: String? = null,
    /** Capture a synced AAC-LC audio track alongside the video. */
    val audioEnabled: Boolean = true,
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val colorPipelineMode: ColorPipelineMode = ColorPipelineMode.FILM_STOCK,
    val filmStockKey: String = "portra400",
    /** Last non-effect film stock selected so the quick FILM | FX toggle restores it instantly. */
    val lastFilmStockKey: String = "portra400",
    /** Last GPU effect selected so the quick FILM | FX toggle restores it instantly. */
    val lastEffectKey: String = "fx_dither",
    val bakeFilmInVideo: Boolean = true,
    val saveDngWithPhoto: Boolean = false,
    val stillFormat: StillCaptureFormat = StillCaptureFormat.JPEG,
    val grainLevel: GrainLevel = GrainLevel.STOCK,
    val halationLevel: HalationLevel = HalationLevel.STOCK,
    val filmPushEv: Float = 0f,
    val cropAspectInCapture: Boolean = true,
    val dateImprintEnabled: Boolean = false,
    val dateStampFormat: DateStampFormat = DateStampFormat.DD_MM_YYYY,
    val wbWarmthOffset: Float = 0f,
    val flashMode: FlashMode = FlashMode.OFF,
    val noiseReductionLevel: NoiseReductionLevel = NoiseReductionLevel.LOW,
    val stabilizationMode: StabilizationMode = StabilizationMode.AUTO,
    val watermark: WatermarkSettings = WatermarkSettings(),
    /** Rear-camera-only manual Pro mode toggle orthogonal to PHOTO/VIDEO capture mode. */
    val proModeEnabled: Boolean = false,
    /** Live tuning parameters for active GPU creative effects. */
    val effectCustomization: EffectCustomization = EffectCustomization(),
)

/** Output file format for still photo capture; defaults to High-Resolution JPEG. */
enum class StillCaptureFormat(val shortLabel: String, val label: String, val subtitle: String) {
    JPEG("JPG", "High-Res JPG", "Processed full-res JPEG"),
    RAW("RAW", "RAW (.DNG)", "Uncompressed sensor DNG"),
    RAW_PLUS_JPEG("R+J", "RAW + JPG", "Saves DNG and high-res JPEG"),
}

data class ScopeConfig(
    val falseColor: Boolean = false,
    val zebras: Boolean = false,
    val zebraHighIre: Float = 95f,
    val focusPeaking: Boolean = false,
    val peakingGain: Float = 1f,
    val waveform: Boolean = false,
)

/** Throttled real-time exposure telemetry emitted from Camera2 CaptureResult. */
data class LiveExposureReadout(
    val shutterNs: Long = 0L,
    val iso: Int = 0,
)

/** Column-luminance waveform, [cols] x [rows] intensity bins, row 0 = 0 IRE. */
class WaveformData(val cols: Int, val rows: Int, val bins: ByteArray, val seq: Long)

data class Preset(val name: String, val settings: CaptureSettings)

/**
 * Slate metadata for the current/next take: standard film slate fields
 * (Roll/Scene/Take), used to name output files and stamp the JSON sidecar.
 * Kept separate from [CaptureSettings] — this is per-shot metadata, not a
 * look/capture setting.
 */
data class SlateInfo(
    val roll: String = "A001",
    val scene: String = "1",
    val take: Int = 1,
) {
    /** Filesystem-safe `${roll}_S${scene}_T${take}` stem, e.g. "A001_S1_T001". */
    fun fileStem(): String {
        val safeRoll = roll.replace(Regex("[^A-Za-z0-9-]"), "").ifEmpty { "A001" }
        val safeScene = scene.replace(Regex("[^A-Za-z0-9-]"), "").ifEmpty { "1" }
        val safeTake = take.coerceAtLeast(1)
        return "${safeRoll}_S${safeScene}_T${"%03d".format(safeTake)}"
    }
}
