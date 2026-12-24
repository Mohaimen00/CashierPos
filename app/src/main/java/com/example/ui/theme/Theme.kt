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
                onPrimary = Color(0xFF121216),
                primaryContainer = themePreset.primaryContainer,
                onPrimaryContainer = themePreset.onPrimaryContainer,
                secondary = themePreset.secondary,
                onSecondary = Color(0xFF121216),
                secondaryContainer = CalmDarkSurfaceVariant,
                onSecondaryContainer = TextPrimaryDark,
                tertiary = themePreset.secondary,
                onTertiary = Color(0xFF121216),
                background = CalmDarkBackground,
                onBackground = TextPrimaryDark,
                surface = CalmDarkSurface,
                onSurface = TextPrimaryDark,
                surfaceVariant = CalmDarkSurfaceElevated,
                onSurfaceVariant = TextSecondaryDark,
                surfaceContainerLowest = Color(0xFF0D0D10),
                surfaceContainerLow = CalmDarkSurfaceElevated,
                surfaceContainer = CalmDarkSurface,
                surfaceContainerHigh = CalmDarkSurfaceVariant,
                surfaceContainerHighest = Color(0xFF343440),
                outline = CalmBorderSubtle,
                outlineVariant = Color(0xFF2E2E3A),
                error = SoftError,
                onError = Color(0xFF1A1010)
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

