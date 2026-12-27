package com.lumilith.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Blend modes available for Double Exposure captures.
 */
enum class DoubleExposureBlend(val label: String) {
    SCREEN("SCREEN"),
    AVERAGE("AVG"),
    ADD("ADD"),
}

/**
 * Handles ghost-overlay preview decoding and full-resolution double exposure compositing.
 */
object DoubleExposureHelper {

    /** Decode a lightweight RGB bitmap for live translucent viewfinder ghost overlay. */
    fun decodeGhostPreview(file: File, maxDim: Int = 960): Bitmap? = runCatching {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val longest = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    /**
     * Composites [frame1File] and [frame2File] pixel-by-pixel using [blendMode] and writes
     * a high-quality JPEG to [outFile]. Copies orientation tag from [frame2File] when available.
     */
    fun blendJpegs(
        frame1File: File,
        frame2File: File,
        outFile: File,
        blendMode: DoubleExposureBlend,
        jpegQuality: Int = 95,
    ): Pair<Int, Int>? = runCatching {
        val opts1 = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp1Raw = BitmapFactory.decodeFile(frame1File.absolutePath, opts1) ?: return null
        val opts2 = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp2 = BitmapFactory.decodeFile(frame2File.absolutePath, opts2) ?: run {
            bmp1Raw.recycle()
            return null
        }

        val targetW = bmp2.width
        val targetH = bmp2.height
        val bmp1 = if (bmp1Raw.width != targetW || bmp1Raw.height != targetH) {
            Bitmap.createScaledBitmap(bmp1Raw, targetW, targetH, true).also {
                if (it !== bmp1Raw) bmp1Raw.recycle()
            }
        } else {
            bmp1Raw
        }

        val outBmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val row1 = IntArray(targetW)
        val row2 = IntArray(targetW)
        val outRow = IntArray(targetW)

        for (y in 0 until targetH) {
            bmp1.getPixels(row1, 0, targetW, 0, y, targetW, 1)
            bmp2.getPixels(row2, 0, targetW, 0, y, targetW, 1)
            when (blendMode) {
                DoubleExposureBlend.SCREEN -> {
                    for (x in 0 until targetW) {
                        val c1 = row1[x]
                        val c2 = row2[x]
                        val r1 = (c1 shr 16) and 0xFF
                        val g1 = (c1 shr 8) and 0xFF
                        val b1 = c1 and 0xFF
                        val r2 = (c2 shr 16) and 0xFF
                        val g2 = (c2 shr 8) and 0xFF
                        val b2 = c2 and 0xFF
                        val r = 255 - ((255 - r1) * (255 - r2) + 127) / 255
                        val g = 255 - ((255 - g1) * (255 - g2) + 127) / 255
                        val b = 255 - ((255 - b1) * (255 - b2) + 127) / 255
                        outRow[x] = Color.rgb(r, g, b)
                    }
                }
                DoubleExposureBlend.AVERAGE -> {
                    for (x in 0 until targetW) {
                        val c1 = row1[x]
                        val c2 = row2[x]
                        val r = (((c1 shr 16) and 0xFF) + ((c2 shr 16) and 0xFF) + 1) shr 1
                        val g = (((c1 shr 8) and 0xFF) + ((c2 shr 8) and 0xFF) + 1) shr 1
                        val b = ((c1 and 0xFF) + (c2 and 0xFF) + 1) shr 1
                        outRow[x] = Color.rgb(r, g, b)
                    }
                }
                DoubleExposureBlend.ADD -> {
                    for (x in 0 until targetW) {
                        val c1 = row1[x]
                        val c2 = row2[x]
                        val r = min(255, ((c1 shr 16) and 0xFF) + (((c2 shr 16) and 0xFF) * 0.9f).roundToInt())
                        val g = min(255, ((c1 shr 8) and 0xFF) + (((c2 shr 8) and 0xFF) * 0.9f).roundToInt())
                        val b = min(255, (c1 and 0xFF) + (((c2 and 0xFF) * 0.9f).roundToInt()))
                        outRow[x] = Color.rgb(r, g, b)
                    }
                }
            }
            outBmp.setPixels(outRow, 0, targetW, 0, y, targetW, 1)
        }

        bmp1.recycle()
        bmp2.recycle()

        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            outBmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality, fos)
        }
        outBmp.recycle()

        // Preserve EXIF orientation from Frame 2
        runCatching {
            val srcExif = ExifInterface(frame2File.absolutePath)
            val orientation = srcExif.getAttribute(ExifInterface.TAG_ORIENTATION)
            if (orientation != null) {
                ExifInterface(outFile.absolutePath).apply {
                    setAttribute(ExifInterface.TAG_ORIENTATION, orientation)
                    saveAttributes()
                }
            }
        }
        targetW to targetH
    }.getOrNull()
}
