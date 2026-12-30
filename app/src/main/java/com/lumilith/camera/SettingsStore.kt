package com.lumilith.camera

import android.content.Context
import com.lumilith.domain.AsciiColorMode
import com.lumilith.domain.AsciiGlyphMode
import com.lumilith.domain.CaptureMode
import com.lumilith.domain.CaptureSettings
import com.lumilith.domain.ColorPipelineMode
import com.lumilith.domain.CrtPvmMode
import com.lumilith.domain.DateStampFormat
import com.lumilith.domain.DitherColorPreset
import com.lumilith.domain.EffectCustomization
import com.lumilith.domain.ExposureSettings
import com.lumilith.domain.FlashMode
import com.lumilith.domain.GrainLevel
import com.lumilith.domain.HalationLevel
import com.lumilith.domain.LogProfile
import com.lumilith.domain.NoiseReductionLevel
import com.lumilith.domain.OutputMode
import com.lumilith.domain.ProcessingToggles
import com.lumilith.domain.RgbEchoMode
import com.lumilith.domain.RuttEtraColorMode
import com.lumilith.domain.RuttEtraPhosphor
import com.lumilith.domain.SilkscreenMode
import com.lumilith.domain.SlateInfo
import com.lumilith.domain.StabilizationMode
import com.lumilith.domain.StillCaptureFormat
import com.lumilith.domain.VideoCodec
import com.lumilith.domain.WatermarkSettings
import com.lumilith.domain.WatermarkTheme
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

enum class DollyEase(val label: String) {
    LINEAR("LINEAR"),
    EASE_IN("EASE IN"),
    EASE_OUT("EASE OUT"),
    EASE_IN_OUT("IN-OUT");

    fun apply(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> x
            EASE_IN -> x * x
            EASE_OUT -> 1f - (1f - x) * (1f - x)
            EASE_IN_OUT -> x * x * (3f - 2f * x)
        }
    }
}

data class DollyConfig(
    val fromZoom: Float = 0.5f,
    val toZoom: Float = 3.0f,
    val durationS: Float = 3.5f,
    val ease: DollyEase = DollyEase.EASE_IN_OUT,
) {
    fun reversed(): DollyConfig = copy(fromZoom = toZoom, toZoom = fromZoom)
}

/**
 * Persists [CaptureSettings] across app restarts as a single JSON file — same
 * hand-rolled org.json style as [SequencesRepository]/[LutRepository], so
 * dependencies don't change. Only user-facing capture settings are stored;
 * transient/runtime state (ramp overrides, sequence transport, record state)
 * never round-trips here.
 */
