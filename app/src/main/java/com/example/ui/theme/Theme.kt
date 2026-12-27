package com.example.ui.theme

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
data class DoItExtendedColors(
    val isDark: Boolean,
    val income: Color,
    val expense: Color,
    val amberAccent: Color,
    val amberDeep: Color,
    val cyanAccent: Color,
    val headerGlowTop: Color,
    val headerGlowMid: Color,
    val cardBorder: Color,
    val subtleDivider: Color
)

val LocalDoItColors = staticCompositionLocalOf {
    DoItExtendedColors(
        isDark = false,
        income = IncomeGreenLight,
        expense = ExpenseRedLight,
        amberAccent = JagoAmber,
        amberDeep = JagoAmberDeep,
        cyanAccent = JagoCyan,
        headerGlowTop = LightHeaderGlowTop,
        headerGlowMid = LightHeaderGlowMid,
        cardBorder = LightOutline,
        subtleDivider = LightOutline
    )
}

private val LightColorScheme = lightColorScheme(
    primary = JagoAmber,
    onPrimary = Color(0xFF1F1600),
    primaryContainer = Color(0xFFFFEFC9),
    onPrimaryContainer = Color(0xFF3E2900),
    secondary = JagoCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F3FF),
    onSecondaryContainer = Color(0xFF003852),
    tertiary = JagoEmerald,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFECEFF4),
    error = ExpenseRedLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = JagoAmberBright,
    onPrimary = Color(0xFF1F1400),
    primaryContainer = Color(0xFF423010),
    onPrimaryContainer = Color(0xFFFFE6B0),
    secondary = JagoCyan,
    onSecondary = Color(0xFF002030),
    secondaryContainer = Color(0xFF0A3950),
    onSecondaryContainer = Color(0xFFC9EEFF),
    tertiary = IncomeGreenDark,
    onTertiary = Color(0xFF002116),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF202A3B),
    error = ExpenseRedDark,
    onError = Color(0xFF3A080C)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DoItAbieTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) {
        DoItExtendedColors(
            isDark = true,
            income = IncomeGreenDark,
            expense = ExpenseRedDark,
            amberAccent = JagoAmberBright,
            amberDeep = JagoAmber,
            cyanAccent = JagoCyan,
            headerGlowTop = DarkHeaderGlowTop,
            headerGlowMid = DarkHeaderGlowMid,
            cardBorder = DarkOutline,
            subtleDivider = Color(0xFF222C3E)
        )
    } else {
        DoItExtendedColors(
            isDark = false,
            income = IncomeGreenLight,
            expense = ExpenseRedLight,
            amberAccent = JagoAmber,
            amberDeep = JagoAmberDeep,
            cyanAccent = JagoCyan,
            headerGlowTop = LightHeaderGlowTop,
            headerGlowMid = LightHeaderGlowMid,
            cardBorder = LightOutline,
            subtleDivider = Color(0xFFE8ECF2)
        )
    }

    CompositionLocalProvider(LocalDoItColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object DoItTheme {
    val colors: DoItExtendedColors
        @Composable get() = LocalDoItColors.current
}
