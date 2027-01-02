package com.anik.grade3.core.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Resize and target byte-size presets for identity images.
 */
data class ImageResizePreset(
    val maxLongSidePx: Int,
    val maxBytes: Int,
    val minQuality: Int = 75
) {
    companion object {
        val ID_CARD = ImageResizePreset(maxLongSidePx = 2000, maxBytes = 600 * 1024, minQuality = 75)
        val PROFILE_PHOTO = ImageResizePreset(maxLongSidePx = 800, maxBytes = 200 * 1024, minQuality = 75)
        val COMPANY_LOGO = ImageResizePreset(maxLongSidePx = 600, maxBytes = 150 * 1024, minQuality = 75)
    }
}

/**
 * Offline image decoding, EXIF normalization, cropping, rotation, and adaptive JPEG compression.
 * Runs strictly on Dispatchers.IO and downsamples before decoding to avoid OOM on large gallery photos.
 */
object ImageProcessor {

    /**
     * Decodes a [Uri] (JPG, PNG, WebP, HEIC) with downsampling and EXIF rotation applied.
     * Never upscales smaller images.
     */
    suspend fun decodeNormalizedBitmap(
        context: Context,
        uri: Uri,
        maxLongSidePx: Int
    ): Bitmap = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                return@withContext ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > maxLongSidePx) {
                        val ratio = maxLongSidePx.toFloat() / largest.toFloat()
                        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
                        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }
        }
        decodeWithBitmapFactory(context, uri, maxLongSidePx)
    }

    /**
     * Decodes a local [File] with downsampling and EXIF rotation applied.
     */
    suspend fun decodeNormalizedFile(
        file: File,
        maxLongSidePx: Int
    ): Bitmap = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxLongSidePx)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts)
            ?: error("ছবি পড়া যায়নি")
        val orientation = readExifOrientationFromFile(file)
        val rotated = applyExifOrientation(raw, orientation)
        val scaled = scaleDownIfNeeded(rotated, maxLongSidePx)
        if (scaled !== rotated && rotated !== raw) rotated.recycle()
        if (scaled !== raw && rotated === raw) raw.recycle()
        scaled
    }

    /**
     * Crops a bitmap using normalized coordinates (0f..1f).
     */
    fun cropNormalized(bitmap: Bitmap, cropRect: RectF): Bitmap {
        val left = (cropRect.left.coerceIn(0f, 1f) * bitmap.width).roundToInt()
            .coerceIn(0, bitmap.width - 1)
        val top = (cropRect.top.coerceIn(0f, 1f) * bitmap.height).roundToInt()
            .coerceIn(0, bitmap.height - 1)
        val right = (cropRect.right.coerceIn(0f, 1f) * bitmap.width).roundToInt()
            .coerceIn(left + 1, bitmap.width)
        val bottom = (cropRect.bottom.coerceIn(0f, 1f) * bitmap.height).roundToInt()
            .coerceIn(top + 1, bitmap.height)
        return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
    }

    /**
     * Rotates a bitmap clockwise by [degrees] (e.g., 90f, 180f, 270f).
     */
    fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val normalized = ((degrees % 360f) + 360f) % 360f
        if (normalized == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(normalized) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Compresses [bitmap] to JPEG within [preset].maxLongSidePx and [preset].maxBytes.
     * Steps quality down (90 -> 85 -> 80 -> 75, never below [preset].minQuality).
     * If still above target byte size, scales dimensions down by 10% and retries.
     * Never upscales.
     */
    suspend fun compressAndSave(
        bitmap: Bitmap,
        outputFile: File,
        preset: ImageResizePreset
    ): File = withContext(Dispatchers.IO) {
        outputFile.parentFile?.mkdirs()
        var current = scaleDownIfNeeded(bitmap, preset.maxLongSidePx)
        var ownsCurrent = current !== bitmap
        val minSide = 240
        var bestBytes: ByteArray? = null

        try {
            while (true) {
                var quality = 90
                var fits = false
                while (quality >= preset.minQuality) {
                    val baos = ByteArrayOutputStream()
                    current.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    val bytes = baos.toByteArray()
                    bestBytes = bytes
                    if (bytes.size <= preset.maxBytes) {
                        fits = true
                        break
                    }
                    quality -= 5
                }
                if (fits) break

                val longest = maxOf(current.width, current.height)
                if (longest <= minSide) break

                val nextMax = (longest * 0.88f).roundToInt().coerceAtLeast(minSide)
                val smaller = scaleDownIfNeeded(current, nextMax)
                if (smaller === current) break
                if (ownsCurrent) current.recycle()
                current = smaller
                ownsCurrent = true
            }

            FileOutputStream(outputFile).use { out ->
                out.write(bestBytes ?: error("ছবি সংরক্ষণ করা যায়নি"))
            }
            outputFile
        } finally {
            if (ownsCurrent && !current.isRecycled) {
                current.recycle()
            }
        }
    }

    /**
     * Pure helper to compute power-of-two sample size for BitmapFactory decoding.
     */
    fun calculateInSampleSize(width: Int, height: Int, maxLongSidePx: Int): Int {
        var sample = 1
        if (width <= 0 || height <= 0 || maxLongSidePx <= 0) return sample
        while ((width / (sample * 2)) >= maxLongSidePx && (height / (sample * 2)) >= maxLongSidePx) {
            sample *= 2
        }
        // Also ensure neither dimension is wildly above maxLongSidePx
        while ((width / sample) > maxLongSidePx * 2 || (height / sample) > maxLongSidePx * 2) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    /**
     * Never upscales: returns the same bitmap if its longest side is already <= maxLongSidePx.
     */
    fun scaleDownIfNeeded(bitmap: Bitmap, maxLongSidePx: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = maxOf(w, h)
        if (largest <= maxLongSidePx || largest <= 0) return bitmap
        val ratio = maxLongSidePx.toFloat() / largest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun decodeWithBitmapFactory(
        context: Context,
        uri: Uri,
        maxLongSidePx: Int
    ): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: error("ছবি খোলা যায়নি")

        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxLongSidePx)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        } ?: error("ছবি পড়া যায়নি")

        val orientation = readExifOrientationFromUri(context, uri)
        val rotated = applyExifOrientation(raw, orientation)
        val scaled = scaleDownIfNeeded(rotated, maxLongSidePx)
        if (scaled !== rotated && rotated !== raw) rotated.recycle()
        if (scaled !== raw && rotated === raw) raw.recycle()
        return scaled
    }

    private fun readExifOrientationFromUri(context: Context, uri: Uri): Int = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun readExifOrientationFromFile(file: File): Int = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (transformed !== bitmap) bitmap.recycle()
            transformed
        }.getOrDefault(bitmap)
    }
}
