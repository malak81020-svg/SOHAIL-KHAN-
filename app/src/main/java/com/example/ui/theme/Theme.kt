package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SmsLightColorScheme = lightColorScheme(
    primary = PrimaryPurple,
    onPrimary = PureWhite,
    primaryContainer = LightPurpleContainer,
    onPrimaryContainer = DeepPurple,
    secondary = SecondaryPurple,
    onSecondary = PureWhite,
    secondaryContainer = SoftBlueContainer,
    onSecondaryContainer = AccentBlue,
    tertiary = AccentGold,
    onTertiary = DarkNavy,
    tertiaryContainer = SoftGoldContainer,
    onTertiaryContainer = DarkNavy,
    background = SoftLavender,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFEDE9FE),
    onSurfaceVariant = Color(0xFF475569),
    outline = BorderLight,
    error = AccentRed,
    onError = PureWhite,
    errorContainer = SoftRedContainer,
    onErrorContainer = AccentRed
)

private val SmsDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = DarkNavy,
    primaryContainer = DeepPurple,
    onPrimaryContainer = SoftLavender,
    secondary = Color(0xFF818CF8),
    onSecondary = DarkNavy,
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = SoftBlueContainer,
    tertiary = AccentGold,
    onTertiary = DarkNavy,
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF8FAFC),
    surface = DarkNavy,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkNavySurface,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = DarkNavy,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = SoftRedContainer
)

val SmsShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SmsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SmsDarkColorScheme else SmsLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SmsTypography,
        shapes = SmsShapes,
        content = content
    )
}
