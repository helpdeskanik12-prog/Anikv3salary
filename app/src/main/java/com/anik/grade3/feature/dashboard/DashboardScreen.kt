package com.anik.grade3.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.R
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.core.ui.components.MonthSwitcherBar
import com.anik.grade3.domain.model.AttendanceStatus
import java.math.BigDecimal
import java.time.YearMonth

@Composable
fun DashboardScreen(
    onOpenAttendance: () -> Unit,
    onOpenSummary: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary
    val isMonthNotEnded = state.selectedMonth >= YearMonth.now()
    val bonusLabel = if (summary != null && summary.absentDays == 0 && isMonthNotEnded) {
        "হাজিরা বোনাস (সম্ভাব্য)"
    } else {
        "হাজিরা বোনাস"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MonthSwitcherBar(
            yearMonth = state.selectedMonth,
            onPrevious = viewModel::previousMonth,
            onNext = viewModel::nextMonth
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.card_net_pay_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = BengaliMoneyUtils.formatTaka(summary?.netPay ?: BigDecimal.ZERO),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "মোট আয়: ${BengaliMoneyUtils.formatTaka(summary?.totalEarnings ?: BigDecimal.ZERO)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "কর্তন: ${BengaliMoneyUtils.formatTaka(summary?.totalDeductions ?: BigDecimal.ZERO)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = stringResource(R.string.card_days_worked_label),
                value = "${BengaliDateUtils.toBengaliDigits((summary?.workedDays ?: 0).toString())} দিন",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = stringResource(R.string.card_ot_hours_label),
                value = "${BengaliMoneyUtils.formatHours(summary?.totalOtHours ?: BigDecimal.ZERO)} ঘণ্টা",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = bonusLabel,
                value = BengaliMoneyUtils.formatTaka(summary?.attendanceBonus ?: BigDecimal.ZERO),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "অনুপস্থিত",
                value = "${BengaliDateUtils.toBengaliDigits((summary?.absentDays ?: 0).toString())} দিন",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "নাইট ডিউটি",
                value = "${BengaliDateUtils.toBengaliDigits((summary?.nightDutyCount ?: 0).toString())} রাত",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "টিফিন",
                value = "${BengaliDateUtils.toBengaliDigits((summary?.tiffinCount ?: 0).toString())} দিন",
                modifier = Modifier.weight(1f)
            )
        }

        Button(
            onClick = onOpenAttendance,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            val todayHint = if (state.todayStatus != AttendanceStatus.UNSELECTED) {
                " (${state.todayStatus.labelBn})"
            } else ""
            Text(
                text = "${stringResource(R.string.quick_attendance_btn)}$todayHint",
                style = MaterialTheme.typography.titleMedium
            )
        }

        OutlinedButton(
            onClick = onOpenSummary,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("সম্পূর্ণ সারাংশ ও কর্তন দেখুন")
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
