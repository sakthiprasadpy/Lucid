package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CleanCutDarkColorScheme = darkColorScheme(
    primary = CleanCutColors.AccentBlue,
    onPrimary = CleanCutColors.BgBlack,
    primaryContainer = CleanCutColors.SurfaceElevated,
    onPrimaryContainer = CleanCutColors.TextPrimary,
    secondary = CleanCutColors.CleanEmerald,
    onSecondary = CleanCutColors.BgBlack,
    tertiary = CleanCutColors.PickGold,
    onTertiary = CleanCutColors.OnPickDark,
    background = CleanCutColors.BgBlack,
    onBackground = CleanCutColors.TextPrimary,
    surface = CleanCutColors.BgBlack,
    onSurface = CleanCutColors.TextPrimary,
    surfaceVariant = CleanCutColors.SurfaceDark,
    onSurfaceVariant = CleanCutColors.TextMuted,
    surfaceContainerLow = CleanCutColors.SurfaceDark,
    surfaceContainer = CleanCutColors.SurfaceElevated,
    outline = CleanCutColors.Hairline,
    outlineVariant = CleanCutColors.Hairline,
    error = CleanCutColors.FlagCrimson,
    onError = CleanCutColors.TextPrimary
)

@Composable
fun CleanCutTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CleanCutDarkColorScheme,
        typography = CleanCutTypography,
        content = content
    )
}
