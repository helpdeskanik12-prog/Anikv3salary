package com.anik.grade3.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.data.repository.AppThemeMode
import com.anik.grade3.domain.model.WageTableStatus
import com.anik.grade3.feature.setup.GradeOnboardingSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val wageTable by viewModel.activeWageTable.collectAsStateWithLifecycle()
    val selectedGrade by viewModel.selectedGrade.collectAsStateWithLifecycle()
    val punchRules by viewModel.punchRules.collectAsStateWithLifecycle()
    val previewRates = form.previewRates()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showGradeSheet by remember { mutableStateOf(false) }
    var showWageEditor by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("ফাইল খুলতে পারেনি")
                    }
                }.onSuccess {
                    viewModel.notifyBackupExported(true)
                }.onFailure { err ->
                    viewModel.notifyBackupExported(false, err.message)
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("ফাইল পড়তে পারেনি")
                    }
                }.onSuccess { rawJson ->
                    viewModel.restoreBackupJson(rawJson)
                }.onFailure { err ->
                    viewModel.notifyBackupExported(false, err.message)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Theme selector
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("থিম নির্বাচন", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.labelBn) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Grade & Wage table version card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("গ্রেড ও মজুরি তালিকা", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        color = if (wageTable.isDraft) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = wageTable.status.labelBn,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (wageTable.isDraft) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${wageTable.name} • কার্যকর: ${wageTable.effectiveDate} • নির্বাচিত: গ্রেড ${selectedGrade}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = wageTable.status == WageTableStatus.DRAFT,
                        onClick = {
                            viewModel.updateWageTableMeta(wageTable.name, wageTable.effectiveDate, WageTableStatus.DRAFT)
                        },
                        label = { Text("খসড়া") }
                    )
                    FilterChip(
                        selected = wageTable.status == WageTableStatus.FINAL,
                        onClick = {
                            viewModel.updateWageTableMeta(wageTable.name, wageTable.effectiveDate, WageTableStatus.FINAL)
                        },
                        label = { Text("চূড়ান্ত") }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.resetWageTable() }) {
                        Text("রিসেট")
                    }
                }
                Button(
                    onClick = { showGradeSheet = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("গ্রেড পরিবর্তন / নতুন মজুরি প্রয়োগ করুন")
                }
                OutlinedButton(
                    onClick = { showWageEditor = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("মজুরি তালিকা সম্পাদনা করুন (চূড়ান্ত গেজেট)")
                }
            }
        }

        // Info note about month snapshots
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                text = "এখানে পরিবর্তিত হার শুধু নতুন মাসের জন্য ডিফল্ট হিসেবে সংরক্ষিত হবে। প্রতিটি মাস নিজের হার আলাদাভাবে ধরে রাখে, তাই পুরোনো মাস বা পে স্লিপ বদলাবে না।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }

        // Live preview card
        if (previewRates != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "স্বয়ংক্রিয় হিসাব প্রিভিউ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    PreviewRow("মোট বেতন (Gross)", BengaliMoneyUtils.formatTaka(previewRates.gross))
                    PreviewRow("দৈনিক হার", BengaliMoneyUtils.formatTaka(previewRates.dayRate))
                    PreviewRow("OT হার (ঘণ্টা)", BengaliMoneyUtils.formatTaka(previewRates.otRate))
                    PreviewRow("অনুপস্থিত কর্তন (দিন)", BengaliMoneyUtils.formatTaka(previewRates.absentDeduction))
                    PreviewRow(
                        if (form.pfEnabled) "পি.এফ (চালু)" else "পি.এফ (বন্ধ)",
                        BengaliMoneyUtils.formatTaka(previewRates.pf)
                    )
                    PreviewRow("রাজস্ব / আয়কর", BengaliMoneyUtils.formatTaka(previewRates.tax))
                }
            }
        }

        // Editable salary fields
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("১. মাসিক বেতন বিভাজন", style = MaterialTheme.typography.titleMedium)
                NumberField("বেসিক বেতন (৳)", form.basic) { v ->
                    viewModel.updateField { copy(basic = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("বাড়ি ভাড়া (%)", form.houseRentPercent, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(houseRentPercent = v) }
                    }
                    NumberField("চিকিৎসা ভাতা (৳)", form.medical, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(medical = v) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("যাতায়াত ভাতা (৳)", form.transport, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(transport = v) }
                    }
                    NumberField("খাদ্য ভাতা (৳)", form.food, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(food = v) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("কর্মদিবস (দিন)", form.workingDays, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(workingDays = v) }
                    }
                    NumberField("হাজিরা বোনাস (৳)", form.attendanceBonus, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(attendanceBonus = v) }
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("২. OT, বিল ও কর্তন হার", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("দৈনিক ডিউটি ঘণ্টা", form.dailyDutyHours, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(dailyDutyHours = v) }
                    }
                    NumberField("OT গুণিতক", form.otMultiplier, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(otMultiplier = v) }
                    }
                }
                NumberField("মাসিক ভিত্তি ঘণ্টা", form.baseHours) { v ->
                    viewModel.updateField { copy(baseHours = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("নাইট বিল (৳)", form.nightBill, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(nightBill = v) }
                    }
                    NumberField("টিফিন বিল (৳)", form.tiffinBill, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(tiffinBill = v) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("পি.এফ (PF) কর্তন চালু", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = form.pfEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateField { copy(pfEnabled = enabled) }
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("পি.এফ হার (%)", form.pfPercent, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(pfPercent = v) }
                    }
                    NumberField("রাজস্ব হার (%)", form.taxPercent, Modifier.weight(1f)) { v ->
                        viewModel.updateField { copy(taxPercent = v) }
                    }
                }
            }
        }

        form.message?.let { msg ->
            Surface(
                color = if (form.isError) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = msg,
                    color = if (form.isError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.resetDefaults() },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("ডিফল্টে রিসেট")
            }
            Button(
                onClick = { viewModel.saveSettings() },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("সংরক্ষণ করুন")
            }
        }

        // Editable Punch & OT rules (persisted in DataStore)
        PunchRuleSettingsCard(
            currentRules = punchRules,
            onSave = viewModel::savePunchRules,
            onReset = viewModel::resetPunchRules
        )

        // Offline Backup & Restore card (SAF, zero extra permissions)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("অফলাইন ব্যাকআপ ও রিস্টোর", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "সব মাসের বেতন, হাজিরা, মজুরি তালিকা ও প্রোফাইলের তথ্য আপনার ফোনেই একটি JSON ফাইলে সংরক্ষণ বা ফিরিয়ে আনুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportBackupLauncher.launch("anik_salary_backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ব্যাকআপ নিন")
                    }
                    Button(
                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("রিস্টোর করুন")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showGradeSheet) {
        GradeOnboardingSheet(
            wageTable = wageTable,
            initialGrade = selectedGrade,
            currentBasic = form.basic.trim().toBigDecimalOrNull() ?: BigDecimal("11040"),
            onDismiss = { showGradeSheet = false },
            onConfirm = { row, customBasic ->
                viewModel.applyGradeSelection(row, customBasic)
                showGradeSheet = false
            }
        )
    }

    if (showWageEditor) {
        WageTableEditorDialog(
            current = wageTable,
            onDismiss = { showWageEditor = false },
            onSave = { updated ->
                viewModel.saveFullWageTable(updated)
                showWageEditor = false
            }
        )
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d*$"""))) {
                onValueChange(input)
            }
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
