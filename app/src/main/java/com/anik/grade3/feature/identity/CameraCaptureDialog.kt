package com.anik.grade3.feature.identity

import android.graphics.Bitmap
import android.graphics.RectF
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anik.grade3.core.image.ImageProcessor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Full-screen in-app CameraX capture dialog with:
 * - Tap to focus
 * - Flash toggle (Off / On / Auto)
 * - Front / back camera switch (enabled for personal photo)
 * - Card-shaped guide frame for ID cards (returns cropped bitmap matching the frame)
 * - Retake / Confirm review step
 */
@Composable
fun CameraCaptureDialog(
    title: String,
    isIdCard: Boolean,
    allowFrontCamera: Boolean,
    onCaptured: (File, RectF?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var lensFacing by remember {
        mutableIntStateOf(
            if (allowFrontCamera) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_BACK
        )
    }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var isCapturing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var capturedFile by remember { mutableStateOf<File?>(null) }
    var capturedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var focusRingPoint by remember { mutableStateOf<Offset?>(null) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

    LaunchedEffect(focusRingPoint) {
        if (focusRingPoint != null) {
            delay(900)
            focusRingPoint = null
        }
    }

    DisposableEffect(lensFacing, lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null
        future.addListener({
            runCatching {
                val provider = future.get()
                providerRef = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setFlashMode(flashMode)
                    .build()
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                cameraRef = camera
                imageCaptureRef = capture
                errorMessage = null
            }.onFailure { e ->
                errorMessage = "ক্যামেরা চালু করা যায়নি: ${e.message ?: "অজানা ত্রুটি"}"
            }
        }, executor)

        onDispose {
            runCatching { providerRef?.unbindAll() }
        }
    }

    LaunchedEffect(flashMode, imageCaptureRef) {
        imageCaptureRef?.flashMode = flashMode
    }

    fun computeCardGuideNormalized(size: IntSize): RectF? {
        if (!isIdCard || size.width <= 0 || size.height <= 0) return null
        val cardRatio = 1.586f // Standard ID card (85.6mm x 54mm)
        val w = size.width * 0.88f
        val h = (w / cardRatio).coerceAtMost(size.height * 0.62f)
        val adjustedW = h * cardRatio
        val left = (size.width - adjustedW) / 2f
        val top = (size.height - h) / 2f
        return RectF(
            (left / size.width).coerceIn(0f, 1f),
            (top / size.height).coerceIn(0f, 1f),
            ((left + adjustedW) / size.width).coerceIn(0f, 1f),
            ((top + h) / size.height).coerceIn(0f, 1f)
        )
    }

    fun takePhoto() {
        val capture = imageCaptureRef ?: return
        if (isCapturing) return
        isCapturing = true
        errorMessage = null
        val tempDir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(tempDir, "cap_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        runCatching {
                            val raw = ImageProcessor.decodeNormalizedFile(file, maxLongSidePx = 1600)
                            val guide = computeCardGuideNormalized(viewSize)
                            val preview = if (guide != null) {
                                val cropped = ImageProcessor.cropNormalized(raw, guide)
                                if (cropped !== raw) raw.recycle()
                                cropped
                            } else {
                                raw
                            }
                            capturedFile = file
                            capturedPreview = preview
                        }.onFailure { e ->
                            errorMessage = "ছবি প্রক্রিয়া করা যায়নি: ${e.message}"
                        }
                        isCapturing = false
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    errorMessage = "ছবি তোলা যায়নি: ${exception.message ?: "অজানা ত্রুটি"}"
                    isCapturing = false
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (capturedPreview != null && capturedFile != null) {
                // Review captured image before saving
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = capturedPreview!!.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.85f))
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                capturedPreview?.recycle()
                                capturedPreview = null
                                capturedFile?.delete()
                                capturedFile = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("আবার তুলুন", color = Color.White)
                        }
                        Button(
                            onClick = {
                                val file = capturedFile ?: return@Button
                                val guide = computeCardGuideNormalized(viewSize)
                                onCaptured(file, guide)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("নিশ্চিত করুন")
                        }
                    }
                }
            } else {
                // Live CameraX preview
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewSize = it }
                ) {
                    AndroidView(
                        factory = {
                            previewView.apply {
                                setOnTouchListener { v, event ->
                                    if (event.action == MotionEvent.ACTION_UP) {
                                        val factory = previewView.meteringPointFactory
                                        val point = factory.createPoint(event.x, event.y)
                                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()
                                        cameraRef?.cameraControl?.startFocusAndMetering(action)
                                        focusRingPoint = Offset(event.x, event.y)
                                        v.performClick()
                                    }
                                    true
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Card-shaped guide overlay for ID cards
                    if (isIdCard) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        ) {
                            drawRect(Color.Black.copy(alpha = 0.55f))
                            val cardRatio = 1.586f
                            val w = size.width * 0.88f
                            val h = (w / cardRatio).coerceAtMost(size.height * 0.62f)
                            val adjustedW = h * cardRatio
                            val left = (size.width - adjustedW) / 2f
                            val top = (size.height - h) / 2f
                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = Offset(left, top),
                                size = Size(adjustedW, h),
                                cornerRadius = CornerRadius(24f, 24f),
                                blendMode = BlendMode.Clear
                            )
                            drawRoundRect(
                                color = Color(0xFF2DD4BF),
                                topLeft = Offset(left, top),
                                size = Size(adjustedW, h),
                                cornerRadius = CornerRadius(24f, 24f),
                                style = Stroke(width = 5f)
                            )
                        }
                    }

                    // Tap-to-focus indicator ring
                    focusRingPoint?.let { pt ->
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color(0xFFFDE047),
                                radius = 44f,
                                center = pt,
                                style = Stroke(width = 4f)
                            )
                        }
                    }

                    // Top controls bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                        }
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row {
                            if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                IconButton(
                                    onClick = {
                                        flashMode = when (flashMode) {
                                            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                            else -> ImageCapture.FLASH_MODE_AUTO
                                        }
                                    }
                                ) {
                                    val icon = when (flashMode) {
                                        ImageCapture.FLASH_MODE_ON -> Icons.Outlined.FlashOn
                                        ImageCapture.FLASH_MODE_OFF -> Icons.Outlined.FlashOff
                                        else -> Icons.Outlined.FlashAuto
                                    }
                                    Icon(icon, contentDescription = "ফ্ল্যাশ", tint = Color.White)
                                }
                            }
                            if (allowFrontCamera) {
                                IconButton(
                                    onClick = {
                                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                            CameraSelector.LENS_FACING_FRONT
                                        } else {
                                            CameraSelector.LENS_FACING_BACK
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.Cameraswitch,
                                        contentDescription = "ক্যামেরা পরিবর্তন",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Guide hint & bottom shutter button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(vertical = 18.dp, horizontal = 16.dp)
                            .align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isIdCard) {
                            Text(
                                text = "আইডি কার্ডটি ফ্রেমের ভেতরে সোজা করে ধরুন • ফোকাস করতে ট্যাপ করুন",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "ফোকাস করতে স্ক্রিনে ট্যাপ করুন",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        errorMessage?.let { msg ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = msg,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Box(contentAlignment = Alignment.Center) {
                            Button(
                                onClick = { takePhoto() },
                                enabled = !isCapturing,
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp)
                            ) {
                                if (isCapturing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Text("তুলুন")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                }
            }
        }
    }
}
