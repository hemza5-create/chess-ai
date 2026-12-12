package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val SmartChessGlassScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = CyanGlassBg,
    onPrimaryContainer = CyanTextBright,
    secondary = CloudMint,
    onSecondary = OnElectricCyan,
    secondaryContainer = CloudMintContainer,
    onSecondaryContainer = CloudMint,
    tertiary = BurnishedGold,
    onTertiary = OnBurnishedGold,
    tertiaryContainer = GoldGlassBg,
    onTertiaryContainer = BurnishedGold,
    background = DeepObsidianBg,
    onBackground = IvoryText,
    surface = GlassCardBg,
    onSurface = IvoryText,
    surfaceVariant = GlassCardElevated,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = GlassPillDark,
    surfaceContainerLow = GlassCardBg,
    surfaceContainer = GlassCardBg,
    surfaceContainerHigh = GlassCardElevated,
    surfaceContainerHighest = GlassCardElevated,
    outline = GlassBorder,
    outlineVariant = GlassBorderSubtle,
    error = CrimsonCheck,
    onError = OnCrimson,
    errorContainer = CrimsonContainer,
    onErrorContainer = IvoryText
)

@Composable
fun RuqaaChessTheme(
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = SmartChessGlassScheme,
            typography = RuqaaTypography,
            content = content
        )
    }
}
