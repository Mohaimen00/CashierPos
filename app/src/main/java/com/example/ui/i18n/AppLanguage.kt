package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalIsArabic = staticCompositionLocalOf { false }

/**
 * Provides RTL layout direction inside content rows, cards, and modal bodies when Arabic is active,
 * while leaving the outer app navigation chrome pinned to LTR for right-handed ergonomics.
 */
@Composable
fun RtlContentBlock(
    isArabic: Boolean = LocalIsArabic.current,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content
    )
}

/**
 * Wraps Western digits, barcodes, and ISO currency codes (e.g. `1,500 IQD`) in Unicode
 * Left-to-Right Isolate markers (LRI/PDI) so they keep proper order inside Arabic sentences.
 */
fun isolateLtr(text: String): String = "\u2066$text\u2069"

/**
 * Selects the appropriate Arabic CLDR plural form for [count].
 */
fun arabicPlural(
    count: Int,
    zero: String,
    one: String,
    two: String,
    few: String,
    many: String,
    other: String
): String {
    val absCount = abs(count)
    val mod100 = absCount % 100
    return when {
        absCount == 0 -> zero
        absCount == 1 -> one
        absCount == 2 -> two
        mod100 in 3..10 -> few
        mod100 in 11..99 -> many
        else -> other
    }
}
