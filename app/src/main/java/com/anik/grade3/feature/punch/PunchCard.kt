package com.anik.grade3.feature.punch

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.core.ui.components.GlassCard
import com.anik.grade3.core.ui.theme.AnexronError
import com.anik.grade3.core.ui.theme.AnexronPrimary
import com.anik.grade3.core.ui.theme.AnexronSecondary
import com.anik.grade3.core.ui.theme.AnexronSuccess
import com.anik.grade3.core.ui.theme.AnexronTheme
import com.anik.grade3.core.ui.theme.AnexronWarning
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.calculator.TimeOtEngine
import com.anik.grade3.domain.model.ShiftType
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * ANEXRON Round-2 Hero Fingerprint Punch Card.
 * Preserves 100% of real Phase 12 BiometricPrompt, missing-OUT alerts, correction dialog,
 * and day-money summary while elevating the visual craft with a 140dp glowing round button,
 * live clock, scan arc, success tick, light haptic, and info popover.
 */
@Composable
fun PunchCard(
    modifier: Modifier = Modifier,
    onOpenPunchLog: () -> Unit = {},
    viewModel: PunchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val extra = AnexronTheme.colors

    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val clockFormatter = remember { DateTimeFormatter.ofPattern("hh:mm:ss a") }
    var currentTimeText by remember { mutableStateOf(LocalTime.now().format(clockFormatter)) }
    var editingRecord by remember { mutableStateOf<PunchRecordEntity?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var showSuccessTick by remember { mutableStateOf(false) }

    val motionEnabled = remember {
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    }

    // Live clock ticker
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = LocalTime.now().format(clockFormatter)
            delay(1_000L)
        }
    }

    val pulseScale = remember { Animatable(1f) }
    LaunchedEffect(state.successPulseTick) {
        if (state.successPulseTick > 0) {
            isScanning = false
            showSuccessTick = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (motionEnabled) {
                pulseScale.animateTo(1.07f, animationSpec = tween(130))
                pulseScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f))
            }
            delay(1_800L)
            showSuccessTick = false
        }
    }

    LaunchedEffect(state.message, state.isError) {
        if (state.message != null) {
            isScanning = false
        }
    }

    val isIn = state.isWaitingForOut
    val accent = when {
        showSuccessTick -> AnexronSuccess
        isIn -> AnexronWarning
        else -> AnexronPrimary
    }

    val infiniteTransition = rememberInfiniteTransition(label = "punch_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val scanAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_angle"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale = if (isPressed) 0.94f else 1f

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = accent.copy(alpha = if (extra.isDark) 0.50f else 0.35f),
        topColor = if (extra.isDark) Color(0xFF0C223B) else Color(0xFFEAF8FF),
        bottomColor = if (extra.isDark) Color(0xFF091526) else Color(0xFFFFFFFF),
        elevation = 12.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: status chip + live clock + info icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (isIn) "ডিউটি চলছে (IN)" else "পাঞ্চ করতে প্রস্তুত",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = currentTimeText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "তথ্য ও নীতিমালা",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Missing OUT reminder banner (never guesses OUT time)
            state.missingOutPunches.firstOrNull()?.let { missing ->
                Surface(
                    color = AnexronError.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AnexronError.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = AnexronError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${BengaliDateUtils.toBengaliDigits(missing.yearMonth)}-${BengaliDateUtils.toBengaliDigits(missing.dayOfMonth.toString())} আউট পাঞ্চ বাকি।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = { editingRecord = missing }) {
                            Text("সংশোধন", color = AnexronError)
                        }
                    }
                }
            }

            // 140dp Hero Round Fingerprint Button with pulsing glow rings & scan arc
            Box(
                modifier = Modifier
                    .size(172.dp)
                    .scale(pulseScale.value),
                contentAlignment = Alignment.Center
            ) {
                // Outer ambient breathing ring
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = if (motionEnabled) glowPulse else 1f
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (motionEnabled) glowAlpha else 0.22f),
                                Color.Transparent
                            )
                        ),
                        radius = size.minDimension / 2f
                    )
                    // Luminous outer halo ring
                    drawCircle(
                        color = accent.copy(alpha = 0.35f),
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Sweeping scan arc during auth or subtle static arc
                    if (isScanning && motionEnabled) {
                        drawArc(
                            color = AnexronPrimary,
                            startAngle = scanAngle,
                            sweepAngle = 95f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // 140dp tactile fingerprint circle
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (extra.isDark) {
                                    listOf(
                                        accent.copy(alpha = 0.22f),
                                        Color(0xFF0A1D33)
                                    )
                                } else {
                                    listOf(accent.copy(alpha = 0.20f), Color(0xFFFFFFFF))
                                }
                            )
                        )
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    accent,
                                    if (isIn) Color(0xFFF59E0B) else AnexronSecondary
                                )
                            ),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.clearMessage()
                            val activity = BiometricPunchHelper.findFragmentActivity(context)
                            if (activity == null) {
                                viewModel.onAuthenticationError("ফিঙ্গারপ্রিন্ট ডায়ালগ খোলা যায়নি।")
                            } else {
                                isScanning = true
                                BiometricPunchHelper.authenticate(
                                    activity = activity,
                                    isCheckOut = state.isWaitingForOut,
                                    onSuccess = {
                                        viewModel.onAuthenticationSucceeded()
                                    },
                                    onError = { err ->
                                        isScanning = false
                                        viewModel.onAuthenticationError(err)
                                    }
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSuccessTick,
                        enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.55f)),
                        exit = fadeOut(tween(180))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "সফল",
                            tint = AnexronSuccess,
                            modifier = Modifier.size(66.dp)
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !showSuccessTick,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = if (isIn) "পাঞ্চ আউট" else "পাঞ্চ ইন",
                            tint = accent,
                            modifier = Modifier.size(68.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isIn) "পাঞ্চ আউট (OUT)" else "পাঞ্চ ইন (IN)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                val shiftHint = state.latestPunch?.let { last ->
                    runCatching { ShiftType.valueOf(last.shiftTypeName).labelBn }.getOrNull()
                } ?: "ডে শিফট"
                Text(
                    text = "ছুঁয়ে ফিঙ্গারপ্রিন্ট দিন • $shiftHint",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            state.message?.let { msg ->
                val bannerColor = if (state.isError) AnexronError else AnexronSuccess
                Surface(
                    color = bannerColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Compact Today's / Latest IN & OUT pill row
            state.latestPunch?.let { last ->
                val zone = ZoneId.systemDefault()
                val inText = Instant.ofEpochMilli(last.punchInEpochMs)
                    .atZone(zone)
                    .toLocalTime()
                    .format(timeFormatter)
                val outText = last.punchOutEpochMs?.let {
                    Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(timeFormatter)
                } ?: "বাকি"
                val shiftLabel = runCatching { ShiftType.valueOf(last.shiftTypeName).labelBn }
                    .getOrDefault("ডে শিফট")
                val otBd = last.otHours.toBigDecimalOrNull() ?: BigDecimal.ZERO

                Surface(
                    color = if (extra.isDark) Color(0xFF0A1729) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, extra.cardBorder, RoundedCornerShape(14.dp))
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
                                text = "সর্বশেষ: ${BengaliDateUtils.toBengaliDigits(last.yearMonth)}-${BengaliDateUtils.toBengaliDigits(last.dayOfMonth.toString())} • $shiftLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { editingRecord = last },
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = AnexronPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("সম্পাদনা", color = AnexronPrimary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            text = "IN: $inText  |  OUT: $outText  |  OT: ${BengaliMoneyUtils.formatHours(otBd)} ঘণ্টা",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (last.punchOutEpochMs != null) {
                            val tags = buildList {
                                if (last.qualifiesForTiffin) add("টিফিন ✓")
                                if (last.qualifiesForNightBill) add("নাইট বিল ✓")
                                if (last.shortMinutes > 0L) add("শর্ট: ${TimeOtEngine.formatDurationBn(last.shortMinutes)}")
                                if (last.isManualCorrection) add("সংশোধিত")
                            }
                            if (tags.isNotEmpty()) {
                                Text(
                                    text = tags.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = AnexronSuccess
                                )
                            }
                            state.lastDayMoney?.let { m ->
                                Text(
                                    text = "OT: ${BengaliMoneyUtils.formatTaka(m.otPay)} • টিফিন: ${BengaliMoneyUtils.formatTaka(m.tiffinPay)} • নাইট: ${BengaliMoneyUtils.formatTaka(m.nightPay)} • মোট: ${BengaliMoneyUtils.formatTaka(m.dayTotal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onOpenPunchLog,
                    modifier = Modifier.height(40.dp)
                ) {
                    Text(
                        text = "পাঞ্চ লগ ও সংশোধন →",
                        color = AnexronPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("ফিঙ্গারপ্রিন্ট পাঞ্চ তথ্য") },
            text = {
                Text(
                    "• আউট পাঞ্চে হাজিরা ও ওভারটাইম (OT) স্বয়ংক্রিয়ভাবে সিঙ্ক হয়।\n" +
                        "• এটি আপনার ব্যক্তিগত হিসাবের রেকর্ড, ফ্যাক্টরির অফিসিয়াল হাজিরা নয়।\n" +
                        "• অ্যাপ কখনো আপনার ফিঙ্গারপ্রিন্ট পড়ে বা সংরক্ষণ করে না।"
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("ঠিক আছে", color = AnexronPrimary)
                }
            }
        )
    }

    editingRecord?.let { target ->
        PunchCorrectionDialog(
            record = target,
            onDismiss = { editingRecord = null },
            onSave = { newIn, newOut, status, note ->
                viewModel.correctPunch(target.id, newIn, newOut, status, note)
                editingRecord = null
            }
        )
    }
}
