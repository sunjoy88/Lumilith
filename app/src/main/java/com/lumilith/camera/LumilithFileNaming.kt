package com.lumilith.camera

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates short, sortable capture filenames with the Lumilith prefix:
 * - Photo: `LUM_P_YYMMDDHHmmss.jpg` / `.dng` (e.g. `LUM_P_25122006135043.jpg`)
 * - Video: `LUM_V_YYMMDDHHmmss.mp4` (e.g. `LUM_V_25122006135043.mp4`)
 */
object LumilithFileNaming {
    const val PREFIX_PHOTO = "LUM_P_"
    const val PREFIX_VIDEO = "LUM_V_"
    private const val STAMP_PATTERN = "yyMMddHHmmss"

    fun timestampToken(timestampMs: Long): String {
        val formatter = SimpleDateFormat(STAMP_PATTERN, Locale.US)
        return formatter.format(Date(timestampMs))
    }

    fun photoStem(timestampMs: Long): String = "$PREFIX_PHOTO${timestampToken(timestampMs)}"

    fun videoStem(timestampMs: Long): String = "$PREFIX_VIDEO${timestampToken(timestampMs)}"

    fun photoFileName(timestampMs: Long, extension: String, suffix: String = ""): String {
        val ext = extension.trimStart('.').lowercase(Locale.US)
        return "${photoStem(timestampMs)}$suffix.$ext"
    }

    fun videoFileName(timestampMs: Long, extension: String = "mp4", suffix: String = ""): String {
        val ext = extension.trimStart('.').lowercase(Locale.US)
        return "${videoStem(timestampMs)}$suffix.$ext"
    }

    /** Returns a non-colliding file inside [dir], appending `_2`, `_3`, ... only if needed. */
    fun uniqueFile(dir: File, stem: String, extension: String): File {
        val ext = extension.trimStart('.').lowercase(Locale.US)
        var candidate = File(dir, "$stem.$ext")
        var idx = 2
        while (candidate.exists()) {
            candidate = File(dir, "${stem}_$idx.$ext")
            idx++
        }
        return candidate
    }

    /** Parses a `LUM_P_YYMMDDHHmmss` or `LUM_V_YYMMDDHHmmss` stem back into epoch milliseconds. */
    fun parseTimestampFromName(displayName: String): Long? {
        val stem = displayName.substringBeforeLast('.')
        val body = when {
            stem.startsWith(PREFIX_PHOTO, ignoreCase = true) -> stem.substring(PREFIX_PHOTO.length)
            stem.startsWith(PREFIX_VIDEO, ignoreCase = true) -> stem.substring(PREFIX_VIDEO.length)
            else -> return null
        }
        val digits = body.take(12)
        if (digits.length != 12 || !digits.all(Char::isDigit)) return null
        return runCatching {
            SimpleDateFormat(STAMP_PATTERN, Locale.US).parse(digits)?.time
        }.getOrNull()
    }
}
