package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImagePreprocessor {

    private const val MAX_DECODE_DIMENSION = 2200
    private const val MIN_OCR_WIDTH = 1600

    fun decodeUriWithExif(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while ((origW / sampleSize) > MAX_DECODE_DIMENSION || (origH / sampleSize) > MAX_DECODE_DIMENSION) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val exifMatrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> exifMatrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> exifMatrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> exifMatrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> exifMatrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> exifMatrix.postScale(1f, -1f)
        }

        return if (!exifMatrix.isIdentity) {
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true)
            if (rotated != decoded) decoded.recycle()
            rotated
        } else {
            decoded
        }
    }

    fun applyAdjustments(source: Bitmap, adj: ImageAdjustments, forOcrExecution: Boolean = false): Bitmap {
        // 1. Rotate
        val rotated = if (adj.rotationDegrees % 360 != 0) {
            val m = Matrix().apply { postRotate((adj.rotationDegrees % 360).toFloat()) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
        } else {
            source
        }

        // 2. Crop
        val left = (adj.cropLeftFrac.coerceIn(0f, 0.95f) * rotated.width).roundToInt()
        val top = (adj.cropTopFrac.coerceIn(0f, 0.95f) * rotated.height).roundToInt()
        val right = (adj.cropRightFrac.coerceIn(0.05f, 1f) * rotated.width).roundToInt()
        val bottom = (adj.cropBottomFrac.coerceIn(0.05f, 1f) * rotated.height).roundToInt()

        val cropW = max(20, right - left)
        val cropH = max(20, bottom - top)
        val safeLeft = min(left, rotated.width - cropW).coerceAtLeast(0)
        val safeTop = min(top, rotated.height - cropH).coerceAtLeast(0)

        val cropped = if (adj.hasCrop) {
            Bitmap.createBitmap(rotated, safeLeft, safeTop, cropW, cropH)
        } else {
            rotated
        }
        if (rotated !== source && cropped !== rotated) {
            rotated.recycle()
        }

        // 3. Upscale low-resolution documents when preparing for OCR
        val targetBitmap = if (forOcrExecution && adj.enhanceForOcr && cropped.width < MIN_OCR_WIDTH) {
            val scale = (MIN_OCR_WIDTH.toFloat() / cropped.width.toFloat()).coerceAtMost(2.5f)
            val newW = (cropped.width * scale).roundToInt()
            val newH = (cropped.height * scale).roundToInt()
            val scaled = Bitmap.createScaledBitmap(cropped, newW, newH, true)
            if (cropped !== source) cropped.recycle()
            scaled
        } else {
            cropped
        }

        // 4. Brightness, contrast, and optional grayscale OCR contrast stretch
        val output = Bitmap.createBitmap(targetBitmap.width, targetBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        if (adj.enhanceForOcr || adj.photocopyThresholdSharpen) {
            cm.setSaturation(0f)
        }

        val c = adj.contrast.coerceIn(0.5f, 2.5f)
        val b = adj.brightness.coerceIn(-100f, 100f)
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        cm.postConcat(contrastMatrix)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(targetBitmap, 0f, 0f, paint)

        if (targetBitmap !== source) {
            targetBitmap.recycle()
        }

        if (forOcrExecution && adj.enhanceForOcr) {
            applyAdaptiveHistogramStretch(output)
        }
        if (adj.photocopyThresholdSharpen) {
            applySharpenAndPhotocopyThreshold(output)
        }
        return output
    }

    private fun applySharpenAndPhotocopyThreshold(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3) return
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)

        var lumSum = 0L
        for (p in src) {
            lumSum += (p and 0xFF)
        }
        val meanLum = (lumSum / src.size).toInt()
        val highCutoff = (meanLum + 18).coerceIn(135, 225)
        val lowCutoff = (meanLum - 48).coerceIn(30, 130)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val center = src[idx] and 0xFF
                val sharpened = if (x in 1 until (w - 1) && y in 1 until (h - 1)) {
                    val top = src[(y - 1) * w + x] and 0xFF
                    val bot = src[(y + 1) * w + x] and 0xFF
                    val left = src[y * w + (x - 1)] and 0xFF
                    val right = src[y * w + (x + 1)] and 0xFF
                    // Gentle 3x3 unsharp enhancement preserving Bengali diacritics
                    ((5 * center - top - bot - left - right + center) / 2).coerceIn(0, 255)
                } else {
                    center
                }

                // Soft photocopy thresholding: clean faded background to white, deepen ink
                val outLum = when {
                    sharpened >= highCutoff -> 255
                    sharpened <= lowCutoff -> (sharpened * 0.45f).roundToInt().coerceIn(0, 255)
                    else -> {
                        val t = (sharpened - lowCutoff).toFloat() / (highCutoff - lowCutoff).coerceAtLeast(1)
                        (lowCutoff * 0.45f + t * (255f - lowCutoff * 0.45f)).roundToInt().coerceIn(0, 255)
                    }
                }
                dst[idx] = (0xFF shl 24) or (outLum shl 16) or (outLum shl 8) or outLum
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }

    private fun applyAdaptiveHistogramStretch(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var minLum = 255
        var maxLum = 0
        // Sample every 2nd pixel for fast min/max luminance estimation
        var i = 0
        while (i < pixels.size) {
            val lum = pixels[i] and 0xFF
            if (lum < minLum) minLum = lum
            if (lum > maxLum) maxLum = lum
            i += 2
        }

        val range = maxLum - minLum
        if (range in 35..235) {
            val scale = 255f / range.toFloat()
            for (idx in pixels.indices) {
                val p = pixels[idx]
                val lum = p and 0xFF
                val stretched = ((lum - minLum) * scale).roundToInt().coerceIn(0, 255)
                pixels[idx] = (0xFF shl 24) or (stretched shl 16) or (stretched shl 8) or stretched
            }
            bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun bitmapToBase64DataUrl(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, baos)
        val bytes = baos.toByteArray()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/png;base64,$encoded"
    }
}
