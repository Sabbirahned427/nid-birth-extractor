package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.util.Base64
import android.media.ExifInterface
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImagePreprocessor {

    private const val MAX_DECODE_DIMENSION = 2200
    private const val MIN_OCR_WIDTH = 1500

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

        // 4. Brightness, contrast, and optional OCR grayscale enhancement
        val output = Bitmap.createBitmap(targetBitmap.width, targetBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        if (adj.enhanceForOcr) {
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
        return output
    }

    fun bitmapToBase64DataUrl(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, baos)
        val bytes = baos.toByteArray()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/png;base64,$encoded"
    }
}
