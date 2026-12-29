package com.anik.grade3.feature.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.domain.model.GradeWageRow
import com.anik.grade3.domain.model.WageTableVersion
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeOnboardingSheet(
    wageTable: WageTableVersion,
    initialGrade: Int = 3,
    currentBasic: BigDecimal,
    onDismiss: () -> Unit,
    onConfirm: (selectedGrade: GradeWageRow, customBasic: BigDecimal?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedGradeNum by remember(initialGrade) { mutableIntStateOf(initialGrade.coerceIn(1, 4)) }
    val selectedRow = wageTable.findGrade(selectedGradeNum) ?: wageTable.grades.first()

    var previousGrossText by remember { mutableStateOf("") }
    var customBasicText by remember(selectedGradeNum) { mutableStateOf("") }

    val previousGross = previousGrossText.trim().toBigDecimalOrNull()
    val estimatedRaiseGross = previousGross?.let {
        WageTableVersion.estimateMinimumRaiseGross(selectedRow.gross, it)
    }
    val customBasic = customBasicText.trim().toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "গ্রেড ও মজুরি সেটআপ",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (wageTable.isDraft) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "খসড়া",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "${wageTable.name} (কার্যকর: ${wageTable.effectiveDate}) — এগুলো ন্যূনতম হার।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                wageTable.grades.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { row ->
                            FilterChip(
                                selected = selectedGradeNum == row.grade,
                                onClick = { selectedGradeNum = row.grade },
                                label = { Text(row.labelBn, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    InfoLine("মূল বেতন (ন্যূনতম)", BengaliMoneyUtils.formatTaka(selectedRow.basic))
                    InfoLine("বাড়ি ভাড়া (${selectedRow.houseRentPercent.stripTrailingZeros().toPlainString()}%)", BengaliMoneyUtils.formatTaka(selectedRow.houseRent))
                    InfoLine("চিকিৎসা ভাতা", BengaliMoneyUtils.formatTaka(selectedRow.medical))
                    InfoLine("যাতায়াত ভাতা", BengaliMoneyUtils.formatTaka(selectedRow.transport))
                    InfoLine("খাদ্য ভাতা", BengaliMoneyUtils.formatTaka(selectedRow.food))
                    InfoLine("মোট বেতন (Gross)", BengaliMoneyUtils.formatTaka(selectedRow.gross), bold = true)
                    InfoLine("OT হার (বেসিক÷২০৮×২)", BengaliMoneyUtils.formatTaka(selectedRow.otRatePerHour))
                }
            }

            if (currentBasic > selectedRow.basic && customBasic == null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "আপনার বর্তমান বেসিক (${BengaliMoneyUtils.formatTaka(currentBasic)}) এই গ্রেডের ন্যূনতম (${BengaliMoneyUtils.formatTaka(selectedRow.basic)}) থেকে বেশি। এটি নিজে থেকে কমানো হবে না; বদলাতে চাইলে নিচে পে স্লিপের আসল বেসিক লিখুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Optional real basic override (never lowers user's basic automatically)
            OutlinedTextField(
                value = customBasicText,
                onValueChange = { if (it.isEmpty() || it.matches(Regex("""^\d*\.?\d*$"""))) customBasicText = it },
                label = { Text("পে স্লিপের আসল বেসিক (ঐচ্ছিক, বর্তমান: ${BengaliMoneyUtils.formatPlain(currentBasic)})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Optional +2000 raise estimate
            OutlinedTextField(
                value = previousGrossText,
                onValueChange = { if (it.isEmpty() || it.matches(Regex("""^\d*\.?\d*$"""))) previousGrossText = it },
                label = { Text("আগের মোট বেতন (নূনতম +২,০০০ বৃদ্ধির আনুমানিক হিসাব)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            if (estimatedRaiseGross != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "আনুমানিক নতুন মোট (Gross): ${BengaliMoneyUtils.formatTaka(estimatedRaiseGross)} (শর্তসাপেক্ষে)। আমরা মূল বেতন নিজে থেকে ভাগ করি না—অনুগ্রহ করে আপনার পে স্লিপ দেখে আসল বেসিক লিখুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("পরে করব")
                }
                Button(
                    onClick = { onConfirm(selectedRow, customBasic) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("নিশ্চিত করুন")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
