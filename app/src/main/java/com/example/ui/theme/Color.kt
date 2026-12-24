package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Calm, subtle dark-mode surfaces
val CalmDarkBackground = Color(0xFF121216)
val CalmDarkSurface = Color(0xFF1A1A20)
val CalmDarkSurfaceElevated = Color(0xFF23232B)
val CalmDarkSurfaceVariant = Color(0xFF2B2B35)
val CalmBorderSubtle = Color(0xFF343440)

val TextPrimaryDark = Color(0xFFECECF0)
val TextSecondaryDark = Color(0xFFA6A6B2)
val TextMutedDark = Color(0xFF737380)
val SoftError = Color(0xFFD97373)

// Neutral daylight base anchors used to derive per-preset tonal Light Mode hierarchies:
// - Crisp elevated item cards & primary modals: CalmLightSurface (#FFFFFF)
// - Shaded structural top & bottom bars: preset.lightBarSurface
// - Recessed catalog canvas: preset.lightBackground
// - Crisp top-bar interactive pills: preset.lightTopBarControl
// - Nested control wells & secondary badges: preset.lightSurfaceElevated
// - Defined hairline borders & dividers: preset.lightOutline
val CalmLightBackground = Color(0xFFEBEEF3)
val CalmLightSurface = Color(0xFFFFFFFF)
val CalmLightBarSurface = Color(0xFFE2E6EE)
val CalmLightTopBarControl = Color(0xFFF9FAFC)
val CalmLightSurfaceElevated = Color(0xFFEFF2F7)
val CalmLightSurfaceVariant = Color(0xFFE5E9F1)
val CalmLightBorderSubtle = Color(0xFFA6B0C0)

val TextPrimaryLight = Color(0xFF14171F)
val TextSecondaryLight = Color(0xFF4A5060)
val TextMutedLight = Color(0xFF72788A)
val SoftErrorLight = Color(0xFFBA1A1A)

