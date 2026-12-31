package com.anik.grade3.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.calculator.TimeOtEngine
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.MonthlySummary
import com.anik.grade3.domain.model.ShiftType
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    initialTab: Int = 0,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var editingPunch by remember { mutableStateOf<PunchRecordEntity?>(null) }
    var deletingPunch by remember { mutableStateOf<PunchRecordEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("মাসিক ইতিহাস") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = {
                    Text(
                        "পাঞ্চ লগ (${BengaliDateUtils.toBengaliDigits(state.recentPunches.size.toString())})"
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        state.message?.let { msg ->
            Surface(
                color = if (state.isError) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::clearMessage) {
                        Text("ঠিক আছে")
                    }
                }
            }
        }

        if (selectedTab == 0) {
            if (state.monthSummaries.isEmpty()) {
                EmptyStateCard(
                    title = "এখনো কোনো মাসের ইতিহাস নেই",
                    subtitle = "হাজিরা বা বেতন সেভ করলে প্রতিটি মাসের তুলনামূলক হিসাব এখানে দেখাবে।"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        MonthlyComparisonCard(summaries = state.monthSummaries.take(6).reversed())
                    }
                    items(state.monthSummaries, key = { "${it.year}-${it.month}" }) { summary ->
                        MonthHistoryCard(summary = summary)
                    }
                }
            }
        } else {
            if (state.recentPunches.isEmpty()) {
                EmptyStateCard(
                    title = "এখনো কোনো পাঞ্চ লগ নেই",
                    subtitle = "ড্যাশবোর্ড থেকে ফিঙ্গারপ্রিন্ট পাঞ্চ ইন/আউট করলে এখানে সব রেকর্ড দেখা যাবে এবং ভুল হলে সংশোধন করা যাবে।"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.recentPunches, key = { it.id }) { punch ->
                        PunchLogItemCard(
                            punch = punch,
                            onEdit = { editingPunch = punch },
                            onDelete = { deletingPunch = punch }
                        )
                    }
                }
            }
        }
    }

    editingPunch?.let { punch ->
        PunchCorrectionDialog(
            punch = punch,
            onDismiss = { editingPunch = null },
            onSave = { newIn, newOut, status, note ->
                viewModel.correctPunch(
                    recordId = punch.id,
                    newInEpochMs = newIn,
                    newOutEpochMs = newOut,
                    statusOverride = status,
                    correctionNote = note
                )
                editingPunch = null
            }
        )
    }

    deletingPunch?.let { punch ->
        AlertDialog(
            onDismissRequest = { deletingPunch = null },
            title = { Text("পাঞ্চ রেকর্ড মুছে ফেলবেন?") },
            text = {
                Text(
                    "${BengaliDateUtils.toBengaliDigits(punch.yearMonth)}-${BengaliDateUtils.toBengaliDigits(punch.dayOfMonth.toString())} তারিখের এই পাঞ্চ রেকর্ডটি মুছে ফেলা হবে।"
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deletePunch(punch.id)
                    deletingPunch = null
                }) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingPunch = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun MonthlyComparisonCard(summaries: List<MonthlySummary>) {
    val maxNet = summaries.maxOfOrNull { it.netPay.coerceAtLeast(BigDecimal.ZERO) }
        ?.takeIf { it > BigDecimal.ZERO } ?: BigDecimal.ONE

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "মাসিক নিট বেতন তুলনা",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            summaries.forEach { summary ->
                val ratio = summary.netPay.coerceAtLeast(BigDecimal.ZERO).toFloat() / maxNet.toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${BengaliDateUtils.monthName(summary.month)} ${BengaliDateUtils.toBengaliDigits(summary.year.toString())}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = BengaliMoneyUtils.formatTaka(summary.netPay),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHistoryCard(summary: MonthlySummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${BengaliDateUtils.monthName(summary.month)} ${BengaliDateUtils.toBengaliDigits(summary.year.toString())}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = BengaliMoneyUtils.formatTaka(summary.netPay),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "আয়: ${BengaliMoneyUtils.formatTaka(summary.totalEarnings)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "কর্তন: ${BengaliMoneyUtils.formatTaka(summary.totalDeductions)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "কাজ: ${BengaliDateUtils.toBengaliDigits(summary.workedDays.toString())} দিন • অনুপস্থিত: ${BengaliDateUtils.toBengaliDigits(summary.absentDays.toString())}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "OT: ${BengaliMoneyUtils.formatHours(summary.totalOtHours)} ঘঃ",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(
                text = "নাইট: ${BengaliDateUtils.toBengaliDigits(summary.nightDutyCount.toString())} রাত • টিফিন: ${BengaliDateUtils.toBengaliDigits(summary.tiffinCount.toString())} দিন",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PunchLogItemCard(
    punch: PunchRecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val inText = Instant.ofEpochMilli(punch.punchInEpochMs).atZone(zone).toLocalTime().format(timeFormatter)
    val outText = punch.punchOutEpochMs?.let {
        Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(timeFormatter)
    } ?: "বাকি"
    val shiftLabel = runCatching { ShiftType.valueOf(punch.shiftTypeName).labelBn }.getOrDefault("ডে শিফট")
    val statusLabel = runCatching { AttendanceStatus.valueOf(punch.statusName).labelBn }.getOrDefault("কাজ করেছি")
    val otBd = punch.otHours.toBigDecimalOrNull() ?: BigDecimal.ZERO

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${BengaliDateUtils.toBengaliDigits(punch.yearMonth)}-${BengaliDateUtils.toBengaliDigits(punch.dayOfMonth.toString())} • $shiftLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "সংশোধন",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "মুছুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Text(
                text = "IN: $inText  |  OUT: $outText  |  স্ট্যাটাস: $statusLabel",
                style = MaterialTheme.typography.bodySmall
            )
            val tags = buildList {
                if (punch.punchOutEpochMs == null) add("আউট বাকি")
                else {
                    add("OT: ${BengaliMoneyUtils.formatHours(otBd)} ঘঃ")
                    if (punch.qualifiesForTiffin) add("টিফিন ✓")
                    if (punch.qualifiesForNightBill) add("নাইট বিল ✓")
                    if (punch.shortMinutes > 0L) add("শর্ট: ${TimeOtEngine.formatDurationBn(punch.shortMinutes)}")
                }
                if (punch.isManualCorrection) add("সংশোধিত")
            }
            Text(
                text = tags.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = if (punch.punchOutEpochMs == null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
            if (punch.correctionNote.isNotBlank()) {
                Text(
                    text = "নোট: ${punch.correctionNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PunchCorrectionDialog(
    punch: PunchRecordEntity,
    onDismiss: () -> Unit,
    onSave: (newInEpochMs: Long, newOutEpochMs: Long?, status: AttendanceStatus?, note: String) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val inZdt = remember(punch) { Instant.ofEpochMilli(punch.punchInEpochMs).atZone(zone) }
    val outZdt = remember(punch) { punch.punchOutEpochMs?.let { Instant.ofEpochMilli(it).atZone(zone) } }

    var inTimeText by remember(punch) {
        mutableStateOf(String.format("%02d:%02d", inZdt.hour, inZdt.minute))
    }
    var hasOutTime by remember(punch) { mutableStateOf(outZdt != null || punch.punchOutEpochMs == null) }
    var outTimeText by remember(punch) {
        val defaultOut = outZdt?.toLocalTime() ?: LocalTime.of(17, 0)
        mutableStateOf(String.format("%02d:%02d", defaultOut.hour, defaultOut.minute))
    }
    var outNextDay by remember(punch) {
        mutableStateOf(outZdt != null && outZdt.toLocalDate().isAfter(inZdt.toLocalDate()))
    }
    var selectedStatus by remember(punch) {
        mutableStateOf(runCatching { AttendanceStatus.valueOf(punch.statusName) }.getOrDefault(AttendanceStatus.WORKED))
    }
    var note by remember(punch) { mutableStateOf(punch.correctionNote) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickStatuses = listOf(
        AttendanceStatus.WORKED,
        AttendanceStatus.COMPENSATORY_DUTY,
        AttendanceStatus.SHIPMENT_DUTY
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("পাঞ্চ সময় সংশোধন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "তারিখ (IN): ${BengaliDateUtils.toBengaliDigits(punch.yearMonth)}-${BengaliDateUtils.toBengaliDigits(punch.dayOfMonth.toString())} • ২৪ ঘণ্টার ফরম্যাট (HH:mm)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inTimeText,
                    onValueChange = { inTimeText = it; errorText = null },
                    label = { Text("পাঞ্চ ইন (যেমন 08:00)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasOutTime, onCheckedChange = { hasOutTime = it })
                    Text("পাঞ্চ আউট সময় যুক্ত করুন")
                }
                if (hasOutTime) {
                    OutlinedTextField(
                        value = outTimeText,
                        onValueChange = { outTimeText = it; errorText = null },
                        label = { Text("পাঞ্চ আউট (যেমন 20:30 বা 01:00)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = outNextDay, onCheckedChange = { outNextDay = it })
                        Text("পরের দিন (রাত ১২টার পর)")
                    }
                }
                Text("ডিউটির ধরন", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickStatuses.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.labelBn) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("সংশোধনের কারণ / নোট") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsedIn = parseTimeHHmm(inTimeText)
                if (parsedIn == null) {
                    errorText = "পাঞ্চ ইন সময় HH:mm ফরম্যাটে দিন (যেমন 08:00)।"
                    return@Button
                }
                val newInEpochMs = inZdt.toLocalDate()
                    .atTime(parsedIn)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()

                val newOutEpochMs = if (hasOutTime) {
                    val parsedOut = parseTimeHHmm(outTimeText)
                    if (parsedOut == null) {
                        errorText = "পাঞ্চ আউট সময় HH:mm ফরম্যাটে দিন (যেমন 20:30)।"
                        return@Button
                    }
                    val outDate = if (outNextDay) inZdt.toLocalDate().plusDays(1) else inZdt.toLocalDate()
                    val candidate = outDate.atTime(parsedOut).atZone(zone).toInstant().toEpochMilli()
                    if (candidate < newInEpochMs) {
                        errorText = "পাঞ্চ আউট সময় পাঞ্চ ইন-এর আগে। রাত ১২টার পর হলে 'পরের দিন' টিক দিন।"
                        return@Button
                    }
                    candidate
                } else null

                onSave(newInEpochMs, newOutEpochMs, selectedStatus, note)
            }) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun parseTimeHHmm(raw: String): LocalTime? {
    val clean = raw.trim()
        .replace('০', '0').replace('১', '1').replace('২', '2').replace('৩', '3').replace('৪', '4')
        .replace('৫', '5').replace('৬', '6').replace('৭', '7').replace('৮', '8').replace('৯', '9')
    val parts = clean.split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return LocalTime.of(h, m)
}
