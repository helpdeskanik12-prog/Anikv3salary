package com.anik.grade3.feature.identity

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Full-screen zoomable image preview dialog.
 */
@Composable
fun FullScreenImageDialog(
    title: String,
    bitmap: Bitmap,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) offset + pan else Offset.Zero
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                }
            }
        }
    }
}

/**
 * Lightweight offline crop dialog with adjustable edge sliders so the user can trim
 * any photo without third-party cropping dependencies or network access.
 */
@Composable
fun ImageCropDialog(
    title: String,
    bitmap: Bitmap,
    onApplyCrop: (RectF) -> Unit,
    onDismiss: () -> Unit
) {
    var left by remember { mutableFloatStateOf(0.05f) }
    var right by remember { mutableFloatStateOf(0.95f) }
    var top by remember { mutableFloatStateOf(0.05f) }
    var bottom by remember { mutableFloatStateOf(0.95f) }

    val aspect = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2.5f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ক্রপ: $title", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন")
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.aspectRatio(aspect)) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val l = left * size.width
                        val r = right * size.width
                        val t = top * size.height
                        val b = bottom * size.height
                        // Dim outside area
                        drawRect(Color.Black.copy(alpha = 0.5f), Offset(0f, 0f), Size(size.width, t))
                        drawRect(Color.Black.copy(alpha = 0.5f), Offset(0f, b), Size(size.width, size.height - b))
                        drawRect(Color.Black.copy(alpha = 0.5f), Offset(0f, t), Size(l, b - t))
                        drawRect(Color.Black.copy(alpha = 0.5f), Offset(r, t), Size(size.width - r, b - t))
                        // Highlight crop rect
                        drawRect(
                            color = Color(0xFF2DD4BF),
                            topLeft = Offset(l, t),
                            size = Size(r - l, b - t),
                            style = Stroke(width = 4f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("বাম (${(left * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = left,
                    onValueChange = { left = it.coerceIn(0f, right - 0.15f) },
                    valueRange = 0f..0.85f
                )
                Text("ডান (${(right * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = right,
                    onValueChange = { right = it.coerceIn(left + 0.15f, 1f) },
                    valueRange = 0.15f..1f
                )
                Text("উপর (${(top * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = top,
                    onValueChange = { top = it.coerceIn(0f, bottom - 0.15f) },
                    valueRange = 0f..0.85f
                )
                Text("নিচ (${(bottom * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = bottom,
                    onValueChange = { bottom = it.coerceIn(top + 0.15f, 1f) },
                    valueRange = 0.15f..1f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("বাতিল")
                }
                Button(
                    onClick = { onApplyCrop(RectF(left, top, right, bottom)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("ক্রপ প্রয়োগ করুন")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
