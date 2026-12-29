package com.anik.grade3.feature.identity

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun IdentityScreen(
    viewModel: IdentityViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.profile

    var activeSlot by remember { mutableStateOf<IdentityImageSlot?>(null) }
    var showAddFieldDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activeSlot
        if (uri != null && slot != null) {
            viewModel.pickImage(slot, uri)
        }
        activeSlot = null
    }

    fun launchPicker(slot: IdentityImageSlot) {
        activeSlot = slot
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                text = "সব তথ্য ও ছবি শুধু আপনার ফোনেই গোপন স্টোরেজে থাকে (ক্লাউড ব্যাকআপ বন্ধ)। এই তথ্য স্বয়ংক্রিয়ভাবে আপনার পে স্লিপে যুক্ত হবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Photos section
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ছবি ও আইডি কার্ড", style = MaterialTheme.typography.titleMedium)

                ImageSlotCard(
                    title = "ব্যক্তিগত ছবি (পে স্লিপে দেখাবে)",
                    imagePath = profile.photoPath,
                    heightDp = 120,
                    loadBitmap = { viewModel.loadBitmap(it, 500) },
                    onPick = { launchPicker(IdentityImageSlot.PROFILE_PHOTO) },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.PROFILE_PHOTO) }
                )

                ImageSlotCard(
                    title = "আইডি কার্ড — সামনের দিক",
                    imagePath = profile.idFrontPath,
                    heightDp = 140,
                    loadBitmap = { viewModel.loadBitmap(it, 900) },
                    onPick = { launchPicker(IdentityImageSlot.ID_FRONT) },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.ID_FRONT) }
                )

                ImageSlotCard(
                    title = "আইডি কার্ড — পিছনের দিক",
                    imagePath = profile.idBackPath,
                    heightDp = 140,
                    loadBitmap = { viewModel.loadBitmap(it, 900) },
                    onPick = { launchPicker(IdentityImageSlot.ID_BACK) },
                    onRemove = { viewModel.removeImage(IdentityImageSlot.ID_BACK) }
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
                TextFieldItem("কারখানা / ফ্যাক্টরি", profile.factory) { v ->
                    viewModel.updateProfile { copy(factory = v) }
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
    loadBitmap: (String) -> android.graphics.Bitmap?,
    onPick: () -> Unit,
    onRemove: () -> Unit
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
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (bitmap == null) "ছবি নির্বাচন" else "বদলান")
            }
            if (bitmap != null) {
                TextButton(onClick = onRemove) {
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
