package com.anik.grade3.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anik.grade3.BuildConfig
import com.anik.grade3.R
import com.anik.grade3.core.ui.components.GlassCard
import com.anik.grade3.core.ui.theme.AnexronGold
import com.anik.grade3.core.ui.theme.AnexronPrimary
import com.anik.grade3.core.ui.theme.AnexronSecondarySoft
import com.anik.grade3.core.ui.theme.AnexronSuccess
import com.anik.grade3.core.ui.theme.AnexronTheme

/**
 * "আরও" screen — strictly contains ONLY real existing features:
 * Profile/ID Card, History & Punch Log, Settings & Backup, and About (full ANEXRON logo + developer credit).
 */
@Composable
fun MoreScreen(
    onOpenIdentity: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaySlip: () -> Unit = {},
    onOpenAttendance: () -> Unit = {},
    onOpenSummary: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "সব ফিচার",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        MoreMenuItem(
            icon = Icons.Outlined.Badge,
            accent = AnexronPrimary,
            title = "আইডেন্টিটি ও আইডি কার্ড",
            subtitle = "প্রোফাইল, কোম্পানির নাম, ছবি ও অফলাইন OCR স্ক্যান",
            onClick = onOpenIdentity
        )

        MoreMenuItem(
            icon = Icons.Outlined.History,
            accent = AnexronSecondarySoft,
            title = "ইতিহাস ও পাঞ্চ লগ",
            subtitle = "বিগত মাসের বেতন সারাংশ এবং পাঞ্চ রেকর্ড সংশোধন",
            onClick = onOpenHistory
        )

        MoreMenuItem(
            icon = Icons.Outlined.Settings,
            accent = AnexronSuccess,
            title = "সেটিংস ও ব্যাকআপ",
            subtitle = "বেতনের হার, থিম, পাঞ্চ নিয়ম ও অফলাইন JSON ব্যাকআপ",
            onClick = onOpenSettings
        )

        Spacer(modifier = Modifier.height(6.dp))

        // About Card (full logo shown here and on Splash only)
        GlassCard(
            borderColor = AnexronGold.copy(alpha = if (AnexronTheme.colors.isDark) 0.4f else 0.3f),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = AnexronGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "অ্যাপ সম্পর্কে",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF050D1B),
                    border = BorderStroke(1.dp, AnexronGold.copy(alpha = 0.45f))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.anexron_logo_full),
                        contentDescription = "ANEXRON Full Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(104.dp)
                    )
                }

                Text(
                    text = "ANEXRON",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Smart Workforce • Payroll • Intelligence",
                    style = MaterialTheme.typography.labelMedium,
                    color = AnexronPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "স্মার্ট কর্মপরিবেশ, স্মার্ট ভবিষ্যৎ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "ভার্সন ${BuildConfig.VERSION_NAME} • ১০০% অফলাইন",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Developer Credit Card
        GlassCard(
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.developer_photo),
                    contentDescription = "Md. Anik Hossen",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(2.dp, AnexronPrimary, CircleShape)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        color = AnexronPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "ডেভেলপার",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = AnexronPrimary,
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
                            tint = AnexronPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "anikst0177@gmail.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MoreMenuItem(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    GlassCard(
        borderColor = accent.copy(alpha = if (AnexronTheme.colors.isDark) 0.32f else 0.22f),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
