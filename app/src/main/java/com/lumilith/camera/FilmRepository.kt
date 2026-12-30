package com.lumilith.camera

import android.content.Context
import android.util.LruCache
import com.lumilith.domain.CaptureSettings
import com.lumilith.domain.ColorPipelineMode
import com.lumilith.domain.FilmBadge
import com.lumilith.domain.FilmCategory
import com.lumilith.domain.FilmLookParams
import com.lumilith.domain.FilmStock
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Pure JVM parser for assets/films/catalog.json so both app & unit tests share one schema. */
object FilmCatalogParser {
    const val LUT_GRID_SIZE = 33
    const val FOL1_HEADER_BYTES = 8
    const val LUT_PAYLOAD_BYTES = LUT_GRID_SIZE * LUT_GRID_SIZE * LUT_GRID_SIZE * 3 // 107,811 bytes
    const val EXPECTED_LUT_FILE_BYTES = FOL1_HEADER_BYTES + LUT_PAYLOAD_BYTES      // 107,819 bytes

    fun parseCatalogJson(jsonText: String): List<FilmStock> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("stocks")
        val out = ArrayList<FilmStock>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val halTintArr = o.optJSONArray("halTint")
            val monoMixArr = o.optJSONArray("monoMix")
            val badgeObj = o.optJSONObject("badge")
            out += FilmStock(
                index = o.getInt("index"),
                key = o.getString("key"),
                brand = o.optString("brand", ""),
                name = o.optString("name", ""),
                fullName = o.optString("fullName", ""),
                process = o.optString("process", ""),
                kind = o.optString("kind", ""),
                group = o.optString("group", "COLOUR"),
                desc = o.optString("desc", ""),
                boxIso = o.optInt("boxIso", 400),
                balanceKelvin = o.optInt("balanceKelvin", 5500),
                slide = o.optBoolean("slide", false),
                ev = o.optDouble("ev", 0.0).toFloat(),
                halation = o.optDouble("halation", 0.0).toFloat(),
                halThr = o.optDouble("halThr", 0.97).toFloat(),
                halTintR = halTintArr?.optDouble(0, 1.0)?.toFloat() ?: 1.0f,
                halTintG = halTintArr?.optDouble(1, 0.28)?.toFloat() ?: 0.28f,
                halTintB = halTintArr?.optDouble(2, 0.06)?.toFloat() ?: 0.06f,
                grain = o.optDouble("grain", 0.0).toFloat(),
                grainSize = o.optDouble("grainSize", 0.95).toFloat(),
                mono = o.optBoolean("mono", false),
                monoMixR = monoMixArr?.optDouble(0, 0.0)?.toFloat() ?: 0f,
                monoMixG = monoMixArr?.optDouble(1, 0.0)?.toFloat() ?: 0f,
                monoMixB = monoMixArr?.optDouble(2, 0.0)?.toFloat() ?: 0f,
                source = o.optString("source", ""),
                state = o.optString("state", ""),
                lookHash = o.optLong("lookHash", 0L),
                lutFile = o.getString("lutFile"),
                badge = FilmBadge(
                    bgHex = badgeObj?.optString("bg", "#1C1B19") ?: "#1C1B19",
                    bandHex = badgeObj?.optString("band", "#ECA834") ?: "#ECA834",
                    accentHex = badgeObj?.optString("accent", "#E0442F") ?: "#E0442F",
                    textHex = badgeObj?.optString("text", "#ECE8E1") ?: "#ECE8E1",
                    numHex = badgeObj?.optString("num", "#ECE8E1") ?: "#ECE8E1",
                    numText = badgeObj?.optString("numText", "400") ?: "400",
                ),
            )
        }
        return out
    }

    /** Extract 33^3 RGB8 bytes after verifying the 8-byte 'FOL1' + uint32 look_hash header. */
    fun extractLutPayload(fileBytes: ByteArray, expectedHash: Long? = null): ByteArray? {
        if (fileBytes.size < EXPECTED_LUT_FILE_BYTES) return null
        if (fileBytes[0] != 'F'.code.toByte() ||
            fileBytes[1] != 'O'.code.toByte() ||
            fileBytes[2] != 'L'.code.toByte() ||
            fileBytes[3] != '1'.code.toByte()
        ) {
            return null
        }
        if (expectedHash != null && expectedHash != 0L) {
            val hash = (fileBytes[4].toLong() and 0xFFL) or
                ((fileBytes[5].toLong() and 0xFFL) shl 8) or
                ((fileBytes[6].toLong() and 0xFFL) shl 16) or
                ((fileBytes[7].toLong() and 0xFFL) shl 24)
            if (hash != (expectedHash and 0xFFFFFFFFL)) return null
        }
        return fileBytes.copyOfRange(FOL1_HEADER_BYTES, FOL1_HEADER_BYTES + LUT_PAYLOAD_BYTES)
    }
}

