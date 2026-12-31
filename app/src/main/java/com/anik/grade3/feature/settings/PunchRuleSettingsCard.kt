package com.anik.grade3.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anik.grade3.domain.model.OtRoundingMode
import com.anik.grade3.domain.model.PunchRuleSettings
import java.math.BigDecimal
import java.time.LocalTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PunchRuleSettingsCard(
    currentRules: PunchRuleSettings,
    onSave: (PunchRuleSettings) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shiftWorkHours by remember { mutableStateOf(currentRules.shiftWorkHours.toString()) }
    var breakMinutes by remember { mutableStateOf(currentRules.breakMinutes.toString()) }
    var otRounding by remember { mutableStateOf(currentRules.otRounding) }
    var dayTiffinMinOt by remember { mutableStateOf(currentRules.dayTiffinMinOtHours.stripTrailingZeros().toPlainString()) }
    var dayTiffinCutoffHour by remember { mutableStateOf(currentRules.dayTiffinCutoffTime.hour.toString()) }
    var dayNightCutoffHour by remember { mutableStateOf(currentRules.dayNightBillCutoffTime.hour.toString()) }
    var nightTiffinMinOt by remember { mutableStateOf(currentRules.nightTiffinMinOtHours.stripTrailingZeros().toPlainString()) }
    var cooldownSec by remember { mutableStateOf(currentRules.doublePunchCooldownSeconds.toString()) }

    LaunchedEffect(currentRules) {
        shiftWorkHours = currentRules.shiftWorkHours.toString()
        breakMinutes = currentRules.breakMinutes.toString()
        otRounding = currentRules.otRounding
        dayTiffinMinOt = currentRules.dayTiffinMinOtHours.stripTrailingZeros().toPlainString()
        dayTiffinCutoffHour = currentRules.dayTiffinCutoffTime.hour.toString()
        dayNightCutoffHour = currentRules.dayNightBillCutoffTime.hour.toString()
        nightTiffinMinOt = currentRules.nightTiffinMinOtHours.stripTrailingZeros().toPlainString()
        cooldownSec = currentRules.doublePunchCooldownSeconds.toString()
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("৩. পাঞ্চ ও OT নিয়মাবলি", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "ফিঙ্গারপ্রিন্ট পাঞ্চ ইন/আউটের সময় স্বয়ংক্রিয়ভাবে এই নিয়মগুলো প্রয়োগ করে OT, টিফিন ও নাইট বিল হিসাব হবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RuleNumberField("শিফট ঘণ্টা", shiftWorkHours, Modifier.weight(1f)) { shiftWorkHours = it }
                RuleNumberField("বিরতি (মিনিট)", breakMinutes, Modifier.weight(1f)) { breakMinutes = it }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("OT রাউন্ডিং (নিচে)", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OtRoundingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = otRounding == mode,
                            onClick = { otRounding = mode },
                            label = { Text(mode.labelBn) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RuleNumberField("ডে টিফিন OT (ঘণ্টা)", dayTiffinMinOt, Modifier.weight(1f)) { dayTiffinMinOt = it }
                RuleNumberField("ডে টিফিন কাট-অফ (ঘঃ)", dayTiffinCutoffHour, Modifier.weight(1f)) { dayTiffinCutoffHour = it }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RuleNumberField("ডে নাইট বিল (ঘঃ)", dayNightCutoffHour, Modifier.weight(1f)) { dayNightCutoffHour = it }
                RuleNumberField("নাইট টিফিন OT (ঘণ্টা)", nightTiffinMinOt, Modifier.weight(1f)) { nightTiffinMinOt = it }
            }

            RuleNumberField("ডাবল পাঞ্চ কুলডাউন (সেকেন্ড)", cooldownSec, Modifier.fillMaxWidth()) { cooldownSec = it }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ডিফল্ট নিয়ম")
                }
                Button(
                    onClick = {
                        val updated = currentRules.copy(
                            shiftWorkHours = shiftWorkHours.trim().toIntOrNull()?.coerceIn(1, 24)
                                ?: currentRules.shiftWorkHours,
                            breakMinutes = breakMinutes.trim().toIntOrNull()?.coerceIn(0, 240)
                                ?: currentRules.breakMinutes,
                            otRounding = otRounding,
                            dayTiffinMinOtHours = dayTiffinMinOt.trim().toBigDecimalOrNull()
                                ?.takeIf { it >= BigDecimal.ZERO } ?: currentRules.dayTiffinMinOtHours,
                            dayTiffinCutoffTime = LocalTime.of(
                                dayTiffinCutoffHour.trim().toIntOrNull()?.coerceIn(0, 23)
                                    ?: currentRules.dayTiffinCutoffTime.hour,
                                currentRules.dayTiffinCutoffTime.minute
                            ),
                            dayNightBillCutoffTime = LocalTime.of(
                                dayNightCutoffHour.trim().toIntOrNull()?.coerceIn(0, 23)
                                    ?: currentRules.dayNightBillCutoffTime.hour,
                                currentRules.dayNightBillCutoffTime.minute
                            ),
                            nightTiffinMinOtHours = nightTiffinMinOt.trim().toBigDecimalOrNull()
                                ?.takeIf { it >= BigDecimal.ZERO } ?: currentRules.nightTiffinMinOtHours,
                            doublePunchCooldownSeconds = cooldownSec.trim().toIntOrNull()?.coerceIn(0, 300)
                                ?: currentRules.doublePunchCooldownSeconds
                        )
                        onSave(updated)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("নিয়ম সংরক্ষণ")
                }
            }
            Spacer(modifier = Modifier.padding(0.dp))
        }
    }
}

@Composable
private fun RuleNumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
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
