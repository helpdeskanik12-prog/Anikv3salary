package com.anik.grade3.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AnexronExtraColors(
    val isDark: Boolean,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val error: Color,
    val gold: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val cardTopEdge: Color,
    val navBarSurface: Color
)

private val DarkExtraColors = AnexronExtraColors(
    isDark = true,
    primaryGlow = AnexronPrimary,
    secondaryGlow = AnexronSecondary,
    success = AnexronSuccess,
    successContainer = DarkSuccessContainer,
    onSuccessContainer = DarkOnSuccessContainer,
    warning = AnexronWarning,
    warningContainer = DarkWarningContainer,
    onWarningContainer = DarkOnWarningContainer,
    error = AnexronError,
    gold = AnexronGold,
    cardTop = Color(0xFF152540),
    cardBottom = Color(0xFF0D182A),
    cardBorder = Color(0xFF263B5C),
    cardTopEdge = Color(0x33FFFFFF),
    navBarSurface = Color(0xFF081223)
)

private val LightExtraColors = AnexronExtraColors(
    isDark = false,
    primaryGlow = LightPrimary,
    secondaryGlow = LightSecondary,
    success = Color(0xFF059669),
    successContainer = Color(0xFFD1FAE5),
    onSuccessContainer = Color(0xFF064E3B),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    error = ErrorColor,
    gold = Color(0xFFB45309),
    cardTop = Color(0xFFFFFFFF),
    cardBottom = Color(0xFFF6F9FD),
    cardBorder = Color(0xFFCBD9E8),
    cardTopEdge = Color(0xFFFFFFFF),
    navBarSurface = Color(0xFFFFFFFF)
)

val LocalAnexronColors = staticCompositionLocalOf { DarkExtraColors }

private val DarkColorScheme = darkColorScheme(
    primary = AnexronPrimary,
    onPrimary = Color(0xFF001C2B),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = AnexronSecondarySoft,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = AnexronWarning,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = DarkWarningContainer,
    onTertiaryContainer = DarkOnWarningContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = AnexronError,
    onError = Color(0xFFFFFFFF),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = ErrorColor,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

val AnexronShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object AnexronTheme {
    val colors: AnexronExtraColors
        @Composable get() = LocalAnexronColors.current
}

@Composable
fun Grade3SalaryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalAnexronColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Grade3Typography,
            shapes = AnexronShapes,
            content = content
        )
    }
}
