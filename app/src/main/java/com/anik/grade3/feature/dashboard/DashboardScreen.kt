package com.anik.grade3.feature.dashboard

import android.animation.ValueAnimator
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.core.ui.components.GlassCard
import com.anik.grade3.core.ui.components.MonthSwitcherBar
import com.anik.grade3.core.ui.components.PrimaryGradientButton
import com.anik.grade3.core.ui.theme.AnexronCoral
import com.anik.grade3.core.ui.theme.AnexronGold
import com.anik.grade3.core.ui.theme.AnexronPrimary
import com.anik.grade3.core.ui.theme.AnexronSecondary
import com.anik.grade3.core.ui.theme.AnexronSecondarySoft
import com.anik.grade3.core.ui.theme.AnexronSuccess
import com.anik.grade3.core.ui.theme.AnexronTheme
import com.anik.grade3.core.ui.theme.AnexronWarning
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.feature.punch.PunchCard
import com.anik.grade3.feature.setup.GradeOnboardingSheet
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

/**
 * ANEXRON Round-2 Step 1: Premium Dashboard.
 * - Merged Profile + Grade/Gazette card at top (tap card → Identity, tap grade chip → Grade sheet)
 * - 140dp Hero Fingerprint PunchCard
 * - Gradient Net Salary Hero Card with count-up + Earnings/Deductions icon chips
 * - 2×3 Stat Tiles with larger numbers, glowing icons & staggered entrance (once)
 * - Developer Credit Card intentionally removed (lives in আরও / MoreScreen only)
 */
