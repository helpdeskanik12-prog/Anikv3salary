package com.anik.grade3.feature.summary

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
import com.anik.grade3.core.ui.components.Button
import com.anik.grade3.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.core.ui.components.MonthSwitcherBar
import java.math.BigDecimal
import java.time.YearMonth

@Composable
fun SummaryScreen(
    viewModel: SummaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary

    var arrearsText by remember { mutableStateOf("0") }
    var shortHoursText by remember { mutableStateOf("0") }
    var pfLoanText by remember { mutableStateOf("0") }
    var weeklyAdvanceText by remember { mutableStateOf("0") }
    var apanBazarText by remember { mutableStateOf("0") }
    var compUsedText by remember { mutableStateOf("0") }

    LaunchedEffect(state.selectedMonth, summary?.arrears, summary?.shortHoursDeduction, summary?.pfLoan, summary?.weeklyAdvance, summary?.apanBazar, summary?.compensatoryLeaveUsed) {
        if (summary != null) {
            arrearsText = summary.arrears.toCleanInput()
            shortHoursText = summary.shortHoursDeduction.toCleanInput()
            pfLoanText = summary.pfLoan.toCleanInput()
            weeklyAdvanceText = summary.weeklyAdvance.toCleanInput()
            apanBazarText = summary.apanBazar.toCleanInput()
            compUsedText = summary.compensatoryLeaveUsed.toString()
        }
    }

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

        if (summary != null) {
            // Net Pay highlight card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "সব কর্তনের পর হাতে পাবেন",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = BengaliMoneyUtils.formatTaka(summary.netPay),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Attendance counts
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("হাজিরার সারাংশ", style = MaterialTheme.typography.titleMedium)
                    CountRow("কাজ করেছেন", summary.workedDays)
                    CountRow("সিক লিভ", summary.sickLeaveDays)
                    CountRow("ক্যাজুয়াল লিভ", summary.casualLeaveDays)
                    CountRow("পেইড হলিডে", summary.paidHolidayDays)
                    CountRow("সাপ্তাহিক ছুটি", summary.weeklyOffDays)
                    CountRow("শিপমেন্ট ডিউটি", summary.shipmentDutyDays)
                    CountRow("বিকল্প ছুটি ডিউটি (অর্জিত)", summary.compensatoryDutyDays)
                    CountRow("অনুপস্থিত", summary.absentDays)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "বিকল্প ছুটি ব্যালেন্স",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${BengaliDateUtils.toBengaliDigits(summary.compensatoryLeaveBalance.toString())} দিন (অর্জিত ${BengaliDateUtils.toBengaliDigits(summary.compensatoryLeaveEarned.toString())} / ব্যবহৃত ${BengaliDateUtils.toBengaliDigits(summary.compensatoryLeaveUsed.toString())})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Wage info (informational only)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("মজুরি তথ্য (শুধু তথ্যের জন্য)", style = MaterialTheme.typography.titleMedium)
                    MoneyRow("প্রাপ্য মজুরি দিবস", "${BengaliDateUtils.toBengaliDigits(summary.payableWageDays.toString())} দিন")
                    MoneyRow("প্রতি মজুরি দিবস (মূল বেতন ÷ ৩০)", BengaliMoneyUtils.formatTaka(summary.perWageDay))
                }
            }

            // Earnings
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("আয়", style = MaterialTheme.typography.titleMedium)
                    MoneyRow("দৈনিক হাজিরার বেতন", BengaliMoneyUtils.formatTaka(summary.totalDailyPay))
                    MoneyRow(bonusLabel, BengaliMoneyUtils.formatTaka(summary.attendanceBonus))
                    MoneyRow("Arrears / বকেয়া", BengaliMoneyUtils.formatTaka(summary.arrears))
                    MoneyRow(
                        "ওভারটাইম মোট (${BengaliMoneyUtils.formatHours(summary.totalOtHours)} ঘণ্টা)",
                        BengaliMoneyUtils.formatTaka(summary.totalOtPay)
                    )
                    MoneyRow("নাইট বিল মোট", BengaliMoneyUtils.formatTaka(summary.totalNightPay))
                    MoneyRow("টিফিন বিল মোট", BengaliMoneyUtils.formatTaka(summary.totalTiffinPay))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    MoneyRow(
                        "মোট প্রদানযোগ্য টাকা",
                        BengaliMoneyUtils.formatTaka(summary.totalEarnings),
                        bold = true
                    )
                }
            }

            // Deductions
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("কর্তন", style = MaterialTheme.typography.titleMedium)
                    MoneyRow("কম কর্মঘণ্টা জনিত", BengaliMoneyUtils.formatTaka(summary.shortHoursDeduction))
                    MoneyRow("পি.এফ লোন", BengaliMoneyUtils.formatTaka(summary.pfLoan))
                    MoneyRow("পি.এফ (স্বয়ংক্রিয়)", BengaliMoneyUtils.formatTaka(summary.pf))
                    MoneyRow("রাজস্ব / আয়কর (স্বয়ংক্রিয়)", BengaliMoneyUtils.formatTaka(summary.tax))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    MoneyRow("মোট কর্তন", BengaliMoneyUtils.formatTaka(summary.totalDeductions), bold = true)
                    MoneyRow("ওয়েজলি কর্তন (সাপ্তাহিক অগ্রিম)", BengaliMoneyUtils.formatTaka(summary.weeklyAdvance))
                    MoneyRow("আপন বাজার", BengaliMoneyUtils.formatTaka(summary.apanBazar))
                }
            }

            // Manual inputs editor
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ম্যানুয়াল আয় ও কর্তন লিখুন", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DecimalInput("Arrears / বকেয়া (৳)", arrearsText, Modifier.weight(1f)) {
                            arrearsText = it; viewModel.clearMessage()
                        }
                        DecimalInput("কম কর্মঘণ্টা (৳)", shortHoursText, Modifier.weight(1f)) {
                            shortHoursText = it; viewModel.clearMessage()
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DecimalInput("পি.এফ লোন (৳)", pfLoanText, Modifier.weight(1f)) {
                            pfLoanText = it; viewModel.clearMessage()
                        }
                        DecimalInput("ওয়েজলি কর্তন (৳)", weeklyAdvanceText, Modifier.weight(1f)) {
                            weeklyAdvanceText = it; viewModel.clearMessage()
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DecimalInput("আপন বাজার (৳)", apanBazarText, Modifier.weight(1f)) {
                            apanBazarText = it; viewModel.clearMessage()
                        }
                        DecimalInput("বিকল্প ছুটি ব্যবহার (দিন)", compUsedText, Modifier.weight(1f)) {
                            compUsedText = it; viewModel.clearMessage()
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.saveAdjustments(
                                arrears = arrearsText.toBdZero(),
                                shortHoursDeduction = shortHoursText.toBdZero(),
                                pfLoan = pfLoanText.toBdZero(),
                                weeklyAdvance = weeklyAdvanceText.toBdZero(),
                                apanBazar = apanBazarText.toBdZero(),
                                compensatoryLeaveUsed = compUsedText.trim().toIntOrNull() ?: 0
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("ম্যানুয়াল হিসাব সংরক্ষণ")
                    }
                }
            }

            state.savedMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun CountRow(label: String, count: Int) {
    MoneyRow(label, "${BengaliDateUtils.toBengaliDigits(count.toString())} দিন")
}

@Composable
private fun MoneyRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            else MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun DecimalInput(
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

private fun BigDecimal.toCleanInput(): String {
    val stripped = this.stripTrailingZeros().toPlainString()
    return if (stripped == "-0") "0" else stripped
}

private fun String.toBdZero(): BigDecimal =
    trim().toBigDecimalOrNull()?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
