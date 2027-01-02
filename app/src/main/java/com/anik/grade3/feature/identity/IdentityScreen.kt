package com.anik.grade3.feature.identity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.AlertDialog
import com.anik.grade3.core.ui.components.Button
import com.anik.grade3.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun IdentityScreen(
    viewModel: IdentityViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.profile

    var activeGallerySlot by remember { mutableStateOf<IdentityImageSlot?>(null) }
    var pendingCameraSlot by remember { mutableStateOf<IdentityImageSlot?>(null) }
    var activeCameraSlot by remember { mutableStateOf<IdentityImageSlot?>(null) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }

    var fullScreenImage by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }
    var cropTarget by remember { mutableStateOf<Pair<IdentityImageSlot, Bitmap>?>(null) }
    var showAddFieldDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activeGallerySlot
        if (uri != null && slot != null) {
            viewModel.pickImage(slot, uri)
        }
        activeGallerySlot = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val slot = pendingCameraSlot
        pendingCameraSlot = null
        if (granted && slot != null) {
            activeCameraSlot = slot
        } else {
            showPermissionDeniedDialog = true
        }
    }

    fun launchGallery(slot: IdentityImageSlot) {
        activeGallerySlot = slot
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchCamera(slot: IdentityImageSlot) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            activeCameraSlot = slot
        } else {
            pendingCameraSlot = slot
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "সব তথ্য ও ছবি শুধু আপনার ফোনেই গোপন স্টোরেজে থাকে (ক্লাউড ব্যাকআপ বন্ধ, ইন্টারনেট নেই)। এই তথ্য স্বয়ংক্রিয়ভাবে আপনার পে স্লিপে যুক্ত হবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Company Name & Optional Logo at the very TOP (single source reusing profile.factory)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("কোম্পানির তথ্য", style = MaterialTheme.typography.titleMedium)
                TextFieldItem(
                    label = "কোম্পানির নাম",
                    value = profile.factory
                ) { v ->
                    viewModel.updateProfile { copy(factory = v) }
                }
                if (profile.factory.isBlank()) {
                    Text(
                        text = "কোম্পানির নাম যোগ করুন — এটি পে স্লিপের উপরে বড় শিরোনাম হিসেবে দেখাবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ImageSlotCard(
                    title = "কোম্পানির লোগো (ঐচ্ছিক)",
                    imagePath = profile.logoPath,
                    heightDp = 96,
                    loadBitmap = { viewModel.loadBitmap(it, 600) },
                    onCamera = { launchCamera(IdentityImageSlot.COMPANY_LOGO) },
                    onGallery = { launchGallery(IdentityImageSlot.COMPANY_LOGO) },
                    onRotate = { viewModel.rotateImage(IdentityImageSlot.COMPANY_LOGO) },
                    onCrop = { bmp -> cropTarget = IdentityImageSlot.COMPANY_LOGO to bmp },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.COMPANY_LOGO) },
                    onFullScreen = { bmp -> fullScreenImage = "কোম্পানির লোগো" to bmp }
                )
            }
        }

        // Processing banner
        if (state.isProcessingImage) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = state.processingLabel.ifBlank { "ছবি প্রসেস করা হচ্ছে..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Photos section
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("ছবি ও আইডি কার্ড", style = MaterialTheme.typography.titleMedium)

                ImageSlotCard(
                    title = "ব্যক্তিগত ছবি (পে স্লিপে দেখাবে)",
                    imagePath = profile.photoPath,
                    heightDp = 150,
                    loadBitmap = { viewModel.loadBitmap(it, 800) },
                    onCamera = { launchCamera(IdentityImageSlot.PROFILE_PHOTO) },
                    onGallery = { launchGallery(IdentityImageSlot.PROFILE_PHOTO) },
                    onRotate = { viewModel.rotateImage(IdentityImageSlot.PROFILE_PHOTO) },
                    onCrop = { bmp -> cropTarget = IdentityImageSlot.PROFILE_PHOTO to bmp },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.PROFILE_PHOTO) },
                    onFullScreen = { bmp -> fullScreenImage = "ব্যক্তিগত ছবি" to bmp }
                )

                ImageSlotCard(
                    title = "আইডি কার্ড — সামনের দিক",
                    imagePath = profile.idFrontPath,
                    heightDp = 170,
                    loadBitmap = { viewModel.loadBitmap(it, 1200) },
                    onCamera = { launchCamera(IdentityImageSlot.ID_FRONT) },
                    onGallery = { launchGallery(IdentityImageSlot.ID_FRONT) },
                    onRotate = { viewModel.rotateImage(IdentityImageSlot.ID_FRONT) },
                    onCrop = { bmp -> cropTarget = IdentityImageSlot.ID_FRONT to bmp },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.ID_FRONT) },
                    onFullScreen = { bmp -> fullScreenImage = "আইডি কার্ড — সামনে" to bmp }
                )

                ImageSlotCard(
                    title = "আইডি কার্ড — পিছনের দিক",
                    imagePath = profile.idBackPath,
                    heightDp = 170,
                    loadBitmap = { viewModel.loadBitmap(it, 1200) },
                    onCamera = { launchCamera(IdentityImageSlot.ID_BACK) },
                    onGallery = { launchGallery(IdentityImageSlot.ID_BACK) },
                    onRotate = { viewModel.rotateImage(IdentityImageSlot.ID_BACK) },
                    onCrop = { bmp -> cropTarget = IdentityImageSlot.ID_BACK to bmp },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.ID_BACK) },
                    onFullScreen = { bmp -> fullScreenImage = "আইডি কার্ড — পিছনে" to bmp }
                )
            }
        }

        // Profile text fields
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ব্যক্তিগত ও চাকরির তথ্য", style = MaterialTheme.typography.titleMedium)
                TextFieldItem("নাম", profile.name) { v -> viewModel.updateProfile { copy(name = v) } }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextFieldItem("আইডি নং", profile.employeeId, Modifier.weight(1f)) { v ->
                        viewModel.updateProfile { copy(employeeId = v) }
                    }
                    TextFieldItem("গ্রেড", profile.grade, Modifier.weight(1f)) { v ->
                        viewModel.updateProfile { copy(grade = v) }
                    }
                }
                TextFieldItem("পদবি", profile.designation) { v -> viewModel.updateProfile { copy(designation = v) } }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextFieldItem("বিভাগ", profile.department, Modifier.weight(1f)) { v ->
                        viewModel.updateProfile { copy(department = v) }
                    }
                    TextFieldItem("সেকশন", profile.section, Modifier.weight(1f)) { v ->
                        viewModel.updateProfile { copy(section = v) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextFieldItem("লাইন", profile.line, Modifier.weight(1f)) { v ->
                        viewModel.updateProfile { copy(line = v) }
                    }
                    TextFieldItem("রক্তের গ্রুপ", profile.bloodGroup, Modifier.weight(1f)) { v ->
                        viewModel.updateProfile { copy(bloodGroup = v) }
                    }
                }
                TextFieldItem("যোগদানের তারিখ", profile.joiningDate) { v ->
                    viewModel.updateProfile { copy(joiningDate = v) }
                }
                OutlinedTextField(
                    value = profile.phone,
                    onValueChange = { v -> viewModel.updateProfile { copy(phone = v) } },
                    label = { Text("মোবাইল নম্বর") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = profile.address,
                    onValueChange = { v -> viewModel.updateProfile { copy(address = v) } },
                    label = { Text("ঠিকানা") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Custom fields
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("অতিরিক্ত তথ্য (কাস্টম ফিল্ড)", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showAddFieldDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Text("যোগ করুন")
                    }
                }

                if (state.customFields.isEmpty()) {
                    Text(
                        text = "আপনি চাইলে জরুরি নম্বর, সুপারভাইজার নাম ইত্যাদি যোগ করতে পারেন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.customFields.forEach { field ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = field.value,
                                onValueChange = { v -> viewModel.updateCustomFieldValue(field.id, v) },
                                label = { Text(field.label) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.removeCustomField(field.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "মুছুন",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        state.message?.let { msg ->
            Surface(
                color = if (state.isError) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = msg,
                    color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        Button(
            onClick = { viewModel.saveAll() },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("সব তথ্য সংরক্ষণ করুন")
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    // In-app CameraX capture dialog
    activeCameraSlot?.let { slot ->
        val label = when (slot) {
            IdentityImageSlot.PROFILE_PHOTO -> "ব্যক্তিগত ছবি"
            IdentityImageSlot.ID_FRONT -> "আইডি কার্ড — সামনে"
            IdentityImageSlot.ID_BACK -> "আইডি কার্ড — পিছনে"
            IdentityImageSlot.COMPANY_LOGO -> "কোম্পানির লোগো"
        }
        CameraCaptureDialog(
            title = label,
            isIdCard = slot.isIdCard,
            allowFrontCamera = slot == IdentityImageSlot.PROFILE_PHOTO,
            onCaptured = { file, guideRect ->
                activeCameraSlot = null
                viewModel.onCameraCaptured(slot, file, guideRect)
            },
            onDismiss = { activeCameraSlot = null }
        )
    }

    // Permission denied explanation with Settings shortcut
    if (showPermissionDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDeniedDialog = false },
            title = { Text("ক্যামেরা পারমিশন প্রয়োজন") },
            text = {
                Text("অ্যাপের ভেতর থেকে ছবি তুলতে ক্যামেরা অনুমতি দিন। আপনি চাইলে গ্যালারি থেকে ছবি নির্বাচন করতে বা নিজে তথ্য টাইপ করতে পারবেন।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionDeniedDialog = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                ) {
                    Text("সেটিংস খুলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDeniedDialog = false }) {
                    Text("ঠিক আছে")
                }
            }
        )
    }

    // Full-screen zoomable preview
    fullScreenImage?.let { (title, bitmap) ->
        FullScreenImageDialog(
            title = title,
            bitmap = bitmap,
            onDismiss = { fullScreenImage = null }
        )
    }

    // Crop dialog
    cropTarget?.let { (slot, bitmap) ->
        ImageCropDialog(
            title = when (slot) {
                IdentityImageSlot.PROFILE_PHOTO -> "ব্যক্তিগত ছবি"
                IdentityImageSlot.ID_FRONT -> "আইডি কার্ড — সামনে"
                IdentityImageSlot.ID_BACK -> "আইডি কার্ড — পিছনে"
                IdentityImageSlot.COMPANY_LOGO -> "কোম্পানির লোগো"
            },
            bitmap = bitmap,
            onApplyCrop = { rect ->
                cropTarget = null
                viewModel.cropImage(slot, rect)
            },
            onDismiss = { cropTarget = null }
        )
    }

    // OCR review dialog (after front/back ID card scan or pick)
    state.pendingOcrReview?.let { review ->
        IdScanReviewDialog(
            previewBitmap = review.previewBitmap,
            parsed = review.parsed,
            currentProfile = profile,
            onConfirm = { fields -> viewModel.confirmOcrFields(fields) },
            onDismiss = { viewModel.dismissOcrReview() }
        )
    }

    if (showAddFieldDialog) {
        AddCustomFieldDialog(
            onDismiss = { showAddFieldDialog = false },
            onAdd = { label, value ->
                viewModel.addCustomField(label, value)
                showAddFieldDialog = false
            }
        )
    }
}

@Composable
private fun ImageSlotCard(
    title: String,
    imagePath: String,
    heightDp: Int,
    loadBitmap: (String) -> Bitmap?,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRotate: () -> Unit,
    onCrop: (Bitmap) -> Unit,
    onRemove: () -> Unit,
    onFullScreen: (Bitmap) -> Unit
) {
    val bitmap = remember(imagePath) {
        if (imagePath.isNotBlank()) loadBitmap(imagePath) else null
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                .clickable(enabled = bitmap != null) { bitmap?.let(onFullScreen) },
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "কোনো ছবি নেই",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (bitmap == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCamera,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("ক্যামেরা")
                }
                OutlinedButton(
                    onClick = onGallery,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("গ্যালারি")
                }
            }
        } else {
            // Secondary actions when a photo exists: আবার তুলুন, ঘোরান, ক্রপ, মুছুন + গ্যালারি
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onCamera,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("আবার তুলুন")
                }
                OutlinedButton(
                    onClick = onGallery,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("গ্যালারি")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onRotate) {
                    Icon(Icons.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("ঘোরান")
                }
                TextButton(onClick = { onCrop(bitmap) }) {
                    Icon(Icons.Outlined.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("ক্রপ")
                }
                TextButton(onClick = onRemove) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("মুছুন", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun TextFieldItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun AddCustomFieldDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন তথ্য যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("শিরোনাম (যেমন: জরুরি নম্বর)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("মান") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(label, value) },
                enabled = label.isNotBlank()
            ) {
                Text("যোগ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