enum class AppThemePreset(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color
) {
    GRAPHITE(
        id = "GRAPHITE",
        label = "Warm Graphite",
        primary = Color(0xFFDCE2EC),
        secondary = Color(0xFFBDC6D4),
        primaryContainer = Color(0xFF2D333E),
        onPrimaryContainer = Color(0xFFF2F5FA),
        lightPrimary = Color(0xFF1F242D),
        lightSecondary = Color(0xFF3C4452),
        lightPrimaryContainer = Color(0xFFDCE2EB),
        lightOnPrimaryContainer = Color(0xFF11151B)
    ),
    PURPLE(
        id = "PURPLE",
        label = "Calm Purple",
        primary = Color(0xFFB098F0),
        secondary = Color(0xFFC5B4F5),
        primaryContainer = Color(0xFF302847),
        onPrimaryContainer = Color(0xFFECE5FF),
        lightPrimary = Color(0xFF5B4199),
        lightSecondary = Color(0xFF755CAE),
        lightPrimaryContainer = Color(0xFFECE4FA),
        lightOnPrimaryContainer = Color(0xFF201142)
    ),
    LAVENDER(
        id = "LAVENDER",
        label = "Deep Lavender",
        primary = Color(0xFF9E8FD6),
        secondary = Color(0xFFB7ACE3),
        primaryContainer = Color(0xFF28223D),
        onPrimaryContainer = Color(0xFFE6E0FC),
        lightPrimary = Color(0xFF4F3E80),
        lightSecondary = Color(0xFF6B5B9C),
        lightPrimaryContainer = Color(0xFFECE6F8),
        lightOnPrimaryContainer = Color(0xFF1E133B)
    ),
    ROSE(
        id = "ROSE",
        label = "Muted Rose",
        primary = Color(0xFFDB8DA7),
        secondary = Color(0xFFE6A9BD),
        primaryContainer = Color(0xFF40262F),
        onPrimaryContainer = Color(0xFFFBE2EA),
        lightPrimary = Color(0xFF913655),
        lightSecondary = Color(0xFFA9516E),
        lightPrimaryContainer = Color(0xFFFCE6ED),
        lightOnPrimaryContainer = Color(0xFF3B081B)
    ),
    SAGE(
        id = "SAGE",
        label = "Sage Green",
        primary = Color(0xFF88C2A8),
        secondary = Color(0xFFA4D4BE),
        primaryContainer = Color(0xFF20382F),
        onPrimaryContainer = Color(0xFFDDF5EA),
        lightPrimary = Color(0xFF2D6650),
        lightSecondary = Color(0xFF477D68),
        lightPrimaryContainer = Color(0xFFDEEFE8),
        lightOnPrimaryContainer = Color(0xFF0C2B1F)
    ),
    FOREST(
        id = "FOREST",
        label = "Forest Moss",
        primary = Color(0xFF7EB589),
        secondary = Color(0xFF9BC9A4),
        primaryContainer = Color(0xFF1F3325),
        onPrimaryContainer = Color(0xFFDAF2E1),
        lightPrimary = Color(0xFF265E33),
        lightSecondary = Color(0xFF40754C),
        lightPrimaryContainer = Color(0xFFDCEDE0),
        lightOnPrimaryContainer = Color(0xFF0B2912)
    ),
    SLATE(
        id = "SLATE",
        label = "Slate Blue",
        primary = Color(0xFF88B2DB),
        secondary = Color(0xFFA6C7E8),
        primaryContainer = Color(0xFF213242),
        onPrimaryContainer = Color(0xFFDFEEFC),
        lightPrimary = Color(0xFF2C5C8A),
        lightSecondary = Color(0xFF4774A3),
        lightPrimaryContainer = Color(0xFFDFECF8),
        lightOnPrimaryContainer = Color(0xFF0D2338)
    ),
    OCEAN(
        id = "OCEAN",
        label = "Ocean Mist",
        primary = Color(0xFF76BAC7),
        secondary = Color(0xFF99CFD9),
        primaryContainer = Color(0xFF1C353C),
        onPrimaryContainer = Color(0xFFD9F3F9),
        lightPrimary = Color(0xFF1E6170),
        lightSecondary = Color(0xFF397A88),
        lightPrimaryContainer = Color(0xFFDAEEF3),
        lightOnPrimaryContainer = Color(0xFF08272E)
    ),
    SAND(
        id = "SAND",
        label = "Warm Sand",
        primary = Color(0xFFD9B284),
        secondary = Color(0xFFE6C8A5),
        primaryContainer = Color(0xFF3D2F20),
        onPrimaryContainer = Color(0xFFFBEBDA),
        lightPrimary = Color(0xFF7D5628),
        lightSecondary = Color(0xFF966E42),
        lightPrimaryContainer = Color(0xFFF9EEDF),
        lightOnPrimaryContainer = Color(0xFF331F08)
    ),
    TERRACOTTA(
        id = "TERRACOTTA",
        label = "Soft Terracotta",
        primary = Color(0xFFD9957F),
        secondary = Color(0xFFE6B1A0),
        primaryContainer = Color(0xFF402820),
        onPrimaryContainer = Color(0xFFFCE3DA),
        lightPrimary = Color(0xFF8A402A),
        lightSecondary = Color(0xFFA15945),
        lightPrimaryContainer = Color(0xFFFCE7E1),
        lightOnPrimaryContainer = Color(0xFF3B140C)
    );

    /**
     * Recessed catalog canvas background in Light Mode (~93% luminance, tinted with the preset's tonal family)
     * so pure white cards (#FFFFFF) pop cleanly above a theme-harmonized backdrop.
     */
    val lightBackground: Color
        get() = lerp(CalmLightBackground, lightPrimaryContainer, 0.64f)

    /**
     * Shaded structural top & bottom bar surface in Light Mode (~90% luminance)
     * anchoring the viewport header and bottom navigation bar with the selected theme's tonal character.
     */
    val lightBarSurface: Color
        get() = lerp(
            lerp(CalmLightBarSurface, lightPrimaryContainer, 0.75f),
            lightPrimary,
            0.06f
        )

    /**
     * Crisp top-bar interactive control surface (~98% luminance) for the search box, unselected category chips,
     * total items counter, and mesh status pill inside the shaded top bar.
     */
    val lightTopBarControl: Color
        get() = lerp(Color(0xFFFFFFFF), lightPrimaryContainer, 0.28f)

    /**
     * Nested control wells, settings rows, and category badges (~95% luminance)
     * providing a soft tonal well inside pure white modals and cards.
     */
    val lightSurfaceElevated: Color
        get() = lerp(Color(0xFFF4F6FA), lightPrimaryContainer, 0.54f)

    /**
     * Secondary container & high container surface for secondary pills and highlighted wells.
     */
    val lightSecondaryContainer: Color
        get() = lerp(CalmLightSurfaceVariant, lightPrimaryContainer, 0.76f)

    /**
     * Highest container surface for deeper tonal emphasis in Light Mode.
     */
    val lightSurfaceHighest: Color
        get() = lerp(Color(0xFFD5DBE6), lightPrimaryContainer, 0.65f)

    /**
     * Harmonized hairline border & outline token in Light Mode, blending neutral daylight border
     * with the preset's primary tone for crisp, high-contrast (~15% stronger) framing.
     */
    val lightOutline: Color
        get() = lerp(CalmLightBorderSubtle, lightPrimary, 0.36f)

    /**
     * Subtle divider and secondary outline variant in Light Mode with enhanced daylight visibility.
     */
    val lightOutlineVariant: Color
        get() = lerp(Color(0xFFC2CBD9), lightPrimary, 0.25f)

    /**
     * Deep ink primary text color in Light Mode, subtly harmonized with the preset's dark ink tone.
     */
    val lightOnSurface: Color
        get() = lerp(TextPrimaryLight, lightOnPrimaryContainer, 0.35f)

    /**
     * Secondary label and icon tint in Light Mode, carrying a balanced trace of the preset hue.
     */
    val lightOnSurfaceVariant: Color
        get() = lerp(TextSecondaryLight, lightPrimary, 0.28f)

    companion object {
        fun fromId(id: String?): AppThemePreset =
            entries.find { it.id == id } ?: GRAPHITE
    }
}


