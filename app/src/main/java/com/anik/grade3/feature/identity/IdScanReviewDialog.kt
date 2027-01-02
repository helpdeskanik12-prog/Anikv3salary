package com.anik.grade3.feature.identity

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.anik.grade3.data.entity.IdentityProfileEntity

/**
 * Editable values confirmed by the user from the ID card OCR review dialog.
 * Never includes grade or salary fields.
 */
data class ConfirmedIdScanFields(
    val companyName: String?,
    val name: String?,
    val employeeId: String?,
    val designation: String?,
    val department: String?,
    val section: String?,
    val line: String?,
    val bloodGroup: String?,
    val joiningDate: String?,
    val phone: String?,
    val address: String?
)

/**
 * Review dialog shown after scanning/picking an ID card image.
 * - Shows the card image and editable extracted fields.
 * - Never overwrites existing typed fields unless the user explicitly checks the overwrite box.
 * - Lets the user tap company name candidates when OCR is unsure.
 * - Never changes grade or salary settings.
 */
@Composable
fun IdScanReviewDialog(
    previewBitmap: Bitmap?,
    parsed: ParsedIdCard,
    currentProfile: IdentityProfileEntity,
    onConfirm: (ConfirmedIdScanFields) -> Unit,
    onDismiss: () -> Unit
) {
    var companyName by remember { mutableStateOf(parsed.companyName) }
    var name by remember { mutableStateOf(parsed.name) }
    var employeeId by remember { mutableStateOf(parsed.employeeId) }
    var designation by remember { mutableStateOf(parsed.designation) }
    var department by remember { mutableStateOf(parsed.department) }
    var section by remember { mutableStateOf(parsed.section) }
    var line by remember { mutableStateOf(parsed.line) }
    var bloodGroup by remember { mutableStateOf(parsed.bloodGroup) }
    var joiningDate by remember { mutableStateOf(parsed.joiningDate) }
    var phone by remember { mutableStateOf(parsed.phone) }
    var address by remember { mutableStateOf(parsed.address) }

    // Track explicit consent to overwrite non-empty existing values (default: false!)
    val overwriteFlags = remember { mutableStateMapOf<String, Boolean>() }

    fun shouldApply(key: String, newValue: String, existingValue: String): String? {
        val clean = newValue.trim()
        if (clean.isBlank()) return null
        if (existingValue.isBlank()) return clean
        if (existingValue.trim() == clean) return null
        return if (overwriteFlags[key] == true) clean else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("আইডি কার্ড স্ক্যান যাচাই", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "ইঞ্জিন: ${parsed.enginesUsed.ifBlank { "অফলাইন OCR" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "স্ক্যান করা আইডি কার্ড",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(10.dp)
                                )
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "নিশ্চিত না করে কোনো তথ্য সংরক্ষিত হবে না। আগে থেকে টাইপ করা তথ্য আপনার অনুমতি ছাড়া পরিবর্তন করা হবে না। গ্রেড বা বেতনের নিয়ম অপরিবর্তিত থাকবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    if (!parsed.hasAnyField()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ছবি থেকে স্বয়ংক্রিয়ভাবে পরিষ্কার লেখা পাওয়া যায়নি। চাইলে নিচে নিজে লিখে প্রয়োগ করুন অথবা আরও পরিষ্কার আলোতে আবার তুলুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Company candidates chips
                    if (parsed.companyCandidates.isNotEmpty()) {
                        Text(
                            text = "কোম্পানির নাম প্রস্তাব (ট্যাপ করে নির্বাচন করুন):",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            parsed.companyCandidates.forEach { candidate ->
                                FilterChip(
                                    selected = companyName == candidate,
                                    onClick = { companyName = candidate },
                                    label = { Text(candidate) }
                                )
                            }
                        }
                    }

                    ReviewField(
                        key = "company",
                        label = "কোম্পানির নাম",
                        value = companyName,
                        existingValue = currentProfile.factory,
                        overwriteChecked = overwriteFlags["company"] == true,
                        onOverwriteChange = { overwriteFlags["company"] = it },
                        onValueChange = { companyName = it }
                    )
                    ReviewField(
                        key = "name",
                        label = "নাম",
                        value = name,
                        existingValue = currentProfile.name,
                        overwriteChecked = overwriteFlags["name"] == true,
                        onOverwriteChange = { overwriteFlags["name"] = it },
                        onValueChange = { name = it }
                    )
                    ReviewField(
                        key = "employeeId",
                        label = "আইডি নং",
                        value = employeeId,
                        existingValue = currentProfile.employeeId,
                        overwriteChecked = overwriteFlags["employeeId"] == true,
                        onOverwriteChange = { overwriteFlags["employeeId"] = it },
                        onValueChange = { employeeId = it }
                    )
                    ReviewField(
                        key = "designation",
                        label = "পদবি",
                        value = designation,
                        existingValue = currentProfile.designation,
                        overwriteChecked = overwriteFlags["designation"] == true,
                        onOverwriteChange = { overwriteFlags["designation"] = it },
                        onValueChange = { designation = it }
                    )
                    ReviewField(
                        key = "department",
                        label = "বিভাগ",
                        value = department,
                        existingValue = currentProfile.department,
                        overwriteChecked = overwriteFlags["department"] == true,
                        onOverwriteChange = { overwriteFlags["department"] = it },
                        onValueChange = { department = it }
                    )
                    ReviewField(
                        key = "section",
                        label = "সেকশন",
                        value = section,
                        existingValue = currentProfile.section,
                        overwriteChecked = overwriteFlags["section"] == true,
                        onOverwriteChange = { overwriteFlags["section"] = it },
                        onValueChange = { section = it }
                    )
                    ReviewField(
                        key = "line",
                        label = "লাইন",
                        value = line,
                        existingValue = currentProfile.line,
                        overwriteChecked = overwriteFlags["line"] == true,
                        onOverwriteChange = { overwriteFlags["line"] = it },
                        onValueChange = { line = it }
                    )
                    ReviewField(
                        key = "bloodGroup",
                        label = "রক্তের গ্রুপ",
                        value = bloodGroup,
                        existingValue = currentProfile.bloodGroup,
                        overwriteChecked = overwriteFlags["bloodGroup"] == true,
                        onOverwriteChange = { overwriteFlags["bloodGroup"] = it },
                        onValueChange = { bloodGroup = it }
                    )
                    ReviewField(
                        key = "joiningDate",
                        label = "যোগদানের তারিখ",
                        value = joiningDate,
                        existingValue = currentProfile.joiningDate,
                        overwriteChecked = overwriteFlags["joiningDate"] == true,
                        onOverwriteChange = { overwriteFlags["joiningDate"] = it },
                        onValueChange = { joiningDate = it }
                    )
                    ReviewField(
                        key = "phone",
                        label = "মোবাইল",
                        value = phone,
                        existingValue = currentProfile.phone,
                        overwriteChecked = overwriteFlags["phone"] == true,
                        onOverwriteChange = { overwriteFlags["phone"] = it },
                        onValueChange = { phone = it }
                    )
                    ReviewField(
                        key = "address",
                        label = "ঠিকানা",
                        value = address,
                        existingValue = currentProfile.address,
                        overwriteChecked = overwriteFlags["address"] == true,
                        onOverwriteChange = { overwriteFlags["address"] = it },
                        onValueChange = { address = it },
                        singleLine = false
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Bottom action bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                ConfirmedIdScanFields(
                                    companyName = shouldApply("company", companyName, currentProfile.factory),
                                    name = shouldApply("name", name, currentProfile.name),
                                    employeeId = shouldApply("employeeId", employeeId, currentProfile.employeeId),
                                    designation = shouldApply("designation", designation, currentProfile.designation),
                                    department = shouldApply("department", department, currentProfile.department),
                                    section = shouldApply("section", section, currentProfile.section),
                                    line = shouldApply("line", line, currentProfile.line),
                                    bloodGroup = shouldApply("bloodGroup", bloodGroup, currentProfile.bloodGroup),
                                    joiningDate = shouldApply("joiningDate", joiningDate, currentProfile.joiningDate),
                                    phone = shouldApply("phone", phone, currentProfile.phone),
                                    address = shouldApply("address", address, currentProfile.address)
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("তথ্য প্রয়োগ করুন")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewField(
    key: String,
    label: String,
    value: String,
    existingValue: String,
    overwriteChecked: Boolean,
    onOverwriteChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = true
) {
    val hasConflict = existingValue.isNotBlank() &&
        value.trim().isNotBlank() &&
        existingValue.trim() != value.trim()

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 2,
            modifier = Modifier.fillMaxWidth()
        )
        if (hasConflict) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = overwriteChecked,
                    onCheckedChange = onOverwriteChange
                )
                Text(
                    text = "আগের মান \"$existingValue\" প্রতিস্থাপন করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
