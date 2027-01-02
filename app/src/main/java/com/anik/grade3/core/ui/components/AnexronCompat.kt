package com.anik.grade3.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anik.grade3.core.ui.theme.AnexronGlass
import com.anik.grade3.core.ui.theme.AnexronPrimary
import com.anik.grade3.core.ui.theme.AnexronSecondary
import com.anik.grade3.core.ui.theme.AnexronTextPrimary

private val edge = Brush.linearGradient(listOf(AnexronPrimary.copy(alpha = 0.6f), AnexronSecondary.copy(alpha = 0.45f)))

@Composable
fun Card(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(containerColor = AnexronGlass.copy(alpha = 0.85f), contentColor = AnexronTextPrimary),
    elevation: CardElevation = CardDefaults.cardElevation(),
    content: @Composable ColumnScope.() -> Unit
) {
    androidx.compose.material3.Card(modifier = modifier, shape = RoundedCornerShape(18.dp), colors = colors, elevation = elevation, border = BorderStroke(1.dp, edge), content = content)
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.alpha(if (enabled) 1f else 0.5f).background(Brush.horizontalGradient(listOf(AnexronSecondary, AnexronPrimary)), shape),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White, disabledContainerColor = Color.Transparent, disabledContentColor = Color.White),
        content = content
    )
}

@Composable
fun AnexronGlassCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(contentPadding),
        elevation = 4.dp,
        content = content
    )
}

@Composable
fun AnexronIconBadge(
    icon: ImageVector,
    tint: Color = AnexronPrimary,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
