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
    val onPrimary: Color,
    val secondary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val isSecret: Boolean = false
) {
    GRAPHITE(
        id = "GRAPHITE",
        label = "Warm Graphite",
        primary = Color(0xFFDCE2EC),
        onPrimary = Color(0xFF121216),
        secondary = Color(0xFFBDC6D4),
        primaryContainer = Color(0xFF2D333E),
        onPrimaryContainer = Color(0xFFF2F5FA),
        lightPrimary = Color(0xFF1F242D),
        lightSecondary = Color(0xFF3C4452),
        lightPrimaryContainer = Color(0xFFDCE2EB),
        lightOnPrimaryContainer = Color(0xFF11151B)
    ),
    OLED(
        id = "OLED",
        label = "OLED Black",
        primary = Color(0xFFF0F4F8),
        onPrimary = Color(0xFF000000),
        secondary = Color(0xFFC5CDD8),
        primaryContainer = Color(0xFF1C1F26),
        onPrimaryContainer = Color(0xFFF5F7FA),
        lightPrimary = Color(0xFF111318),
        lightSecondary = Color(0xFF323742),
        lightPrimaryContainer = Color(0xFFE2E5EA),
        lightOnPrimaryContainer = Color(0xFF0A0B0E)
    ),
    PURPLE(
        id = "PURPLE",
        label = "Calm Purple",
        primary = Color(0xFFB098F0),
        onPrimary = Color(0xFF181226),
        secondary = Color(0xFFC5B4F5),
        primaryContainer = Color(0xFF302847),
        onPrimaryContainer = Color(0xFFECE5FF),
        lightPrimary = Color(0xFF5B4199),
        lightSecondary = Color(0xFF755CAE),
        lightPrimaryContainer = Color(0xFFECE4FA),
        lightOnPrimaryContainer = Color(0xFF201142)
    ),
    COBALT(
        id = "COBALT",
        label = "Royal Cobalt",
        primary = Color(0xFF79A8F2),
        onPrimary = Color(0xFF0D1726),
        secondary = Color(0xFF9BBFF6),
        primaryContainer = Color(0xFF1E2F4A),
        onPrimaryContainer = Color(0xFFE0ECFF),
        lightPrimary = Color(0xFF2454A6),
        lightSecondary = Color(0xFF3F6EC0),
        lightPrimaryContainer = Color(0xFFDDE8FA),
        lightOnPrimaryContainer = Color(0xFF0A2047)
    ),
    OCEAN(
        id = "OCEAN",
        label = "Ocean Teal",
        primary = Color(0xFF6EC4D4),
        onPrimary = Color(0xFF081D22),
        secondary = Color(0xFF92D5E2),
        primaryContainer = Color(0xFF18373F),
        onPrimaryContainer = Color(0xFFD8F5FA),
        lightPrimary = Color(0xFF16687A),
        lightSecondary = Color(0xFF318092),
        lightPrimaryContainer = Color(0xFFD7EFF4),
        lightOnPrimaryContainer = Color(0xFF072A32)
    ),
    EMERALD(
        id = "EMERALD",
        label = "Sage Emerald",
        primary = Color(0xFF7CC8A4),
        onPrimary = Color(0xFF0B1F16),
        secondary = Color(0xFF9DD9BC),
        primaryContainer = Color(0xFF1D3A2D),
        onPrimaryContainer = Color(0xFFDAF7E9),
        lightPrimary = Color(0xFF23694B),
        lightSecondary = Color(0xFF3C8264),
        lightPrimaryContainer = Color(0xFFDAEFE5),
        lightOnPrimaryContainer = Color(0xFF092B1C)
    ),
    AMBER(
        id = "AMBER",
        label = "Amber Gold",
        primary = Color(0xFFE8B968),
        onPrimary = Color(0xFF241806),
        secondary = Color(0xFFF0CC8B),
        primaryContainer = Color(0xFF3D3019),
        onPrimaryContainer = Color(0xFFFDF0D5),
        lightPrimary = Color(0xFF925E12),
        lightSecondary = Color(0xFFAC772B),
        lightPrimaryContainer = Color(0xFFFAEED6),
        lightOnPrimaryContainer = Color(0xFF362004)
    ),
    TERRACOTTA(
        id = "TERRACOTTA",
        label = "Terracotta",
        primary = Color(0xFFE08C75),
        onPrimary = Color(0xFF26120C),
        secondary = Color(0xFFEAA896),
        primaryContainer = Color(0xFF42261F),
        onPrimaryContainer = Color(0xFFFDE4DD),
        lightPrimary = Color(0xFF993E28),
        lightSecondary = Color(0xFFB25740),
        lightPrimaryContainer = Color(0xFFFCE4DE),
        lightOnPrimaryContainer = Color(0xFF3B1107)
    ),
    ROSE(
        id = "ROSE",
        label = "Muted Rose",
        primary = Color(0xFFE08BA8),
        onPrimary = Color(0xFF260E17),
        secondary = Color(0xFFEAABC0),
        primaryContainer = Color(0xFF42222E),
        onPrimaryContainer = Color(0xFFFDE2EC),
        lightPrimary = Color(0xFF963458),
        lightSecondary = Color(0xFFB04E71),
        lightPrimaryContainer = Color(0xFFFCE4ED),
        lightOnPrimaryContainer = Color(0xFF3B081C)
    ),
    MADRID(
        id = "MADRID",
        label = "Royal Madrid",
        primary = Color(0xFFF0C24B),
        onPrimary = Color(0xFF241A04),
        secondary = Color(0xFF88A6F5),
        primaryContainer = Color(0xFF382E16),
        onPrimaryContainer = Color(0xFFFFF1C7),
        lightPrimary = Color(0xFFA67B10),
        lightSecondary = Color(0xFF1E3A8A),
        lightPrimaryContainer = Color(0xFFF7EBD0),
        lightOnPrimaryContainer = Color(0xFF3D2B03),
        isSecret = true
    ),
    BARCA(
        id = "BARCA",
        label = "Blaugrana",
        primary = Color(0xFFE84A6A),
        onPrimary = Color(0xFF24060D),
        secondary = Color(0xFFF2C94C),
        primaryContainer = Color(0xFF421827),
        onPrimaryContainer = Color(0xFFFFDCE3),
        lightPrimary = Color(0xFFA50044),
        lightSecondary = Color(0xFF004D98),
        lightPrimaryContainer = Color(0xFFF7D9E4),
        lightOnPrimaryContainer = Color(0xFF45001C),
        isSecret = true
    ),
    CYBERPUNK(
        id = "CYBERPUNK",
        label = "Neon Arcade",
        primary = Color(0xFF32F0FF),
        onPrimary = Color(0xFF061D22),
        secondary = Color(0xFFFF4D9D),
        primaryContainer = Color(0xFF163547),
        onPrimaryContainer = Color(0xFFCCF9FF),
        lightPrimary = Color(0xFF007396),
        lightSecondary = Color(0xFFC41E6B),
        lightPrimaryContainer = Color(0xFFD1EEF7),
        lightOnPrimaryContainer = Color(0xFF003242),
        isSecret = true
    ),
    RECEIPT(
        id = "RECEIPT",
        label = "Paper Receipt",
        primary = Color(0xFFEAE0C8),
        onPrimary = Color(0xFF1A1813),
        secondary = Color(0xFFC9BEA4),
        primaryContainer = Color(0xFF2E2B24),
        onPrimaryContainer = Color(0xFFF5EFE0),
        lightPrimary = Color(0xFF1C1B18),
        lightSecondary = Color(0xFF4A463E),
        lightPrimaryContainer = Color(0xFFE6DFCE),
        lightOnPrimaryContainer = Color(0xFF171511),
        isSecret = true
    ),
    RANDOM(
        id = "RANDOM",
        label = "Random",
        primary = Color(0xFFB098F0),
        onPrimary = Color(0xFF181226),
        secondary = Color(0xFF32F0FF),
        primaryContainer = Color(0xFF2D333E),
        onPrimaryContainer = Color(0xFFF2F5FA),
        lightPrimary = Color(0xFF5B4199),
        lightSecondary = Color(0xFF007396),
        lightPrimaryContainer = Color(0xFFECE4FA),
        lightOnPrimaryContainer = Color(0xFF201142),
        isSecret = true
    );

    /**
     * Medium-tinted dark mode surfaces (20% blend from neutral dark anchors toward primaryContainer).
     * OLED stays pinned to true black (#000000); secret club/arcade themes use custom navy/synthwave bases.
     */
    val darkBackground: Color
        get() = when (this) {
            OLED -> Color(0xFF000000)
            MADRID -> Color(0xFF0C1220)
            BARCA -> Color(0xFF0D1326)
            CYBERPUNK -> Color(0xFF0E0A1D)
            else -> lerp(CalmDarkBackground, primaryContainer, 0.20f)
        }

    val darkSurface: Color
        get() = when (this) {
            OLED -> Color(0xFF0B0C0F)
            MADRID -> Color(0xFF131C30)
            BARCA -> Color(0xFF141D36)
            CYBERPUNK -> Color(0xFF16112B)
            else -> lerp(CalmDarkSurface, primaryContainer, 0.20f)
        }

    val darkSurfaceElevated: Color
        get() = when (this) {
            OLED -> Color(0xFF14161B)
            MADRID -> Color(0xFF1B2742)
            BARCA -> Color(0xFF1D294A)
            CYBERPUNK -> Color(0xFF21193D)
            else -> lerp(CalmDarkSurfaceElevated, primaryContainer, 0.20f)
        }

    val darkSurfaceVariant: Color
        get() = when (this) {
            OLED -> Color(0xFF1C1F26)
            MADRID -> Color(0xFF243354)
            BARCA -> Color(0xFF26345C)
            CYBERPUNK -> Color(0xFF2B2050)
            else -> lerp(CalmDarkSurfaceVariant, primaryContainer, 0.20f)
        }

    val darkSurfaceContainerLowest: Color
        get() = when (this) {
            OLED -> Color(0xFF000000)
            MADRID -> Color(0xFF090E18)
            BARCA -> Color(0xFF090E1C)
            CYBERPUNK -> Color(0xFF0A0716)
            else -> lerp(Color(0xFF0D0D10), primaryContainer, 0.16f)
        }

    val darkSurfaceContainerHighest: Color
        get() = when (this) {
            OLED -> Color(0xFF232730)
            MADRID -> Color(0xFF2D3C5E)
            BARCA -> Color(0xFF2E3D66)
            CYBERPUNK -> Color(0xFF352861)
            else -> lerp(Color(0xFF343440), primaryContainer, 0.20f)
        }

    val darkOutline: Color
        get() = when (this) {
            OLED -> Color(0xFF272B35)
            MADRID -> Color(0xFF334366)
            BARCA -> Color(0xFF35436B)
            CYBERPUNK -> Color(0xFF3D2E6B)
            else -> lerp(CalmBorderSubtle, primaryContainer, 0.20f)
        }

    val darkOutlineVariant: Color
        get() = when (this) {
            OLED -> Color(0xFF1E222B)
            MADRID -> Color(0xFF2A3959)
            BARCA -> Color(0xFF2C3A61)
            CYBERPUNK -> Color(0xFF322659)
            else -> lerp(Color(0xFF2E2E3A), primaryContainer, 0.20f)
        }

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
        get() = lerp(Color(0xFFB5BFCE), lightPrimary, 0.24f)

    /**
     * Subtle divider and secondary outline variant in Light Mode with enhanced daylight visibility.
     */
    val lightOutlineVariant: Color
        get() = lerp(Color(0xFFD8DEE8), lightPrimary, 0.12f)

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
        fun fromId(id: String?): AppThemePreset = when (id) {
            "LAVENDER" -> PURPLE
            "SAGE", "FOREST" -> EMERALD
            "SLATE" -> COBALT
            "SAND" -> AMBER
            else -> entries.find { it.id == id } ?: GRAPHITE
        }

        fun availableConcretePresets(unlockedSecrets: Set<AppThemePreset>): List<AppThemePreset> =
            entries.filter { it != RANDOM && (!it.isSecret || it in unlockedSecrets) }
    }
}


