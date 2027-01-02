package com.anik.grade3.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anik.grade3.R
import com.anik.grade3.core.ui.theme.AnexronGold
import com.anik.grade3.core.ui.theme.AnexronPrimary
import com.anik.grade3.core.ui.theme.AnexronSecondary
import com.anik.grade3.core.ui.theme.AnexronTheme

/**
 * Full-screen deep navy background with calm blue-purple ambient radial glows.
 */
@Composable
fun AnexronBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val extra = AnexronTheme.colors
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                if (extra.isDark) {
                    // Top-left cyan ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AnexronPrimary.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.06f),
                            radius = size.width * 0.85f
                        )
                    )
                    // Mid-right purple ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AnexronSecondary.copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.34f),
                            radius = size.width * 0.8f
                        )
                    )
                    // Subtle lower cyan wash
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AnexronPrimary.copy(alpha = 0.06f), Color.Transparent),
                            center = Offset(size.width * 0.25f, size.height * 0.88f),
                            radius = size.width * 0.7f
                        )
                    )
                }
            },
        content = content
    )
}

/**
 * Layered 3D glass card with subtle gradient, light top edge highlight, soft shadow,
 * optional glow border, and gentle press tilt. Works identically on Android 11 and below.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color? = null,
    topColor: Color? = null,
    bottomColor: Color? = null,
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extra = AnexronTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.7f),
        label = "glass_press_scale"
    )

    val actualTop = topColor ?: extra.cardTop
    val actualBottom = bottomColor ?: extra.cardBottom
    val actualBorder = borderColor ?: extra.cardBorder

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(actualTop, actualBottom)
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            if (extra.isDark) extra.cardTopEdge.copy(alpha = 0.35f) else actualBorder,
            actualBorder.copy(alpha = if (extra.isDark) 0.65f else 0.9f)
        )
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (extra.isDark) elevation else (elevation / 2),
                shape = shape,
                ambientColor = if (extra.isDark) AnexronPrimary.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                spotColor = if (extra.isDark) AnexronSecondary.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)
            )
            .clip(shape)
            .background(brush = gradientBrush)
            .border(
                border = BorderStroke(1.dp, borderBrush),
                shape = shape
            )
            .then(clickModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Calm, high-contrast stat tile used on Dashboard and Summary screens.
 */
@Composable
fun StatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = AnexronPrimary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val extra = AnexronTheme.colors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        borderColor = accentColor.copy(alpha = if (extra.isDark) 0.35f else 0.25f),
        contentPadding = PaddingValues(14.dp),
        elevation = 4.dp,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = if (extra.isDark) 0.18f else 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Gradient primary action button with minimum 52dp touch target and press animation.
 */
@Composable
fun PrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    startColor: Color = AnexronPrimary,
    endColor: Color = AnexronSecondary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.72f),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(16.dp)
    val alpha = if (enabled) 1f else 0.45f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = startColor.copy(alpha = 0.35f),
                spotColor = endColor.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(startColor.copy(alpha = alpha), endColor.copy(alpha = alpha))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.25f * alpha),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Large formatted Bengali currency text.
 */
@Composable
fun MoneyText(
    amountText: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = amountText,
        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Calm empty state card.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(AnexronPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AnexronPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Small ANEXRON emblem + wordmark for Dashboard Top Bar.
 */
@Composable
fun BrandHeader(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.anexron_emblem),
            contentDescription = "ANEXRON",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, AnexronGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
        )
        Text(
            text = "ANEXRON",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Brief, zero-blocking animated brand splash overlay shown on cold start.
 */
@Composable
fun AnexronSplashOverlay(
    visible: Boolean
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(350))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF050D1B), Color(0xFF0A1A33), Color(0xFF050D1B))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF050D1B),
                    border = BorderStroke(1.5.dp, AnexronGold.copy(alpha = 0.5f)),
                    shadowElevation = 18.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.anexron_logo_full),
                        contentDescription = "ANEXRON Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(164.dp)
                    )
                }
                Text(
                    text = "ANEXRON",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.5.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Smart Workforce • Payroll • Intelligence",
                    style = MaterialTheme.typography.labelLarge,
                    color = AnexronPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "স্মার্ট কর্মপরিবেশ, স্মার্ট ভবিষ্যৎ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA6B9D4),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
