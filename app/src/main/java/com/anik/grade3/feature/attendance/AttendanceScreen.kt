package com.anik.grade3.feature.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.anik.grade3.core.ui.components.Button
import com.anik.grade3.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.core.ui.components.MonthSwitcherBar
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyCalculation
import com.anik.grade3.domain.model.DerivedRates
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.lastDeleted) {
        if (state.lastDeleted != null) {
            val result = snackbarHostState.showSnackbar(
                message = "দিনের হাজিরা মুছে ফেলা হয়েছে",
                actionLabel = "ফিরিয়ে আনুন",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            } else {
                viewModel.consumeUndo()
            }
        }
    }

    val summary = state.summary
    val days = summary?.dailyCalculations.orEmpty()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonthSwitcherBar(
                yearMonth = state.selectedMonth,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )

            // View toggle + Bulk select bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !state.isCalendarView,
                    onClick = { viewModel.setCalendarView(false) },
                    label = { Text("তালিকা") }
                )
                FilterChip(
                    selected = state.isCalendarView,
                    onClick = { viewModel.setCalendarView(true) },
                    label = { Text("ক্যালেন্ডার") }
                )
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = state.isBulkMode,
                    onClick = { viewModel.toggleBulkMode() },
                    label = {
                        Text(
                            if (state.isBulkMode) {
                                "বাতিল (${BengaliDateUtils.toBengaliDigits(state.selectedDays.size.toString())})"
                            } else {
                                "বাল্ক"
                            }
                        )
                    }
                )
            }

            // Bulk action bar
            if (state.isBulkMode && state.selectedDays.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${BengaliDateUtils.toBengaliDigits(state.selectedDays.size.toString())} দিন নির্বাচন করা হয়েছে — স্ট্যাটাস দিন:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AttendanceStatus.entries
                                .filter { it != AttendanceStatus.UNSELECTED }
                                .forEach { status ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.applyBulkStatus(status) },
                                        label = { Text(status.labelBn, maxLines = 1) }
                                    )
                                }
                        }
                    }
                }
            }

            if (state.isCalendarView) {
                CalendarGridView(
                    yearMonth = state.selectedMonth,
                    days = days,
                    isBulkMode = state.isBulkMode,
                    selectedDays = state.selectedDays,
                    onDayClick = { day ->
                        if (state.isBulkMode) viewModel.toggleDaySelection(day)
                        else viewModel.openDayEditor(day)
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(days, key = { it.dayOfMonth }) { calc ->
                        AttendanceDayRow(
                            yearMonth = state.selectedMonth,
                            calc = calc,
                            isBulkMode = state.isBulkMode,
                            isSelected = calc.dayOfMonth in state.selectedDays,
                            onClick = {
                                if (state.isBulkMode) viewModel.toggleDaySelection(calc.dayOfMonth)
                                else viewModel.openDayEditor(calc.dayOfMonth)
                            }
                        )
                    }
                }
            }
        }
    }

    val editingDay = state.editingDay
    if (editingDay != null && summary != null) {
        DayEditorBottomSheet(
            yearMonth = state.selectedMonth,
            calc = editingDay,
            rates = summary.rates,
            onDismiss = viewModel::closeDayEditor,
            onSave = { status, ot, night, tiffin ->
                viewModel.saveDay(editingDay.dayOfMonth, status, ot, night, tiffin)
            },
            onClear = { viewModel.clearDay(editingDay) }
        )
    }
}

