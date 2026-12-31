package com.anik.grade3.feature.identity

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

/**
 * Strictly offline OCR runner combining:
 * 1. Bundled ML Kit Latin Text Recognition (fast & accurate for English ID cards)
 * 2. Tesseract4Android with bundled `ben+eng` tessdata assets (offline Bengali + English)
 *
 * Always run on the high-resolution bitmap BEFORE JPEG compression.
 */
object OfflineIdCardOcr {

    suspend fun recognize(context: Context, highResBitmap: Bitmap): ParsedIdCard =
        withContext(Dispatchers.IO) {
            val combinedLines = mutableListOf<String>()
            val engines = mutableListOf<String>()

            // 1. ML Kit bundled Latin OCR (completely on-device)
            val mlKitLines = runCatching { runMlKitLatin(highResBitmap) }.getOrDefault(emptyList())
            if (mlKitLines.isNotEmpty()) {
                engines.add("ML Kit (English)")
                combinedLines.addAll(mlKitLines)
            }

            // 2. Tesseract offline ben+eng OCR
            val tessLines = runCatching { runTesseractBenEng(context, highResBitmap) }.getOrDefault(emptyList())
            if (tessLines.isNotEmpty()) {
                engines.add("Tesseract (ben+eng)")
                combinedLines.addAll(tessLines)
            }

            IdCardTextParser.parse(
                rawLines = combinedLines,
                enginesUsed = engines.joinToString(" + ").ifBlank { "অফলাইন OCR" }
            )
        }

    private suspend fun runMlKitLatin(bitmap: Bitmap): List<String> =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val lines = visionText.textBlocks.flatMap { block ->
                        block.lines.map { it.text }
                    }
                    recognizer.close()
                    if (cont.isActive) cont.resume(lines)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    private fun runTesseractBenEng(context: Context, bitmap: Bitmap): List<String> {
        val dataDir = ensureTessDataCopied(context) ?: return emptyList()
        val tess = TessBaseAPI()
        return try {
            val initialized = tess.init(dataDir.absolutePath, "ben+eng")
            if (!initialized) return emptyList()
            tess.setImage(bitmap)
            val text = tess.utF8Text.orEmpty()
            text.lines().map { it.trim() }.filter { it.isNotBlank() }
        } finally {
            runCatching { tess.recycle() }
        }
    }

    /**
     * Copies bundled `assets/tessdata/ben.traineddata` and `eng.traineddata`
     * into app-private `filesDir/tessdata/` once so Tesseract can read them from disk.
     */
    private fun ensureTessDataCopied(context: Context): File? {
        val rootDir = File(context.filesDir, "tesseract")
        val tessDir = File(rootDir, "tessdata").apply { mkdirs() }
        val models = listOf("ben.traineddata", "eng.traineddata")
        return runCatching {
            models.forEach { fileName ->
                val outFile = File(tessDir, fileName)
                if (!outFile.exists() || outFile.length() == 0L) {
                    context.assets.open("tessdata/$fileName").use { input ->
                        FileOutputStream(outFile).use { out ->
                            input.copyTo(out)
                        }
                    }
                }
            }
            rootDir
        }.getOrNull()
    }
}
