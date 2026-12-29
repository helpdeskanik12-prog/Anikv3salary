package com.anik.grade3.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.domain.model.GradeWageRow
import com.anik.grade3.domain.model.WageTableStatus
import com.anik.grade3.domain.model.WageTableVersion
import java.math.BigDecimal

private data class EditableGradeState(
    val grade: Int,
    val labelBn: String,
    val basic: String,
    val houseRentPercent: String,
    val medical: String,
    val transport: String,
    val food: String
) {
    fun toDomainOrNull(): GradeWageRow? {
        val b = basic.trim().toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: return null
        val h = houseRentPercent.trim().toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: return null
        val m = medical.trim().toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: return null
        val t = transport.trim().toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: return null
        val f = food.trim().toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: return null
        return GradeWageRow(
            grade = grade,
            labelBn = labelBn,
            basic = b,
            houseRentPercent = h,
            medical = m,
            transport = t,
            food = f
        )
    }

    companion object {
        fun from(row: GradeWageRow) = EditableGradeState(
            grade = row.grade,
            labelBn = row.labelBn,
            basic = row.basic.stripTrailingZeros().toPlainString(),
            houseRentPercent = row.houseRentPercent.stripTrailingZeros().toPlainString(),
            medical = row.medical.stripTrailingZeros().toPlainString(),
            transport = row.transport.stripTrailingZeros().toPlainString(),
            food = row.food.stripTrailingZeros().toPlainString()
        )
    }
}

@Composable
fun WageTableEditorDialog(
    current: WageTableVersion,
    onDismiss: () -> Unit,
    onSave: (WageTableVersion) -> Unit
) {
    var name by remember(current) { mutableStateOf(current.name) }
    var effectiveDate by remember(current) { mutableStateOf(current.effectiveDate) }
    var sourceNote by remember(current) { mutableStateOf(current.sourceNote) }
    var status by remember(current) { mutableStateOf(current.status) }
    val grades = remember(current) {
        mutableStateListOf(*current.grades.map { EditableGradeState.from(it) }.toTypedArray())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "মজুরি তালিকা সম্পাদনা",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("তালিকার নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = effectiveDate,
                    onValueChange = { effectiveDate = it },
                    label = { Text("কার্যকর তারিখ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sourceNote,
                    onValueChange = { sourceNote = it },
                    label = { Text("উৎস / গেজেট নোট") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == WageTableStatus.DRAFT,
                        onClick = { status = WageTableStatus.DRAFT },
                        label = { Text("খসড়া") }
                    )
                    FilterChip(
                        selected = status == WageTableStatus.FINAL,
                        onClick = { status = WageTableStatus.FINAL },
                        label = { Text("চূড়ান্ত") }
                    )
                }

                HorizontalDivider()

                grades.forEachIndexed { idx, g ->
                    val preview = g.toDomainOrNull()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = g.labelBn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (preview != null) {
                                    Text(
                                        text = "মোট: ${BengaliMoneyUtils.formatTaka(preview.gross)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DecimalCell("বেসিক", g.basic, Modifier.weight(1f)) {
                                    grades[idx] = g.copy(basic = it)
                                }
                                DecimalCell("বাড়ি ভাড়া %", g.houseRentPercent, Modifier.weight(1f)) {
                                    grades[idx] = g.copy(houseRentPercent = it)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DecimalCell("চিকিৎসা", g.medical, Modifier.weight(1f)) {
                                    grades[idx] = g.copy(medical = it)
                                }
                                DecimalCell("যাতায়াত", g.transport, Modifier.weight(1f)) {
                                    grades[idx] = g.copy(transport = it)
                                }
                                DecimalCell("খাদ্য", g.food, Modifier.weight(1f)) {
                                    grades[idx] = g.copy(food = it)
                                }
                            }
                        }
                    }
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedGrades = grades.map { it.toDomainOrNull() }
                    if (parsedGrades.any { it == null }) {
                        errorMessage = "প্রতিটি গ্রেডে সঠিক সংখ্যা দিন।"
                        return@Button
                    }
                    val cleanName = name.trim().ifBlank { current.name }
                    val cleanDate = effectiveDate.trim().ifBlank { current.effectiveDate }
                    onSave(
                        current.copy(
                            id = if (current.name == cleanName && current.status == status) current.id
                            else "custom_${System.currentTimeMillis()}",
                            name = cleanName,
                            effectiveDate = cleanDate,
                            status = status,
                            sourceNote = sourceNote.trim(),
                            grades = parsedGrades.filterNotNull()
                        )
                    )
                }
            ) {
                Text("সংরক্ষণ")
            }
        }
    )
}

@Composable
private fun DecimalCell(
    label: String,
    value: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d*$"""))) {
                onValueChange(input)
            }
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