@Composable
private fun AttendanceDayRow(
    yearMonth: YearMonth,
    calc: DailyCalculation,
    isBulkMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val date = LocalDate.of(yearMonth.year, yearMonth.monthValue, calc.dayOfMonth)
    val dayShort = BengaliDateUtils.shortDayName(date.dayOfWeek.value)
    val badgeColor = statusColor(calc.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                else Modifier
            )
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = BengaliDateUtils.toBengaliDigits(calc.dayOfMonth.toString()),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                    Text(
                        text = dayShort,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (calc.status == AttendanceStatus.UNSELECTED) "নির্বাচন করুন" else calc.status.labelBn,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (calc.status == AttendanceStatus.UNSELECTED) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val extras = buildList {
                    if (calc.otHours > BigDecimal.ZERO) {
                        add("OT ${BengaliMoneyUtils.formatHours(calc.otHours)} ঘণ্টা")
                    }
                    if (calc.nightDuty) add("নাইট")
                    if (calc.tiffin) add("টিফিন")
                }
                if (extras.isNotEmpty()) {
                    Text(
                        text = extras.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (isBulkMode) {
                    Text(
                        text = if (isSelected) "নির্বাচিত" else "ট্যাপ করে নির্বাচন করুন",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BengaliMoneyUtils.formatTaka(calc.dayTotal),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (calc.dayTotal < BigDecimal.ZERO) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "মোট ${BengaliMoneyUtils.formatTaka(calc.runningTotal)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CalendarGridView(
    yearMonth: YearMonth,
    days: List<DailyCalculation>,
    isBulkMode: Boolean,
    selectedDays: Set<Int>,
    onDayClick: (Int) -> Unit
) {
    val firstDayOfWeek = LocalDate.of(yearMonth.year, yearMonth.monthValue, 1).dayOfWeek.value // 1=Mon..7=Sun
    val leadingBlanks = firstDayOfWeek - 1
    val weekHeaders = listOf("সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি", "রবি")
    val cellItems: List<DailyCalculation?> = List(leadingBlanks) { null } + days

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekHeaders.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(cellItems) { calc ->
                if (calc == null) {
                    Spacer(modifier = Modifier.aspectRatio(1f))
                } else {
                    val isSelected = calc.dayOfMonth in selectedDays
                    val bg = if (calc.status == AttendanceStatus.UNSELECTED) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        statusColor(calc.status).copy(alpha = 0.22f)
                    }
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.95f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .then(
                                if (isSelected || (isBulkMode && calc.dayOfMonth in selectedDays)) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                } else Modifier
                            )
                            .clickable { onDayClick(calc.dayOfMonth) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = BengaliDateUtils.toBengaliDigits(calc.dayOfMonth.toString()),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (calc.otHours > BigDecimal.ZERO) {
                                Text(
                                    text = "+${BengaliMoneyUtils.formatHours(calc.otHours)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DayEditorBottomSheet(
    yearMonth: YearMonth,
    calc: DailyCalculation,
    rates: DerivedRates,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, BigDecimal, Boolean, Boolean) -> Unit,
    onClear: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember(calc.dayOfMonth) { mutableStateOf(calc.status) }
    var otText by remember(calc.dayOfMonth) {
        mutableStateOf(
            if (calc.otHours.signum() == 0) "" else calc.otHours.stripTrailingZeros().toPlainString()
        )
    }
    var nightDuty by remember(calc.dayOfMonth) { mutableStateOf(calc.nightDuty) }
    var tiffin by remember(calc.dayOfMonth) { mutableStateOf(calc.tiffin) }

    val parsedOt = otText.trim().toBigDecimalOrNull()?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
    val date = LocalDate.of(yearMonth.year, yearMonth.monthValue, calc.dayOfMonth)
    val dayShort = BengaliDateUtils.shortDayName(date.dayOfWeek.value)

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
                    text = "${BengaliDateUtils.toBengaliDigits(calc.dayOfMonth.toString())} ${BengaliDateUtils.monthName(yearMonth.monthValue)} ($dayShort)",
                    style = MaterialTheme.typography.headlineSmall
                )
                TextButton(onClick = onClear) {
                    Text("মুছুন", color = MaterialTheme.colorScheme.error)
                }
            }

            Text("অবস্থা নির্বাচন করুন", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AttendanceStatus.entries
                    .filter { it != AttendanceStatus.UNSELECTED }
                    .forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.labelBn) }
                        )
                    }
            }

            OutlinedTextField(
                value = otText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d*$"""))) {
                        otText = input
                    }
                },
                label = { Text("OT ঘণ্টা (দশমিক মান অনুমোদিত)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0", "2", "3", "4", "6").forEach { quick ->
                    FilterChip(
                        selected = otText == quick || (quick == "0" && otText.isEmpty()),
                        onClick = { otText = if (quick == "0") "" else quick },
                        label = { Text(BengaliDateUtils.toBengaliDigits(quick)) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("নাইট ডিউটি", style = MaterialTheme.typography.titleMedium)
                Switch(checked = nightDuty, onCheckedChange = { nightDuty = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("টিফিন", style = MaterialTheme.typography.titleMedium)
                Switch(checked = tiffin, onCheckedChange = { tiffin = it })
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                val dailyPreview = when {
                    status.isPaidDayRate -> rates.dayRate
                    status == AttendanceStatus.ABSENT -> rates.absentDeduction.negate()
                    else -> BigDecimal.ZERO
                }
                Text(
                    text = "দৈনিক বেতন অংশ: ${BengaliMoneyUtils.formatTaka(dailyPreview)}  •  OT: ${BengaliMoneyUtils.formatHours(parsedOt)} ঘণ্টা",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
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
                    Text("বাতিল")
                }
                Button(
                    onClick = { onSave(status, parsedOt, nightDuty, tiffin) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("সংরক্ষণ")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun statusColor(status: AttendanceStatus): Color = when (status) {
    AttendanceStatus.WORKED -> Color(0xFF0F766E)
    AttendanceStatus.SICK_LEAVE -> Color(0xFF0284C7)
    AttendanceStatus.CASUAL_LEAVE -> Color(0xFF2563EB)
    AttendanceStatus.PAID_HOLIDAY -> Color(0xFF7C3AED)
    AttendanceStatus.COMPENSATORY_DUTY -> Color(0xFF059669)
    AttendanceStatus.ABSENT -> Color(0xFFDC2626)
    AttendanceStatus.WEEKLY_OFF -> Color(0xFF64748B)
    AttendanceStatus.SHIPMENT_DUTY -> Color(0xFFD97706)
    AttendanceStatus.UNSELECTED -> Color(0xFF94A3B8)
}
