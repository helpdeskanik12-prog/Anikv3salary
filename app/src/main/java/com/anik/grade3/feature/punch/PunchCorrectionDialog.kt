package com.anik.grade3.feature.punch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.model.AttendanceStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PunchCorrectionDialog(
    record: PunchRecordEntity,
    onDismiss: () -> Unit,
    onSave: (newInEpochMs: Long, newOutEpochMs: Long?, status: AttendanceStatus, note: String) -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    val initialIn = remember(record) {
        LocalDateTime.ofInstant(Instant.ofEpochMilli(record.punchInEpochMs), zone)
    }
    val initialOut = remember(record) {
        record.punchOutEpochMs?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone) }
    }

    var inDateStr by remember(record) { mutableStateOf(initialIn.toLocalDate().format(dateFmt)) }
    var inTimeStr by remember(record) { mutableStateOf(initialIn.toLocalTime().format(timeFmt)) }
    var outDateStr by remember(record) {
        mutableStateOf((initialOut?.toLocalDate() ?: initialIn.toLocalDate()).format(dateFmt))
    }
    var outTimeStr by remember(record) {
        mutableStateOf(initialOut?.toLocalTime()?.format(timeFmt) ?: "")
    }
    var selectedStatus by remember(record) {
        mutableStateOf(
            runCatching { AttendanceStatus.valueOf(record.statusName) }
                .getOrDefault(AttendanceStatus.WORKED)
        )
    }
    var note by remember(record) { mutableStateOf(record.correctionNote) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectableStatuses = listOf(
        AttendanceStatus.WORKED,
        AttendanceStatus.COMPENSATORY_DUTY,
        AttendanceStatus.SHIPMENT_DUTY
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("পাঞ্চ সংশোধন (সংশোধিত)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "২৪-ঘণ্টা ফরম্যাটে সময় লিখুন (যেমন 09:00, 23:00, পরের দিন 01:00)।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inDateStr,
                        onValueChange = { inDateStr = it },
                        label = { Text("IN তারিখ") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = inTimeStr,
                        onValueChange = { inTimeStr = it },
                        label = { Text("IN (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = outDateStr,
                        onValueChange = { outDateStr = it },
                        label = { Text("OUT তারিখ") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = outTimeStr,
                        onValueChange = { outTimeStr = it },
                        label = { Text("OUT (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("স্ট্যাটাস:", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    selectableStatuses.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.labelBn) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val inDt = runCatching {
                        LocalDateTime.of(
                            LocalDate.parse(inDateStr.trim(), dateFmt),
                            LocalTime.parse(inTimeStr.trim(), timeFmt)
                        )
                    }.getOrNull()
                    if (inDt == null) {
                        errorMsg = "IN তারিখ বা সময় সঠিক নয় (YYYY-MM-DD এবং HH:mm)।"
                        return@Button
                    }

                    val outDt = if (outTimeStr.trim().isEmpty()) {
                        null
                    } else {
                        val parsed = runCatching {
                            LocalDateTime.of(
                                LocalDate.parse(outDateStr.trim(), dateFmt),
                                LocalTime.parse(outTimeStr.trim(), timeFmt)
                            )
                        }.getOrNull()
                        if (parsed == null) {
                            errorMsg = "OUT তারিখ বা সময় সঠিক নয় (YYYY-MM-DD এবং HH:mm)।"
                            return@Button
                        }
                        if (parsed.isBefore(inDt)) {
                            errorMsg = "OUT সময় IN সময়ের আগে হতে পারে না।"
                            return@Button
                        }
                        parsed
                    }

                    val inMs = inDt.atZone(zone).toInstant().toEpochMilli()
                    val outMs = outDt?.atZone(zone)?.toInstant()?.toEpochMilli()
                    onSave(inMs, outMs, selectedStatus, note)
                }
            ) {
                Text("সংরক্ষণ")
            }
        }
    )
}
