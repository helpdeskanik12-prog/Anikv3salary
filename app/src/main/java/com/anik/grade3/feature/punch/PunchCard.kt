package com.anik.grade3.feature.punch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.calculator.TimeOtEngine
import com.anik.grade3.domain.model.ShiftType
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PunchCard(
    modifier: Modifier = Modifier,
    onOpenPunchLog: () -> Unit = {},
    viewModel: PunchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scale = remember { Animatable(1f) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    var editingRecord by remember { mutableStateOf<PunchRecordEntity?>(null) }

    LaunchedEffect(state.successPulseTick) {
        if (state.successPulseTick > 0) {
            scale.animateTo(1.06f, animationSpec = tween(140))
            scale.animateTo(1f, animationSpec = tween(180))
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ফিঙ্গারপ্রিন্ট পাঞ্চ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    color = if (state.isWaitingForOut) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = if (state.isWaitingForOut) "ডিউটি চলছে (IN)" else "পাঞ্চ করতে প্রস্তুত",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.isWaitingForOut) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Missing OUT reminder banner (never guesses OUT time)
            state.missingOutPunches.firstOrNull()?.let { missing ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${BengaliDateUtils.toBengaliDigits(missing.yearMonth)}-${BengaliDateUtils.toBengaliDigits(missing.dayOfMonth.toString())} তারিখের আউট পাঞ্চ বাকি আছে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        TextButton(onClick = { editingRecord = missing }) {
                            Text("সংশোধন")
                        }
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.clearMessage()
                    val activity = BiometricPunchHelper.findFragmentActivity(context)
                    if (activity == null) {
                        viewModel.onAuthenticationError("ফিঙ্গারপ্রিন্ট ডায়ালগ খোলা যায়নি।")
                    } else {
                        BiometricPunchHelper.authenticate(
                            activity = activity,
                            isCheckOut = state.isWaitingForOut,
                            onSuccess = viewModel::onAuthenticationSucceeded,
                            onError = viewModel::onAuthenticationError
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isWaitingForOut) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .scale(scale.value)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.isWaitingForOut) "পাঞ্চ আউট (OUT)" else "পাঞ্চ ইন (IN)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            state.message?.let { msg ->
                Surface(
                    color = if (state.isError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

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
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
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
                            TextButton(onClick = { editingRecord = last }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("সম্পাদনা")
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
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            state.lastDayMoney?.let { m ->
                                Text(
                                    text = "OT টাকা: ${BengaliMoneyUtils.formatTaka(m.otPay)} • টিফিন: ${BengaliMoneyUtils.formatTaka(m.tiffinPay)} • নাইট: ${BengaliMoneyUtils.formatTaka(m.nightPay)} • মোট: ${BengaliMoneyUtils.formatTaka(m.dayTotal)}",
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "আউট পাঞ্চে হাজিরা ও OT অটো সিঙ্ক হয়।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                androidx.compose.material3.TextButton(onClick = onOpenPunchLog) {
                    Text("লগ ও সংশোধন")
                }
            }

            Text(
                text = "নোট: এটি আপনার ব্যক্তিগত রেকর্ড, ফ্যাক্টরির অফিসিয়াল হাজিরা নয়। অ্যাপ কখনো আপনার ফিঙ্গারপ্রিন্ট পড়ে বা সংরক্ষণ করে না।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