@Composable
fun DashboardScreen(
    onOpenAttendance: () -> Unit,
    onOpenSummary: () -> Unit = {},
    onOpenPunchLog: () -> Unit = {},
    onOpenIdentity: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary
    val profile = state.profile
    val extra = AnexronTheme.colors

    val isMonthNotEnded = state.selectedMonth >= YearMonth.now()
    val bonusLabel = if (summary != null && summary.absentDays == 0 && isMonthNotEnded) {
        "হাজিরা বোনাস (সম্ভাব্য)"
    } else {
        "হাজিরা বোনাস"
    }

    var showGradeSheet by remember { mutableStateOf(false) }

    val motionEnabled = remember {
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    }

    // Staggered entrance once on first composition
    val entranceProgress = remember { Animatable(if (motionEnabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (motionEnabled) {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
    }

    // Smooth Net Pay count-up
    val targetNet = (summary?.netPay ?: BigDecimal.ZERO).toFloat()
    val animatedNetFloat by animateFloatAsState(
        targetValue = targetNet,
        animationSpec = if (motionEnabled) tween(650, easing = FastOutSlowInEasing) else tween(0),
        label = "net_pay_countup"
    )
    val displayedNetBd = remember(animatedNetFloat) {
        BigDecimal.valueOf(animatedNetFloat.toDouble()).setScale(2, RoundingMode.HALF_UP)
    }

    val avatarBitmap = remember(profile.photoPath) {
        val path = profile.photoPath
        if (path.isNotBlank() && File(path).exists()) {
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Merged Profile & Grade Card
        GlassCard(
            modifier = Modifier.staggeredEntrance(entranceProgress.value, 0f),
            shape = RoundedCornerShape(18.dp),
            borderColor = AnexronPrimary.copy(alpha = if (extra.isDark) 0.36f else 0.25f),
            contentPadding = PaddingValues(14.dp),
            onClick = onOpenIdentity
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Round avatar with cyan→purple gradient ring
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(AnexronPrimary, AnexronSecondary))
                        )
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(if (extra.isDark) Color(0xFF0A1729) else Color(0xFFEAF2FA)),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "প্রোফাইল ছবি",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = AnexronPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = profile.name.ifBlank { "কর্মীর নাম যোগ করুন" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metaLine = buildList {
                        if (profile.employeeId.isNotBlank()) add(profile.employeeId)
                        if (profile.designation.isNotBlank()) add(profile.designation)
                    }.joinToString(" • ")

                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = profile.factory.ifBlank { "কোম্পানির নাম যোগ করতে ট্যাপ করুন" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (profile.factory.isNotBlank()) AnexronPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Merged Grade • Gazette chip (tapping opens Grade sheet)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = AnexronSecondarySoft.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { showGradeSheet = true }
                        ) {
                            Text(
                                text = "গ্রেড ${BengaliDateUtils.toBengaliDigits(state.selectedGrade.toString())} • ${state.wageTable.name}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (extra.isDark) Color(0xFFE5D2FF) else AnexronSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.wageTable.isDraft) {
                            Surface(
                                color = AnexronWarning.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "খসড়া",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = AnexronWarning,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Hero Fingerprint Punch Card (140dp round button)
        Box(modifier = Modifier.staggeredEntrance(entranceProgress.value, 0.12f)) {
            PunchCard(onOpenPunchLog = onOpenPunchLog)
        }

        // 3. Compact Month Switcher
        Box(modifier = Modifier.staggeredEntrance(entranceProgress.value, 0.22f)) {
            MonthSwitcherBar(
                yearMonth = state.selectedMonth,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )
        }

        // 4. Net Salary Gradient Hero Card with count-up + two icon chips
        GlassCard(
            modifier = Modifier.staggeredEntrance(entranceProgress.value, 0.30f),
            shape = RoundedCornerShape(18.dp),
            borderColor = AnexronPrimary.copy(alpha = if (extra.isDark) 0.45f else 0.3f),
            topColor = if (extra.isDark) Color(0xFF143154) else Color(0xFFE7F5FF),
            bottomColor = if (extra.isDark) Color(0xFF28194E) else Color(0xFFF3ECFF),
            elevation = 10.dp,
            contentPadding = PaddingValues(18.dp),
            onClick = onOpenSummary
        ) {
            Text(
                text = "সম্ভাব্য নিট বেতন",
                style = MaterialTheme.typography.labelLarge,
                color = if (extra.isDark) Color(0xFFB8CCE6) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = BengaliMoneyUtils.formatTaka(displayedNetBd),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = if (extra.isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryChip(
                    label = "আয় ${BengaliMoneyUtils.formatTaka(summary?.totalEarnings ?: BigDecimal.ZERO)}",
                    icon = Icons.Outlined.ArrowUpward,
                    tint = AnexronSuccess,
                    modifier = Modifier.weight(1f)
                )
                SummaryChip(
                    label = "কর্তন ${BengaliMoneyUtils.formatTaka(summary?.totalDeductions ?: BigDecimal.ZERO)}",
                    icon = Icons.Outlined.ArrowDownward,
                    tint = AnexronCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. 2×3 Stat Tiles (larger numbers + glowing icon badges)
        Column(
            modifier = Modifier.staggeredEntrance(entranceProgress.value, 0.42f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardStatTile(
                    title = "কাজ করেছেন",
                    value = "${BengaliDateUtils.toBengaliDigits((summary?.workedDays ?: 0).toString())} দিন",
                    icon = Icons.Outlined.CalendarMonth,
                    accent = AnexronPrimary,
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    title = "ওভারটাইম",
                    value = "${BengaliMoneyUtils.formatHours(summary?.totalOtHours ?: BigDecimal.ZERO)} ঘণ্টা",
                    icon = Icons.Outlined.Schedule,
                    accent = AnexronSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardStatTile(
                    title = bonusLabel,
                    value = BengaliMoneyUtils.formatTaka(summary?.attendanceBonus ?: BigDecimal.ZERO),
                    icon = Icons.Outlined.Paid,
                    accent = AnexronGold,
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    title = "অনুপস্থিত",
                    value = "${BengaliDateUtils.toBengaliDigits((summary?.absentDays ?: 0).toString())} দিন",
                    icon = Icons.Outlined.EventBusy,
                    accent = AnexronCoral,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardStatTile(
                    title = "নাইট ডিউটি",
                    value = "${BengaliDateUtils.toBengaliDigits((summary?.nightDutyCount ?: 0).toString())} রাত",
                    icon = Icons.Outlined.DarkMode,
                    accent = AnexronSecondarySoft,
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    title = "টিফিন",
                    value = "${BengaliDateUtils.toBengaliDigits((summary?.tiffinCount ?: 0).toString())} দিন",
                    icon = Icons.Outlined.Restaurant,
                    accent = AnexronPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. Quick Actions
        val todayHint = if (state.todayStatus != AttendanceStatus.UNSELECTED) {
            " (${state.todayStatus.labelBn})"
        } else ""
        PrimaryGradientButton(
            text = "আজকের হাজিরা$todayHint",
            icon = Icons.Outlined.CalendarToday,
            onClick = onOpenAttendance
        )

        OutlinedButton(
            onClick = onOpenSummary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Summarize,
                contentDescription = null,
                tint = AnexronPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "সম্পূর্ণ সারাংশ ও কর্তন দেখুন",
                color = AnexronPrimary,
                style = MaterialTheme.typography.labelLarge
            )
        }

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
private fun SummaryChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val extra = AnexronTheme.colors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        borderColor = accent.copy(alpha = if (extra.isDark) 0.32f else 0.22f),
        contentPadding = PaddingValues(12.dp),
        elevation = 4.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (extra.isDark) 0.32f else 0.22f),
                                accent.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun Modifier.staggeredEntrance(progress: Float, delayFraction: Float): Modifier {
    val adjusted = ((progress - delayFraction) / (1f - delayFraction)).coerceIn(0f, 1f)
    return this.graphicsLayer {
        alpha = adjusted
        translationY = (1f - adjusted) * 28f
    }
}