@Singleton
class FilmRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefsFile = File(context.filesDir, "film_prefs.json")
    private val lutCache = LruCache<String, ByteArray>(8)

    val stocks: List<FilmStock> by lazy { loadCatalog() + builtInEffects }

    private val _favorites = MutableStateFlow(loadFavorites())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _recentKeys = MutableStateFlow(loadRecentKeys())
    val recentKeys: StateFlow<List<String>> = _recentKeys.asStateFlow()

    private fun loadCatalog(): List<FilmStock> = runCatching {
        context.assets.open("films/catalog.json").bufferedReader().use {
            FilmCatalogParser.parseCatalogJson(it.readText())
        }
    }.getOrDefault(emptyList())

    fun findStock(key: String?): FilmStock? {
        if (stocks.isEmpty()) return null
        return stocks.firstOrNull { it.key == key } ?: stocks.firstOrNull()
    }

    fun filterStocks(category: FilmCategory, query: String): List<FilmStock> {
        val favs = _favorites.value
        val byCat = when (category) {
            FilmCategory.ALL -> stocks
            FilmCategory.FAVORITES -> stocks.filter { it.key in favs }
            FilmCategory.COLOUR, FilmCategory.CINE, FilmCategory.SLIDE, FilmCategory.BW, FilmCategory.EFFECTS, FilmCategory.SPEC ->
                stocks.filter { it.group.equals(category.id, ignoreCase = true) }
            FilmCategory.VIDEO_LUT -> emptyList()
        }
        val q = query.trim()
        if (q.isEmpty()) return byCat
        return byCat.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.brand.contains(q, ignoreCase = true) ||
                it.name.contains(q, ignoreCase = true) ||
                it.desc.contains(q, ignoreCase = true) ||
                it.process.contains(q, ignoreCase = true)
        }
    }

    fun loadLutRgbBytes(stock: FilmStock): ByteArray? {
        if (stock.group.equals("EFFECTS", ignoreCase = true)) return null
        lutCache.get(stock.key)?.let { return it }
        val payload = runCatching {
            context.assets.open("films/${stock.lutFile}").use { stream ->
                FilmCatalogParser.extractLutPayload(stream.readBytes(), stock.lookHash)
            }
        }.getOrNull() ?: return null
        lutCache.put(stock.key, payload)
        return payload
    }

    fun buildLookParams(
        stock: FilmStock,
        settings: CaptureSettings,
        dateStampText: String = "",
        baseFilmStock: FilmStock? = null,
    ): FilmLookParams {
        val filmOn = settings.colorPipelineMode == ColorPipelineMode.FILM_STOCK
        val effectMode = effectModeForKey(stock.key)
        val isEffect = effectMode != 0
        // Only CRT PVM (5) and RGB Echo (6) apply the user's selected film stock LUT underneath.
        val usesFilmLut = effectMode == 0 || effectMode == 5 || effectMode == 6
        val lutSource = if (effectMode == 5 || effectMode == 6) {
            baseFilmStock?.takeIf { !it.group.equals("EFFECTS", ignoreCase = true) } ?: stock
        } else {
            stock
        }
        val fx = settings.effectCustomization
        val ruttRgb = fx.resolvedRuttEtraRgb()
        val effectiveScale = when (effectMode) {
            1 -> fx.ditherDotScale
            2 -> 0.65f + fx.secondaryParam * 0.95f
            3 -> 0.45f + fx.secondaryParam * 0.75f
            4 -> fx.ruttEtraRelief.coerceIn(0f, 1f)
            else -> 1.0f
        }
        val effectiveContrast = when (effectMode) {
            1 -> fx.ditherContrast
            else -> fx.secondaryParam
        }
        val ditherRgb = fx.resolvedDitherRgb()
        val asciiRgb = fx.resolvedAsciiRgb()
        val tintR = when (effectMode) {
            1 -> ditherRgb.first
            2 -> asciiRgb.first
            4 -> ruttRgb.first
            else -> ditherRgb.first
        }
        val tintG = when (effectMode) {
            1 -> ditherRgb.second
            2 -> asciiRgb.second
            4 -> ruttRgb.second
            else -> ditherRgb.second
        }
        val tintB = when (effectMode) {
            1 -> ditherRgb.third
            2 -> asciiRgb.third
            4 -> ruttRgb.third
            else -> ditherRgb.third
        }
        val effectVariant = when (effectMode) {
            2 -> if (fx.asciiGlyphMode == com.lumilith.domain.AsciiGlyphMode.BINARY) 1 else 0
            else -> 0
        }
        // Unified across Dither, ASCII, and Rutt-Etra: 0 = MONOTONE, 1 = COLOR.
        val effectColorMode = when (effectMode) {
            1 -> if (fx.ditherColorMode == com.lumilith.domain.RuttEtraColorMode.COLOR) 1 else 0
            2 -> if (fx.asciiColorMode.isMonochrome && !fx.asciiUseCustomColor) 0 else if (fx.asciiUseCustomColor) 0 else 1
            4 -> if (fx.ruttEtraColorMode == com.lumilith.domain.RuttEtraColorMode.COLOR) 1 else 0
            else -> 0
        }
        val effectInvert = when (effectMode) {
            1 -> if (fx.ditherInvert) 1 else 0
            2 -> if (fx.asciiInvert) 1 else 0
            4 -> if (fx.ruttEtraInvert) 1 else 0
            else -> 0
        }
        val effectSubMode = when (effectMode) {
            5 -> fx.crtPvmMode.id
            6 -> fx.rgbEchoMode.id
            7 -> fx.silkscreenMode.id
            else -> 0
        }
        val effectIntensity = when (effectMode) {
            5 -> fx.crtPvmIntensity.coerceIn(0f, 1f)
            6 -> fx.rgbEchoIntensity.coerceIn(0f, 1f)
            7 -> fx.silkscreenIntensity.coerceIn(0f, 1f)
            else -> 0.6f
        }
        val applyLutNow = usesFilmLut && lutSource.lutFile.isNotBlank()
        return FilmLookParams(
            enabled = filmOn,
            isCineonFilmPipeline = usesFilmLut,
            stockIndex = stock.index,
            stockKey = stock.key,
            stockName = stock.fullName,
            lutAssetPath = if (applyLutNow) lutSource.lutFile else "",
            expectedLookHash = if (applyLutNow) lutSource.lookHash else 0L,
            evOffset = (if (usesFilmLut) lutSource.ev else stock.ev) + settings.filmPushEv,
            pushEv = settings.filmPushEv,
            autoKeyTarget = 0.11f,
            autoKeyEnabled = true,
            vignetteStrength = if (isEffect && !usesFilmLut) 0f else if (effectMode == 5) 0.04f else if (effectMode == 6) 0.05f else 0.06f,
            halationStrength = if (isEffect) 0f else stock.halation * settings.halationLevel.scale,
            halationThreshold = lutSource.halThr,
            halationTintR = lutSource.halTintR,
            halationTintG = lutSource.halTintG,
            halationTintB = lutSource.halTintB,
            grainStrength = when {
                effectMode == 7 -> 0f // Silkscreen strictly bypasses artificial film grain
                isEffect && !usesFilmLut -> 0f
                effectMode == 5 || effectMode == 6 -> lutSource.grain * settings.grainLevel.scale * 0.5f
                else -> stock.grain * settings.grainLevel.scale
            },
            grainSize = lutSource.grainSize,
            monochrome = if (usesFilmLut) lutSource.mono else false,
            monoMixR = if (usesFilmLut) lutSource.monoMixR else 0f,
            monoMixG = if (usesFilmLut) lutSource.monoMixG else 0f,
            monoMixB = if (usesFilmLut) lutSource.monoMixB else 0f,
            lutStrength = if (applyLutNow) 1.0f else 0f,
            cropAspect = settings.guideAspect,
            dateStampText = dateStampText,
            warmBias = settings.wbWarmthOffset,
            effectMode = if (filmOn) effectMode else 0,
            effectScale = effectiveScale,
            effectContrast = effectiveContrast,
            effectTintR = tintR,
            effectTintG = tintG,
            effectTintB = tintB,
            effectVariant = effectVariant,
            effectColorMode = effectColorMode,
            effectInvert = effectInvert,
            ruttEtraLines = fx.ruttEtraLineCount.coerceIn(64, 160),
            effectSubMode = effectSubMode,
            effectIntensity = effectIntensity,
        )
    }

    fun toggleFavorite(key: String) {
        val updated = _favorites.value.toMutableSet()
        if (!updated.add(key)) updated.remove(key)
        _favorites.value = updated
        persistPrefs()
    }

    fun recordRecent(key: String) {
        val updated = (listOf(key) + _recentKeys.value.filter { it != key }).take(8)
        _recentKeys.value = updated
        persistPrefs()
    }

    /** True when local film_prefs.json exists on disk (false on fresh install or after clearing app data). */
    fun hasSavedPrefs(): Boolean = prefsFile.exists()

    /** Restores favorite and recent film stock keys from an external preferences backup. */
    fun restoreFromBackup(favorites: Set<String>, recentKeys: List<String>) {
        val validKeys = stocks.mapTo(HashSet()) { it.key }
        val filteredFavs = if (validKeys.isEmpty()) favorites else favorites.filterTo(LinkedHashSet()) { it in validKeys }
        val filteredRecent = if (validKeys.isEmpty()) recentKeys else recentKeys.filter { it in validKeys }
        _favorites.value = filteredFavs
        if (filteredRecent.isNotEmpty()) {
            _recentKeys.value = filteredRecent.distinct().take(8)
        }
        persistPrefs()
    }

    fun loadThirdPartyNotices(): String = buildString {
        listOf(
            "THIRD_PARTY.md",
            "BARLOW_OFL.txt",
            "SPEKTRAFILM_CHANGELOG.txt",
            "SPEKTRAFILM_LICENSE.txt",
        ).forEach { name ->
            runCatching {
                context.assets.open("films/$name").bufferedReader().use { it.readText() }
            }.getOrNull()?.let { text ->
                if (isNotEmpty()) append("\n\n────────────────────────────────────────\n\n")
                append(text.trim())
            }
        }
    }

    private fun defaultFavorites(): Set<String> = setOf(
        "portra400",
        "cinestill800t",
        "kodakgold200",
        "ilfordhp5",
        "fujivelvia50",
        "kodak250d",
    )

    private fun loadFavorites(): Set<String> {
        if (!prefsFile.exists()) return defaultFavorites()
        return runCatching {
            val o = JSONObject(prefsFile.readText())
            val arr = o.optJSONArray("favorites") ?: return defaultFavorites()
            buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(defaultFavorites())
    }

    private fun loadRecentKeys(): List<String> {
        if (!prefsFile.exists()) return listOf("portra400", "cinestill800t", "kodakgold200")
        return runCatching {
            val o = JSONObject(prefsFile.readText())
            val arr = o.optJSONArray("recent") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptyList())
    }

    private fun persistPrefs() {
        runCatching {
            val o = JSONObject().apply {
                put("favorites", JSONArray(_favorites.value.toList()))
                put("recent", JSONArray(_recentKeys.value))
            }
            prefsFile.writeText(o.toString(2))
        }
    }

    companion object {
        const val EFFECT_KEY_DITHER = "fx_dither"
        const val EFFECT_KEY_ASCII = "fx_ascii"
        const val EFFECT_KEY_RUTT_ETRA = "fx_rutt_etra"
        const val EFFECT_KEY_CRT_PVM = "fx_crt_pvm"
        const val EFFECT_KEY_RGB_ECHO = "fx_rgb_echo"
        const val EFFECT_KEY_SILKSCREEN = "fx_silkscreen"

        fun effectModeForKey(key: String?): Int = when (key) {
            EFFECT_KEY_DITHER -> 1
            EFFECT_KEY_ASCII -> 2
            EFFECT_KEY_RUTT_ETRA -> 4
            EFFECT_KEY_CRT_PVM -> 5
            EFFECT_KEY_RGB_ECHO -> 6
            EFFECT_KEY_SILKSCREEN -> 7
            else -> 0
        }

        val builtInEffects: List<FilmStock> = listOf(
            FilmStock(
                index = 1001,
                key = EFFECT_KEY_DITHER,
                brand = "FX",
                name = "Dither",
                fullName = "Bayer Dither",
                process = "FX",
                kind = "GPU",
                group = "EFFECTS",
                desc = "Fine high-contrast monochrome stipple dithering with selectable retro ink presets.",
                boxIso = 100,
                balanceKelvin = 5500,
                slide = false,
                ev = 0.0f,
                halation = 0f,
                halThr = 0.99f,
                halTintR = 1f,
                halTintG = 1f,
                halTintB = 1f,
                grain = 0f,
                grainSize = 1f,
                mono = false,
                monoMixR = 0f,
                monoMixG = 0f,
                monoMixB = 0f,
                source = "lumilith",
                state = "builtin",
                lookHash = 0L,
                lutFile = "",
                badge = FilmBadge(
                    bgHex = "#171A21",
                    bandHex = "#E5BE72",
                    accentHex = "#F5A623",
                    textHex = "#F4F1EA",
                    numHex = "#F5A623",
                    numText = "8x8",
                ),
            ),
            FilmStock(
                index = 1002,
                key = EFFECT_KEY_ASCII,
                brand = "FX",
                name = "ASCII Art",
                fullName = "ASCII Art",
                process = "FX",
                kind = "GPU",
                group = "EFFECTS",
                desc = "Symbols or binary (0/1) matrix in true-to-life boosted color or monochrome ink presets.",
                boxIso = 400,
                balanceKelvin = 5500,
                slide = false,
                ev = 0.0f,
                halation = 0f,
                halThr = 0.99f,
                halTintR = 1f,
                halTintG = 1f,
                halTintB = 1f,
                grain = 0f,
                grainSize = 1f,
                mono = false,
                monoMixR = 0f,
                monoMixG = 0f,
                monoMixB = 0f,
                source = "lumilith",
                state = "builtin",
                lookHash = 0L,
                lutFile = "",
                badge = FilmBadge(
                    bgHex = "#111622",
                    bandHex = "#38BDF8",
                    accentHex = "#E879F9",
                    textHex = "#F8FAFC",
                    numHex = "#38BDF8",
                    numText = "@#%",
                ),
            ),
            FilmStock(
                index = 1004,
                key = EFFECT_KEY_RUTT_ETRA,
                brand = "FX",
                name = "Rutt-Etra",
                fullName = "Rutt-Etra",
                process = "FX",
                kind = "GPU",
                group = "EFFECTS",
                desc = "Live analogue vector oscilloscope with hidden-line phosphor scanlines in monotone or scene colour.",
                boxIso = 100,
                balanceKelvin = 5500,
                slide = false,
                ev = 0.0f,
                halation = 0f,
                halThr = 0.99f,
                halTintR = 1f,
                halTintG = 1f,
                halTintB = 1f,
                grain = 0f,
                grainSize = 1f,
                mono = false,
                monoMixR = 0f,
                monoMixG = 0f,
                monoMixB = 0f,
                source = "lumilith",
                state = "builtin",
                lookHash = 0L,
                lutFile = "",
                badge = FilmBadge(
                    bgHex = "#0D0D0D",
                    bandHex = "#C89B3C",
                    accentHex = "#FFB000",
                    textHex = "#EAE6DF",
                    numHex = "#FFB000",
                    numText = "CRT",
                ),
            ),
            FilmStock(
                index = 1005,
                key = EFFECT_KEY_CRT_PVM,
                brand = "FX",
                name = "CRT PVM",
                fullName = "CRT PVM",
                process = "FX",
                kind = "GPU",
                group = "EFFECTS",
                desc = "Trinitron broadcast monitor with scanlines, phosphor triads, chroma bleed, and VHS tracking mode.",
                boxIso = 100,
                balanceKelvin = 5500,
                slide = false,
                ev = 0.0f,
                halation = 0f,
                halThr = 0.99f,
                halTintR = 1f,
                halTintG = 1f,
                halTintB = 1f,
                grain = 0f,
                grainSize = 1f,
                mono = false,
                monoMixR = 0f,
                monoMixG = 0f,
                monoMixB = 0f,
                source = "lumilith",
                state = "builtin",
                lookHash = 0L,
                lutFile = "",
                badge = FilmBadge(
                    bgHex = "#101418",
                    bandHex = "#5A9E8F",
                    accentHex = "#C89B3C",
                    textHex = "#F2ECE1",
                    numHex = "#5A9E8F",
                    numText = "PVM",
                ),
            ),
            FilmStock(
                index = 1006,
                key = EFFECT_KEY_RGB_ECHO,
                brand = "FX",
                name = "RGB Echo",
                fullName = "RGB Echo",
                process = "FX",
                kind = "GPU",
                group = "EFFECTS",
                desc = "Live chromatic time-echo motion trails powered by your active film stock LUT.",
                boxIso = 400,
                balanceKelvin = 5500,
                slide = false,
                ev = 0.0f,
                halation = 0f,
                halThr = 0.99f,
                halTintR = 1f,
                halTintG = 1f,
                halTintB = 1f,
                grain = 0f,
                grainSize = 1f,
                mono = false,
                monoMixR = 0f,
                monoMixG = 0f,
                monoMixB = 0f,
                source = "lumilith",
                state = "builtin",
                lookHash = 0L,
                lutFile = "",
                badge = FilmBadge(
                    bgHex = "#120F18",
                    bandHex = "#D93626",
                    accentHex = "#6CE5FF",
                    textHex = "#F2ECE1",
                    numHex = "#FFB000",
                    numText = "RGB",
                ),
            ),
            FilmStock(
                index = 1007,
                key = EFFECT_KEY_SILKSCREEN,
                brand = "FX",
                name = "Silkscreen",
                fullName = "Silkscreen",
                process = "FX",
                kind = "GPU",
                group = "EFFECTS",
                desc = "4-colour hand-pulled poster print on archival paper with crisp dry-ink registration.",
                boxIso = 100,
                balanceKelvin = 5500,
                slide = false,
                ev = 0.0f,
                halation = 0f,
                halThr = 0.99f,
                halTintR = 1f,
                halTintG = 1f,
                halTintB = 1f,
                grain = 0f,
                grainSize = 1f,
                mono = false,
                monoMixR = 0f,
                monoMixG = 0f,
                monoMixB = 0f,
                source = "lumilith",
                state = "builtin",
                lookHash = 0L,
                lutFile = "",
                badge = FilmBadge(
                    bgHex = "#141414",
                    bandHex = "#D93626",
                    accentHex = "#C89B3C",
                    textHex = "#F2ECE1",
                    numHex = "#F2ECE1",
                    numText = "4CL",
                ),
            ),
        )
    }
}
