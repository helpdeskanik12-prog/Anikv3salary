package com.anik.grade3.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.OtRoundingMode
import com.anik.grade3.domain.model.PunchRuleSettings
import java.math.BigDecimal
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun PunchRulesEditorCard(
    rules: PunchRuleSettings,
    onSave: (PunchRuleSettings) -> Unit,
    onReset: () -> Unit
) {
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    var shiftHours by remember(rules) { mutableStateOf(rules.shiftWorkHours.toString()) }
    var breakMins by remember(rules) { mutableStateOf(rules.breakMinutes.toString()) }
    var rounding by remember(rules) { mutableStateOf(rules.otRounding) }
    var dayTiffinOt by remember(rules) { mutableStateOf(rules.dayTiffinMinOtHours.stripTrailingZeros().toPlainString()) }
    var dayTiffinTime by remember(rules) { mutableStateOf(rules.dayTiffinCutoffTime.format(timeFmt)) }
    var dayNightTime by remember(rules) { mutableStateOf(rules.dayNightBillCutoffTime.format(timeFmt)) }
    var nightTiffinOt by remember(rules) { mutableStateOf(rules.nightTiffinMinOtHours.stripTrailingZeros().toPlainString()) }
    var offDayStatus by remember(rules) { mutableStateOf(rules.offDayDefaultStatus) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("৩. পাঞ্চ, OT ও বিলের নিয়ম (একবার সেট করুন)", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = shiftHours,
                    onValueChange = { if (it.all { c -> c.isDigit() }) shiftHours = it },
                    label = { Text("শিফট ঘণ্টা") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = breakMins,
                    onValueChange = { if (it.all { c -> c.isDigit() }) breakMins = it },
                    label = { Text("বিরতি (মিনিট)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("OT রাউন্ডিং (নিচে রাউন্ড)", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OtRoundingMode.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { mode ->
                            FilterChip(
                                selected = rounding == mode,
                                onClick = { rounding = mode },
                                label = { Text(mode.labelBn, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dayTiffinOt,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("""^\d*\.?\d*$"""))) dayTiffinOt = it },
                    label = { Text("ডে টিফিন OT ≥") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = nightTiffinOt,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("""^\d*\.?\d*$"""))) nightTiffinOt = it },
                    label = { Text("নাইট টিফিন OT ≥") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dayTiffinTime,
                    onValueChange = { dayTiffinTime = it },
                    label = { Text("ডে টিফিন (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dayNightTime,
                    onValueChange = { dayNightTime = it },
                    label = { Text("ডে নাইট বিল (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("সাপ্তাহিক / সরকারি ছুটিতে ডিউটি করলে ডিফল্ট স্ট্যাটাস", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = offDayStatus == AttendanceStatus.COMPENSATORY_DUTY,
                    onClick = { offDayStatus = AttendanceStatus.COMPENSATORY_DUTY },
                    label = { Text("বিকল্প ছুটি ডিউটি", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = offDayStatus == AttendanceStatus.SHIPMENT_DUTY,
                    onClick = { offDayStatus = AttendanceStatus.SHIPMENT_DUTY },
                    label = { Text("শিপমেন্ট ডিউটি", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("নিয়ম রিসেট")
                }
                Button(
                    onClick = {
                        val updated = rules.copy(
                            shiftWorkHours = (shiftHours.toIntOrNull() ?: 8).coerceIn(1, 16),
                            breakMinutes = (breakMins.toIntOrNull() ?: 60).coerceIn(0, 240),
                            otRounding = rounding,
                            dayTiffinMinOtHours = dayTiffinOt.toBigDecimalOrNull() ?: BigDecimal("3"),
                            dayTiffinCutoffTime = runCatching { LocalTime.parse(dayTiffinTime.trim(), timeFmt) }
                                .getOrDefault(LocalTime.of(23, 0)),
                            dayNightBillCutoffTime = runCatching { LocalTime.parse(dayNightTime.trim(), timeFmt) }
                                .getOrDefault(LocalTime.of(1, 0)),
                            nightTiffinMinOtHours = nightTiffinOt.toBigDecimalOrNull() ?: BigDecimal("2"),
                            offDayDefaultStatus = offDayStatus
                        )
                        onSave(updated)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("নিয়ম সংরক্ষণ")
                }
            }
        }
    }
}
