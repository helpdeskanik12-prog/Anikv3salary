package com.anik.grade3.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.net.Uri
import com.anik.grade3.core.image.ImageProcessor
import com.anik.grade3.core.image.ImageResizePreset
import com.anik.grade3.data.dao.IdentityProfileDao
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.feature.identity.OfflineIdCardOcr
import com.anik.grade3.feature.identity.ParsedIdCard
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ProcessedImageResult(
    val savedPath: String,
    val ocrResult: ParsedIdCard? = null,
    val ocrPreviewBitmap: Bitmap? = null,
    val fileSizeBytes: Long = 0L
)

@Singleton
class IdentityRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: IdentityProfileDao
) {
    private val identityDir: File
        get() = File(context.filesDir, "identity").apply { mkdirs() }

    val profileFlow: Flow<IdentityProfileEntity> = dao.observeProfile()
        .map { it ?: IdentityProfileEntity() }

    suspend fun getProfile(): IdentityProfileEntity =
        dao.getProfile() ?: IdentityProfileEntity()

    suspend fun saveProfile(profile: IdentityProfileEntity) {
        dao.upsertProfile(profile.copy(id = 1))
    }

    /**
     * Decodes a gallery [Uri] with downsampling and EXIF rotation fix on Dispatchers.IO.
     * If [runOcr] is true, runs offline OCR on the high-res bitmap BEFORE compression.
     * Then compresses using [preset] into app-private storage, replacing [oldPath].
     */
    suspend fun savePrivateImageFromUri(
        sourceUri: Uri,
        fileKey: String,
        preset: ImageResizePreset,
        oldPath: String,
        runOcr: Boolean
    ): ProcessedImageResult = withContext(Dispatchers.IO) {
        val decodeMax = if (runOcr) maxOf(preset.maxLongSidePx, 2400) else preset.maxLongSidePx
        val highRes = ImageProcessor.decodeNormalizedBitmap(context, sourceUri, decodeMax)
        try {
            processAndPersist(highRes, fileKey, preset, oldPath, runOcr)
        } finally {
            // Preview bitmap returned for OCR dialog stays alive if created separately
        }
    }

    /**
     * Decodes a CameraX captured [File], optionally crops to the card guide frame,
     * runs offline OCR on the high-res bitmap BEFORE compression, then saves compressed JPEG.
     */
    suspend fun savePrivateImageFromFile(
        sourceFile: File,
        fileKey: String,
        preset: ImageResizePreset,
        oldPath: String,
        cropRect: RectF?,
        runOcr: Boolean
    ): ProcessedImageResult = withContext(Dispatchers.IO) {
        val decodeMax = if (runOcr) maxOf(preset.maxLongSidePx, 2400) else preset.maxLongSidePx
        val decoded = ImageProcessor.decodeNormalizedFile(sourceFile, decodeMax)
        val working = if (cropRect != null) {
            val cropped = ImageProcessor.cropNormalized(decoded, cropRect)
            if (cropped !== decoded) decoded.recycle()
            cropped
        } else {
            decoded
        }
        runCatching { sourceFile.delete() }
        processAndPersist(working, fileKey, preset, oldPath, runOcr)
    }

    /**
     * Rotates an existing private image 90 degrees clockwise and re-saves within [preset].
     */
    suspend fun rotatePrivateImage(
        currentPath: String,
        fileKey: String,
        preset: ImageResizePreset
    ): String = withContext(Dispatchers.IO) {
        val file = File(currentPath)
        require(file.exists()) { "ছবি খুঁজে পাওয়া যায়নি" }
        val decoded = ImageProcessor.decodeNormalizedFile(file, preset.maxLongSidePx)
        val rotated = ImageProcessor.rotateBitmap(decoded, 90f)
        if (rotated !== decoded) decoded.recycle()
        val outFile = File(identityDir, "${fileKey}_${System.currentTimeMillis()}.jpg")
        ImageProcessor.compressAndSave(rotated, outFile, preset)
        rotated.recycle()
        deletePrivateImage(currentPath)
        outFile.absolutePath
    }

    /**
     * Crops an existing private image with normalized coordinates and re-saves within [preset].
     */
    suspend fun cropPrivateImage(
        currentPath: String,
        fileKey: String,
        cropRect: RectF,
        preset: ImageResizePreset
    ): String = withContext(Dispatchers.IO) {
        val file = File(currentPath)
        require(file.exists()) { "ছবি খুঁজে পাওয়া যায়নি" }
        val decoded = ImageProcessor.decodeNormalizedFile(file, maxOf(preset.maxLongSidePx, 2000))
        val cropped = ImageProcessor.cropNormalized(decoded, cropRect)
        if (cropped !== decoded) decoded.recycle()
        val outFile = File(identityDir, "${fileKey}_${System.currentTimeMillis()}.jpg")
        ImageProcessor.compressAndSave(cropped, outFile, preset)
        cropped.recycle()
        deletePrivateImage(currentPath)
        outFile.absolutePath
    }

    private suspend fun processAndPersist(
        highRes: Bitmap,
        fileKey: String,
        preset: ImageResizePreset,
        oldPath: String,
        runOcr: Boolean
    ): ProcessedImageResult {
        var ocrResult: ParsedIdCard? = null
        var ocrPreview: Bitmap? = null
        if (runOcr) {
            ocrResult = OfflineIdCardOcr.recognize(context, highRes)
            ocrPreview = ImageProcessor.scaleDownIfNeeded(highRes, 1000).let { scaled ->
                if (scaled === highRes) highRes.copy(Bitmap.Config.ARGB_8888, false) else scaled
            }
        }
        val outFile = File(identityDir, "${fileKey}_${System.currentTimeMillis()}.jpg")
        ImageProcessor.compressAndSave(highRes, outFile, preset)
        if (!highRes.isRecycled) highRes.recycle()
        if (oldPath.isNotBlank() && oldPath != outFile.absolutePath) {
            deletePrivateImage(oldPath)
        }
        return ProcessedImageResult(
            savedPath = outFile.absolutePath,
            ocrResult = ocrResult,
            ocrPreviewBitmap = ocrPreview,
            fileSizeBytes = outFile.length()
        )
    }

    suspend fun deletePrivateImage(path: String) = withContext(Dispatchers.IO) {
        if (path.isNotBlank()) {
            runCatching { File(path).delete() }
        }
    }

    fun loadBitmap(path: String, maxSide: Int = 800): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val sample = ImageProcessor.calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()
    }
}
