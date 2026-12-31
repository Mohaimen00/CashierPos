package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

@Composable
fun MyApplicationTheme(
    themePreset: AppThemePreset = AppThemePreset.GRAPHITE,
    isLightMode: Boolean = false,
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(themePreset, isLightMode) {
        if (isLightMode) {
            lightColorScheme(
                primary = themePreset.lightPrimary,
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = themePreset.lightPrimaryContainer,
                onPrimaryContainer = themePreset.lightOnPrimaryContainer,
                secondary = themePreset.lightSecondary,
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = themePreset.lightSecondaryContainer,
                onSecondaryContainer = themePreset.lightOnPrimaryContainer,
                tertiary = themePreset.lightSecondary,
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = themePreset.lightPrimaryContainer,
                onTertiaryContainer = themePreset.lightOnPrimaryContainer,
                background = themePreset.lightBackground,
                onBackground = themePreset.lightOnSurface,
                surface = CalmLightSurface,
                onSurface = themePreset.lightOnSurface,
                surfaceVariant = themePreset.lightSurfaceElevated,
                onSurfaceVariant = themePreset.lightOnSurfaceVariant,
                surfaceTint = themePreset.lightPrimary,
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = themePreset.lightTopBarControl,
                surfaceContainer = themePreset.lightBarSurface,
                surfaceContainerHigh = themePreset.lightSecondaryContainer,
                surfaceContainerHighest = themePreset.lightSurfaceHighest,
                outline = themePreset.lightOutline,
                outlineVariant = themePreset.lightOutlineVariant,
                error = SoftErrorLight,
                onError = Color(0xFFFFFFFF)
            )
        } else {
            darkColorScheme(
                primary = themePreset.primary,
                onPrimary = themePreset.onPrimary,
                primaryContainer = themePreset.primaryContainer,
                onPrimaryContainer = themePreset.onPrimaryContainer,
                secondary = themePreset.secondary,
                onSecondary = themePreset.onPrimary,
                secondaryContainer = themePreset.darkSurfaceVariant,
                onSecondaryContainer = TextPrimaryDark,
                tertiary = themePreset.secondary,
                onTertiary = themePreset.onPrimary,
                background = themePreset.darkBackground,
                onBackground = TextPrimaryDark,
                surface = themePreset.darkSurface,
                onSurface = TextPrimaryDark,
                surfaceVariant = themePreset.darkSurfaceElevated,
                onSurfaceVariant = TextSecondaryDark,
                surfaceContainerLowest = themePreset.darkSurfaceContainerLowest,
                surfaceContainerLow = themePreset.darkSurfaceElevated,
                surfaceContainer = themePreset.darkSurface,
                surfaceContainerHigh = themePreset.darkSurfaceVariant,
                surfaceContainerHighest = themePreset.darkSurfaceContainerHighest,
                outline = themePreset.darkOutline,
                outlineVariant = themePreset.darkOutlineVariant,
                error = SoftError,
                onError = Color(0xFF1A1010)
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = if (isArabic) ArabicTypography else Typography,
        content = content
    )
}

