package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PlayerColorScheme = darkColorScheme(
    primary = FireOrange,
    onPrimary = TextPrimary,
    primaryContainer = FireOrangeSoft,
    onPrimaryContainer = FireOrange,
    secondary = ChampionshipGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ChampionshipGoldSoft,
    onSecondaryContainer = ChampionshipGold,
    tertiary = EsewaGreen,
    onTertiary = ObsidianBg,
    tertiaryContainer = EsewaGreenSoft,
    onTertiaryContainer = EsewaGreen,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ObsidianDivider,
    error = LiveCrimson,
    onError = TextPrimary,
    errorContainer = LiveCrimsonSoft,
    onErrorContainer = LiveCrimson
)

private val AdminColorScheme = darkColorScheme(
    primary = AdminCyan,
    onPrimary = ObsidianBg,
    primaryContainer = AdminCyanSoft,
    onPrimaryContainer = AdminCyan,
    secondary = ChampionshipGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ChampionshipGoldSoft,
    onSecondaryContainer = ChampionshipGold,
    tertiary = EsewaGreen,
    onTertiary = ObsidianBg,
    tertiaryContainer = EsewaGreenSoft,
    onTertiaryContainer = EsewaGreen,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ObsidianDivider,
    error = LiveCrimson,
    onError = TextPrimary,
    errorContainer = LiveCrimsonSoft,
    onErrorContainer = LiveCrimson
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FireArenaTheme(
    isAdminMode: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (isAdminMode) AdminColorScheme else PlayerColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