@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val file = File(context.filesDir, "settings.json")

    /** Both [CaptureSettings] and [SlateInfo] share this one file; each save
     * merges its own keys on top of whatever is already there so neither
     * overwrites the other's fields. */
    private fun readRawJson(): JSONObject =
        if (file.exists()) runCatching { JSONObject(file.readText()) }.getOrDefault(JSONObject()) else JSONObject()

    fun save(settings: CaptureSettings) {
        val merged = readRawJson()
        val s = write(settings)
        s.keys().forEach { key -> merged.put(key, s.get(key)) }
        file.writeText(merged.toString(2))
    }

    /** True when local settings.json exists on disk (false on fresh install or after clearing app data). */
    fun hasSavedSettings(): Boolean = file.exists()

    /** Returns null if no settings were ever saved, or the file fails to parse. */
    fun load(): CaptureSettings? {
        if (!file.exists()) return null
        return runCatching { read(JSONObject(file.readText())) }.getOrNull()
    }

    /** Serializes [settings] for external preferences backup snapshots. */
    fun exportSettingsJson(settings: CaptureSettings): JSONObject = write(settings)

    /** Parses a [CaptureSettings] JSON snapshot from an external backup file. */
    fun parseSettingsJson(json: JSONObject): CaptureSettings? = runCatching { read(json) }.getOrNull()

    fun saveSlate(slate: SlateInfo) {
        val merged = readRawJson()
        merged.put("slateRoll", slate.roll)
        merged.put("slateScene", slate.scene)
        merged.put("slateTake", slate.take)
        file.writeText(merged.toString(2))
    }

    /** Returns null if no slate was ever saved, or the file fails to parse. */
    fun loadSlate(): SlateInfo? {
        if (!file.exists()) return null
        val defaults = SlateInfo()
        return runCatching {
            val o = JSONObject(file.readText())
            SlateInfo(
                roll = o.optString("slateRoll", defaults.roll).ifBlank { defaults.roll },
                scene = o.optString("slateScene", defaults.scene).ifBlank { defaults.scene },
                take = o.optInt("slateTake", defaults.take),
            )
        }.getOrNull()
    }

    fun saveDngExportTreeUri(uriString: String?) {
        val merged = readRawJson()
        if (uriString.isNullOrBlank()) {
            merged.remove("dngExportTreeUri")
        } else {
            merged.put("dngExportTreeUri", uriString)
        }
        file.writeText(merged.toString(2))
    }

    fun loadDngExportTreeUri(): String? {
        if (!file.exists()) return null
        return runCatching {
            JSONObject(file.readText()).optString("dngExportTreeUri").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun saveCoachMarksVersion(version: Int) {
        val merged = readRawJson()
        merged.put("coachMarksVersion", version)
        merged.put("coachMarksCompleted", version >= COACH_MARKS_CURRENT_VERSION)
        file.writeText(merged.toString(2))
    }

    fun loadCoachMarksVersion(): Int {
        if (!file.exists()) return 0
        return runCatching {
            val o = JSONObject(file.readText())
            if (o.has("coachMarksVersion")) {
                o.optInt("coachMarksVersion", 0)
            } else if (o.optBoolean("coachMarksCompleted", false)) {
                1
            } else {
                0
            }
        }.getOrDefault(0)
    }

    fun saveCoachMarksCompleted(completed: Boolean) {
        saveCoachMarksVersion(if (completed) COACH_MARKS_CURRENT_VERSION else 0)
    }

    fun loadCoachMarksCompleted(): Boolean = loadCoachMarksVersion() >= COACH_MARKS_CURRENT_VERSION

    companion object {
        const val COACH_MARKS_CURRENT_VERSION = 2
    }

    fun saveRebrandNoticeSeen(seen: Boolean) {
        val merged = readRawJson()
        merged.put("rebrandNoticeSeen", seen)
        file.writeText(merged.toString(2))
    }

    fun loadRebrandNoticeSeen(): Boolean {
        if (!file.exists()) return false
        return runCatching {
            JSONObject(file.readText()).optBoolean("rebrandNoticeSeen", false)
        }.getOrDefault(false)
    }

    fun saveToolGuideSeen(key: String, seen: Boolean) {
        val merged = readRawJson()
        merged.put(key, seen)
        file.writeText(merged.toString(2))
    }

    fun loadToolGuideSeen(key: String): Boolean {
        if (!file.exists()) return false
        return runCatching {
            JSONObject(file.readText()).optBoolean(key, false)
        }.getOrDefault(false)
    }

    fun saveDollyConfig(config: DollyConfig) {
        val merged = readRawJson()
        merged.put(
            "dollyConfig",
            JSONObject().apply {
                put("fromZoom", config.fromZoom.toDouble())
                put("toZoom", config.toZoom.toDouble())
                put("durationS", config.durationS.toDouble())
                put("ease", config.ease.name)
            },
        )
        file.writeText(merged.toString(2))
    }

    fun loadDollyConfig(): DollyConfig {
        if (!file.exists()) return DollyConfig()
        return runCatching {
            val o = JSONObject(file.readText()).optJSONObject("dollyConfig") ?: return DollyConfig()
            val defaults = DollyConfig()
            DollyConfig(
                fromZoom = o.optDouble("fromZoom", defaults.fromZoom.toDouble()).toFloat().coerceIn(0.5f, 8.0f),
                toZoom = o.optDouble("toZoom", defaults.toZoom.toDouble()).toFloat().coerceIn(0.5f, 8.0f),
                durationS = o.optDouble("durationS", defaults.durationS.toDouble()).toFloat().coerceIn(0.5f, 30.0f),
                ease = runCatching { DollyEase.valueOf(o.optString("ease")) }.getOrDefault(defaults.ease),
            )
        }.getOrDefault(DollyConfig())
    }

    private fun write(s: CaptureSettings): JSONObject = JSONObject().apply {
        put("sensorId", s.sensorId ?: JSONObject.NULL)
        put("rawWidth", s.rawWidth)
        put("rawHeight", s.rawHeight)
        put("fps", s.fps)
        put("guideAspect", s.guideAspect.toDouble())
        put("exposure", JSONObject().apply {
            put("auto", s.exposure.auto)
            put("iso", s.exposure.iso)
            put("shutterNs", s.exposure.shutterNs)
            put("shutterAngle", s.exposure.shutterAngle.toDouble())
            put("aperture", s.exposure.aperture.toDouble())
        })
        put("proModeEnabled", s.proModeEnabled)
        put("effectCustomization", JSONObject().apply {
            put("ditherColor", s.effectCustomization.ditherColor.name)
            put("ditherColorMode", s.effectCustomization.ditherColorMode.name)
            put("ditherUseCustomColor", s.effectCustomization.ditherUseCustomColor)
            put("ditherCustomHue", s.effectCustomization.ditherCustomHue.toDouble())
            put("ditherInvert", s.effectCustomization.ditherInvert)
            put("ditherDotScale", s.effectCustomization.ditherDotScale.toDouble())
            put("ditherContrast", s.effectCustomization.ditherContrast.toDouble())
            put("secondaryParam", s.effectCustomization.secondaryParam.toDouble())
            put("asciiGlyphMode", s.effectCustomization.asciiGlyphMode.name)
            put("asciiColorMode", s.effectCustomization.asciiColorMode.name)
            put("asciiUseCustomColor", s.effectCustomization.asciiUseCustomColor)
            put("asciiCustomHue", s.effectCustomization.asciiCustomHue.toDouble())
            put("asciiInvert", s.effectCustomization.asciiInvert)
            put("ruttEtraColorMode", s.effectCustomization.ruttEtraColorMode.name)
            put("ruttEtraPhosphor", s.effectCustomization.ruttEtraPhosphor.name)
            put("ruttEtraCustomHue", s.effectCustomization.ruttEtraCustomHue.toDouble())
            put("ruttEtraInvert", s.effectCustomization.ruttEtraInvert)
            put("ruttEtraRelief", s.effectCustomization.ruttEtraRelief.toDouble())
            put("ruttEtraLineCount", s.effectCustomization.ruttEtraLineCount)
            put("crtPvmMode", s.effectCustomization.crtPvmMode.name)
            put("crtPvmIntensity", s.effectCustomization.crtPvmIntensity.toDouble())
            put("rgbEchoMode", s.effectCustomization.rgbEchoMode.name)
            put("rgbEchoIntensity", s.effectCustomization.rgbEchoIntensity.toDouble())
            put("silkscreenMode", s.effectCustomization.silkscreenMode.name)
            put("silkscreenIntensity", s.effectCustomization.silkscreenIntensity.toDouble())
        })
        put("focusDiopters", s.focusDiopters.toDouble())
        put("processing", JSONObject().apply {
            put("noiseReduction", s.processing.noiseReduction)
            put("edgeEnhancement", s.processing.edgeEnhancement)
            put("lensShading", s.processing.lensShading)
            put("hotPixel", s.processing.hotPixel)
            put("aberrationCorrection", s.processing.aberrationCorrection)
            put("distortionCorrection", s.processing.distortionCorrection)
            put("forceIdentityTonemap", s.processing.forceIdentityTonemap)
            put("videoStabilization", s.processing.videoStabilization)
        })
        put("logProfile", s.logProfile.name)
        put("encodeFullRes", s.encodeFullRes)
        put("bitrateMbps", s.bitrateMbps)
        put("codec", s.codec.name)
        put("outputMode", s.outputMode.name)
        put("acesIdt", s.acesIdt)
        put("previewLutName", s.previewLutName ?: JSONObject.NULL)
        put("audioEnabled", s.audioEnabled)
        put("captureMode", s.captureMode.name)
        put("colorPipelineMode", s.colorPipelineMode.name)
        put("filmStockKey", s.filmStockKey)
        put("lastFilmStockKey", s.lastFilmStockKey)
        put("lastEffectKey", s.lastEffectKey)
        put("bakeFilmInVideo", s.bakeFilmInVideo)
        put("saveDngWithPhoto", s.saveDngWithPhoto)
        put("stillFormat", s.stillFormat.name)
        put("grainLevel", s.grainLevel.name)
        put("halationLevel", s.halationLevel.name)
        put("filmPushEv", s.filmPushEv.toDouble())
        put("cropAspectInCapture", s.cropAspectInCapture)
        put("dateImprintEnabled", s.dateImprintEnabled)
        put("dateStampFormat", s.dateStampFormat.name)
        put("wbWarmthOffset", s.wbWarmthOffset.toDouble())
        put("flashMode", s.flashMode.name)
        put("noiseReductionLevel", s.noiseReductionLevel.name)
        put("stabilizationMode", s.stabilizationMode.name)
        put("watermark", JSONObject().apply {
            put("enabled", s.watermark.enabled)
            put("theme", s.watermark.theme.name)
            put("showCustomSignature", s.watermark.showCustomSignature)
            put("customSignature", s.watermark.customSignature)
            put("showTelemetry", s.watermark.showTelemetry)
            put("showFilmStock", s.watermark.showFilmStock)
        })
    }

    private fun read(o: JSONObject): CaptureSettings {
        val defaults = CaptureSettings()
        val exp = o.optJSONObject("exposure")
        val fx = o.optJSONObject("effectCustomization")
        val proc = o.optJSONObject("processing")
        val wm = o.optJSONObject("watermark")
        return CaptureSettings(
            sensorId = if (o.isNull("sensorId")) null else o.optString("sensorId").ifBlank { null },
            rawWidth = o.optInt("rawWidth", defaults.rawWidth),
            rawHeight = o.optInt("rawHeight", defaults.rawHeight),
            fps = o.optInt("fps", defaults.fps),
            guideAspect = o.optDouble("guideAspect", defaults.guideAspect.toDouble()).toFloat(),
            exposure = ExposureSettings(
                auto = exp?.optBoolean("auto", defaults.exposure.auto) ?: defaults.exposure.auto,
                iso = exp?.optInt("iso", defaults.exposure.iso) ?: defaults.exposure.iso,
                shutterNs = exp?.optLong("shutterNs", defaults.exposure.shutterNs) ?: defaults.exposure.shutterNs,
                shutterAngle = exp?.optDouble("shutterAngle", defaults.exposure.shutterAngle.toDouble())
                    ?.toFloat() ?: defaults.exposure.shutterAngle,
                aperture = exp?.optDouble("aperture", defaults.exposure.aperture.toDouble())
                    ?.toFloat() ?: defaults.exposure.aperture,
            ),
            focusDiopters = o.optDouble("focusDiopters", defaults.focusDiopters.toDouble()).toFloat(),
            processing = ProcessingToggles(
                noiseReduction = proc?.optBoolean("noiseReduction", defaults.processing.noiseReduction)
                    ?: defaults.processing.noiseReduction,
                edgeEnhancement = proc?.optBoolean("edgeEnhancement", defaults.processing.edgeEnhancement)
                    ?: defaults.processing.edgeEnhancement,
                lensShading = proc?.optBoolean("lensShading", defaults.processing.lensShading)
                    ?: defaults.processing.lensShading,
                hotPixel = proc?.optBoolean("hotPixel", defaults.processing.hotPixel)
                    ?: defaults.processing.hotPixel,
                aberrationCorrection = proc?.optBoolean("aberrationCorrection", defaults.processing.aberrationCorrection)
                    ?: defaults.processing.aberrationCorrection,
                distortionCorrection = proc?.optBoolean("distortionCorrection", defaults.processing.distortionCorrection)
                    ?: defaults.processing.distortionCorrection,
                forceIdentityTonemap = proc?.optBoolean("forceIdentityTonemap", defaults.processing.forceIdentityTonemap)
                    ?: defaults.processing.forceIdentityTonemap,
                videoStabilization = proc?.optBoolean("videoStabilization", defaults.processing.videoStabilization)
                    ?: defaults.processing.videoStabilization,
            ),
            logProfile = runCatching { LogProfile.valueOf(o.optString("logProfile")) }
                .getOrDefault(defaults.logProfile),
            encodeFullRes = o.optBoolean("encodeFullRes", defaults.encodeFullRes),
            bitrateMbps = o.optInt("bitrateMbps", defaults.bitrateMbps),
            codec = runCatching { VideoCodec.valueOf(o.optString("codec")) }.getOrDefault(defaults.codec),
            outputMode = runCatching { OutputMode.valueOf(o.optString("outputMode")) }
                .getOrDefault(defaults.outputMode),
            acesIdt = o.optBoolean("acesIdt", defaults.acesIdt),
            previewLutName = if (o.isNull("previewLutName")) null else o.optString("previewLutName").ifBlank { null },
            audioEnabled = o.optBoolean("audioEnabled", defaults.audioEnabled),
            captureMode = runCatching { CaptureMode.valueOf(o.optString("captureMode")) }
                .getOrDefault(defaults.captureMode),
            colorPipelineMode = runCatching { ColorPipelineMode.valueOf(o.optString("colorPipelineMode")) }
                .getOrDefault(defaults.colorPipelineMode),
            filmStockKey = o.optString("filmStockKey", defaults.filmStockKey).ifBlank { defaults.filmStockKey },
            lastFilmStockKey = o.optString("lastFilmStockKey", defaults.lastFilmStockKey).ifBlank { defaults.lastFilmStockKey },
            lastEffectKey = o.optString("lastEffectKey", defaults.lastEffectKey).ifBlank { defaults.lastEffectKey },
            bakeFilmInVideo = o.optBoolean("bakeFilmInVideo", defaults.bakeFilmInVideo),
            saveDngWithPhoto = o.optBoolean("saveDngWithPhoto", defaults.saveDngWithPhoto),
            stillFormat = if (o.has("stillFormat")) {
                runCatching { StillCaptureFormat.valueOf(o.optString("stillFormat")) }
                    .getOrDefault(defaults.stillFormat)
            } else if (o.optBoolean("saveDngWithPhoto", false)) {
                StillCaptureFormat.RAW_PLUS_JPEG
            } else {
                defaults.stillFormat
            },
            grainLevel = runCatching { GrainLevel.valueOf(o.optString("grainLevel")) }
                .getOrDefault(defaults.grainLevel),
            halationLevel = runCatching { HalationLevel.valueOf(o.optString("halationLevel")) }
                .getOrDefault(defaults.halationLevel),
            filmPushEv = o.optDouble("filmPushEv", defaults.filmPushEv.toDouble()).toFloat(),
            cropAspectInCapture = o.optBoolean("cropAspectInCapture", defaults.cropAspectInCapture),
            dateImprintEnabled = o.optBoolean("dateImprintEnabled", defaults.dateImprintEnabled),
            dateStampFormat = runCatching { DateStampFormat.valueOf(o.optString("dateStampFormat")) }
                .getOrDefault(defaults.dateStampFormat),
            wbWarmthOffset = o.optDouble("wbWarmthOffset", defaults.wbWarmthOffset.toDouble()).toFloat(),
            flashMode = runCatching { FlashMode.valueOf(o.optString("flashMode")) }
                .getOrDefault(defaults.flashMode),
            noiseReductionLevel = if (o.has("noiseReductionLevel")) {
                runCatching { NoiseReductionLevel.valueOf(o.optString("noiseReductionLevel")) }
                    .getOrDefault(defaults.noiseReductionLevel)
            } else if (proc?.optBoolean("noiseReduction", false) == true) {
                NoiseReductionLevel.MEDIUM
            } else {
                defaults.noiseReductionLevel
            },
            stabilizationMode = if (o.has("stabilizationMode")) {
                runCatching { StabilizationMode.valueOf(o.optString("stabilizationMode")) }
                    .getOrDefault(defaults.stabilizationMode)
            } else {
                defaults.stabilizationMode
            },
            proModeEnabled = o.optBoolean("proModeEnabled", defaults.proModeEnabled),
            effectCustomization = EffectCustomization(
                ditherColor = runCatching {
                    DitherColorPreset.valueOf(fx?.optString("ditherColor").orEmpty())
                }.getOrDefault(defaults.effectCustomization.ditherColor),
                ditherColorMode = runCatching {
                    RuttEtraColorMode.valueOf(fx?.optString("ditherColorMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.ditherColorMode),
                ditherUseCustomColor = fx?.optBoolean(
                    "ditherUseCustomColor",
                    defaults.effectCustomization.ditherUseCustomColor,
                ) ?: defaults.effectCustomization.ditherUseCustomColor,
                ditherCustomHue = fx?.optDouble(
                    "ditherCustomHue",
                    defaults.effectCustomization.ditherCustomHue.toDouble(),
                )?.toFloat()?.let { ((it % 360f) + 360f) % 360f }
                    ?: defaults.effectCustomization.ditherCustomHue,
                ditherInvert = fx?.optBoolean(
                    "ditherInvert",
                    defaults.effectCustomization.ditherInvert,
                ) ?: defaults.effectCustomization.ditherInvert,
                ditherDotScale = fx?.optDouble(
                    "ditherDotScale",
                    defaults.effectCustomization.ditherDotScale.toDouble(),
                )?.toFloat()?.coerceIn(0.6f, 2.5f) ?: defaults.effectCustomization.ditherDotScale,
                ditherContrast = fx?.optDouble(
                    "ditherContrast",
                    defaults.effectCustomization.ditherContrast.toDouble(),
                )?.toFloat()?.coerceIn(0f, 1f) ?: defaults.effectCustomization.ditherContrast,
                secondaryParam = fx?.optDouble(
                    "secondaryParam",
                    defaults.effectCustomization.secondaryParam.toDouble(),
                )?.toFloat()?.coerceIn(0f, 1f) ?: defaults.effectCustomization.secondaryParam,
                asciiGlyphMode = runCatching {
                    AsciiGlyphMode.valueOf(fx?.optString("asciiGlyphMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.asciiGlyphMode),
                asciiColorMode = runCatching {
                    AsciiColorMode.valueOf(fx?.optString("asciiColorMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.asciiColorMode),
                asciiUseCustomColor = fx?.optBoolean(
                    "asciiUseCustomColor",
                    defaults.effectCustomization.asciiUseCustomColor,
                ) ?: defaults.effectCustomization.asciiUseCustomColor,
                asciiCustomHue = fx?.optDouble(
                    "asciiCustomHue",
                    defaults.effectCustomization.asciiCustomHue.toDouble(),
                )?.toFloat()?.let { ((it % 360f) + 360f) % 360f }
                    ?: defaults.effectCustomization.asciiCustomHue,
                asciiInvert = fx?.optBoolean(
                    "asciiInvert",
                    defaults.effectCustomization.asciiInvert,
                ) ?: defaults.effectCustomization.asciiInvert,
                ruttEtraColorMode = runCatching {
                    RuttEtraColorMode.valueOf(fx?.optString("ruttEtraColorMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.ruttEtraColorMode),
                ruttEtraPhosphor = runCatching {
                    RuttEtraPhosphor.valueOf(fx?.optString("ruttEtraPhosphor").orEmpty())
                }.getOrDefault(defaults.effectCustomization.ruttEtraPhosphor),
                ruttEtraCustomHue = fx?.optDouble(
                    "ruttEtraCustomHue",
                    defaults.effectCustomization.ruttEtraCustomHue.toDouble(),
                )?.toFloat()?.let { ((it % 360f) + 360f) % 360f }
                    ?: defaults.effectCustomization.ruttEtraCustomHue,
                ruttEtraInvert = fx?.optBoolean(
                    "ruttEtraInvert",
                    defaults.effectCustomization.ruttEtraInvert,
                ) ?: defaults.effectCustomization.ruttEtraInvert,
                ruttEtraRelief = fx?.optDouble(
                    "ruttEtraRelief",
                    defaults.effectCustomization.ruttEtraRelief.toDouble(),
                )?.toFloat()?.coerceIn(0f, 1f) ?: defaults.effectCustomization.ruttEtraRelief,
                ruttEtraLineCount = (fx?.optInt("ruttEtraLineCount", defaults.effectCustomization.ruttEtraLineCount)
                    ?: defaults.effectCustomization.ruttEtraLineCount).coerceIn(64, 160),
                crtPvmMode = runCatching {
                    CrtPvmMode.valueOf(fx?.optString("crtPvmMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.crtPvmMode),
                crtPvmIntensity = fx?.optDouble(
                    "crtPvmIntensity",
                    defaults.effectCustomization.crtPvmIntensity.toDouble(),
                )?.toFloat()?.coerceIn(0f, 1f) ?: defaults.effectCustomization.crtPvmIntensity,
                rgbEchoMode = runCatching {
                    RgbEchoMode.valueOf(fx?.optString("rgbEchoMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.rgbEchoMode),
                rgbEchoIntensity = fx?.optDouble(
                    "rgbEchoIntensity",
                    defaults.effectCustomization.rgbEchoIntensity.toDouble(),
                )?.toFloat()?.coerceIn(0f, 1f) ?: defaults.effectCustomization.rgbEchoIntensity,
                silkscreenMode = runCatching {
                    SilkscreenMode.valueOf(fx?.optString("silkscreenMode").orEmpty())
                }.getOrDefault(defaults.effectCustomization.silkscreenMode),
                silkscreenIntensity = fx?.optDouble(
                    "silkscreenIntensity",
                    defaults.effectCustomization.silkscreenIntensity.toDouble(),
                )?.toFloat()?.coerceIn(0f, 1f) ?: defaults.effectCustomization.silkscreenIntensity,
            ),
            watermark = WatermarkSettings(
                enabled = wm?.optBoolean("enabled", defaults.watermark.enabled) ?: defaults.watermark.enabled,
                theme = runCatching { WatermarkTheme.valueOf(wm?.optString("theme").orEmpty()) }
                    .getOrDefault(defaults.watermark.theme),
                showCustomSignature = wm?.optBoolean("showCustomSignature", defaults.watermark.showCustomSignature)
                    ?: defaults.watermark.showCustomSignature,
                customSignature = wm?.optString("customSignature", defaults.watermark.customSignature)
                    ?: defaults.watermark.customSignature,
                showTelemetry = wm?.optBoolean("showTelemetry", defaults.watermark.showTelemetry)
                    ?: defaults.watermark.showTelemetry,
                showFilmStock = wm?.optBoolean("showFilmStock", defaults.watermark.showFilmStock)
                    ?: defaults.watermark.showFilmStock,
            ),
        )
    }
}
