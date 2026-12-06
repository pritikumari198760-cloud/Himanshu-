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

private val VerveLightColors = lightColorScheme(
    primary = VerveTerracotta,
    onPrimary = Color.White,
    primaryContainer = VerveTerracottaSoft,
    onPrimaryContainer = VerveTerracottaDeep,
    secondary = VerveEmerald,
    onSecondary = Color.White,
    secondaryContainer = VerveEmeraldSoft,
    onSecondaryContainer = VerveEmerald,
    tertiary = VerveAmber,
    onTertiary = VerveObsidian,
    tertiaryContainer = VerveAmberSoft,
    onTertiaryContainer = VerveObsidian,
    background = VerveAlabaster,
    onBackground = VerveObsidian,
    surface = VerveCardWhite,
    onSurface = VerveObsidian,
    surfaceVariant = VerveParchment,
    onSurfaceVariant = VerveSlate,
    outline = VerveOutline,
    outlineVariant = VerveParchment,
    error = VerveErrorRed,
    onError = Color.White,
    errorContainer = VerveErrorSoft,
    onErrorContainer = VerveErrorRed,
)

private val VerveDarkColors = darkColorScheme(
    primary = VerveCoralLight,
    onPrimary = VerveObsidian,
    primaryContainer = Color(0xFF4F1D12),
    onPrimaryContainer = VerveTerracottaSoft,
    secondary = VerveEmeraldLight,
    onSecondary = VerveObsidian,
    secondaryContainer = Color(0xFF113C30),
    onSecondaryContainer = VerveEmeraldSoft,
    tertiary = VerveAmber,
    onTertiary = VerveObsidian,
    tertiaryContainer = Color(0xFF423009),
    onTertiaryContainer = VerveAmberSoft,
    background = VerveDarkBg,
    onBackground = VerveAlabaster,
    surface = VerveDarkSurface,
    onSurface = VerveAlabaster,
    surfaceVariant = VerveDarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFB3BAC6),
    outline = VerveDarkOutline,
    outlineVariant = VerveDarkSurfaceHigh,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val VerveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VerveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) VerveDarkColors else VerveLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VerveTypography,
        shapes = VerveShapes,
        content = content,
    )
}
