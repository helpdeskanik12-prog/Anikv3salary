package com.anik.grade3.feature.dashboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.anik.grade3.core.ui.components.AnexronGlassCard
import com.anik.grade3.core.ui.components.AnexronIconBadge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Restaurant
import com.anik.grade3.core.ui.theme.AnexronPrimary
import com.anik.grade3.core.ui.theme.AnexronSuccess
import com.anik.grade3.core.ui.theme.AnexronWarning
import com.anik.grade3.core.ui.theme.AnexronCoral
import com.anik.grade3.core.ui.theme.AnexronSecondary
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import com.anik.grade3.core.ui.components.Button
import com.anik.grade3.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.anik.grade3.feature.punch.PunchCard
import com.anik.grade3.feature.setup.GradeOnboardingSheet
import java.math.BigDecimal
import java.time.YearMonth

@Composable
fun DashboardScreen(
    onOpenAttendance: () -> Unit,
    onOpenSummary: () -> Unit = {},
    onOpenPunchLog: () -> Unit = {},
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

    var showGradeSheet by remember { mutableStateOf(false) }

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

        // Grade badge & quick setup strip
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showGradeSheet = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "গ্রেড ${BengaliDateUtils.toBengaliDigits(state.selectedGrade.toString())} • ${state.wageTable.name}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.wageTable.isDraft) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "খসড়া",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Fingerprint Punch card (personal record)
        PunchCard(onOpenPunchLog = onOpenPunchLog)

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
                icon = Icons.Outlined.CalendarMonth,
                tint = AnexronPrimary,
                value = "${BengaliDateUtils.toBengaliDigits((summary?.workedDays ?: 0).toString())} দিন",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = stringResource(R.string.card_ot_hours_label),
                icon = Icons.Outlined.Schedule,
                tint = AnexronSuccess,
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
                icon = Icons.Outlined.Paid,
                tint = AnexronWarning,
                value = BengaliMoneyUtils.formatTaka(summary?.attendanceBonus ?: BigDecimal.ZERO),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "অনুপস্থিত",
                icon = Icons.Outlined.EventBusy,
                tint = AnexronCoral,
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
                icon = Icons.Outlined.DarkMode,
                tint = AnexronSecondary,
                value = "${BengaliDateUtils.toBengaliDigits((summary?.nightDutyCount ?: 0).toString())} রাত",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "টিফিন",
                icon = Icons.Outlined.Restaurant,
                tint = AnexronPrimary,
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

        Spacer(modifier = Modifier.height(4.dp))

        // Developer Credit Card
        DeveloperCreditCard()

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showGradeSheet || !state.onboardingCompleted) {
        GradeOnboardingSheet(
            wageTable = state.wageTable,
            initialGrade = state.selectedGrade,
            currentBasic = state.defaultSettings.basic,
            onDismiss = {
                showGradeSheet = false
                viewModel.dismissOnboarding()
            },
            onConfirm = { row, customBasic ->
                showGradeSheet = false
                viewModel.confirmGrade(row, customBasic)
            }
        )
    }
}

@Composable
private fun DeveloperCreditCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.developer_photo),
                contentDescription = "Md. Anik Hossen",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "ডেভেলপার",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "Md. Anik Hossen",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "anikst0177@gmail.com",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    AnexronGlassCard(modifier = modifier, contentPadding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnexronIconBadge(icon = icon, tint = tint)
            Column {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
