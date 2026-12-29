package com.anik.grade3.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.anik.grade3.data.dao.IdentityProfileDao
import com.anik.grade3.data.entity.IdentityProfileEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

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
     * Copies a picked image URI into app-private storage (compressed JPEG, max 1600px)
     * so images remain private, offline, and excluded from cloud backups.
     */
    suspend fun savePrivateImage(sourceUri: Uri, targetName: String): String =
        withContext(Dispatchers.IO) {
            val outFile = File(identityDir, "$targetName.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val raw = BitmapFactory.decodeStream(input)
                    ?: error("ছবি পড়া যায়নি")
                val scaled = scaleDown(raw, maxSide = 1600)
                FileOutputStream(outFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                if (scaled !== raw) raw.recycle()
                scaled.recycle()
            } ?: error("ছবি খোলা যায়নি")
            outFile.absolutePath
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
            var sample = 1
            while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = maxOf(w, h)
        if (largest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / largest.toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
