package com.example.ui.i18n

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.CalmDarkBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {

    @Test
    fun fromCode_defaultsToEnglishAndParsesArabic() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("AR"))
    }

    @Test
    fun isolateLtr_wrapsWithLriAndPdiMarkers() {
        assertEquals("\u20661,500 IQD\u2069", isolateLtr("1,500 IQD"))
        assertEquals("\u20666281001234567\u2069", isolateLtr("6281001234567"))
    }

    @Test
    fun arabicPlural_selectsCldrForms() {
        fun pick(n: Int): String = arabicPlural(
            count = n,
            zero = "zero",
            one = "one",
            two = "two",
            few = "few",
            many = "many",
            other = "other"
        )

        assertEquals("zero", pick(0))
        assertEquals("one", pick(1))
        assertEquals("two", pick(2))
        assertEquals("few", pick(3))
        assertEquals("few", pick(10))
        assertEquals("many", pick(11))
        assertEquals("many", pick(99))
        assertEquals("other", pick(100))
        assertEquals("other", pick(102))
        assertEquals("few", pick(105))
    }

    @Test
    fun formatItemsCount_handlesEnglishAndArabicPlurals() {
        assertEquals("3 item(s)", formatItemsCount(isArabic = false, count = 3))
        assertEquals("0 مواد", formatItemsCount(isArabic = true, count = 0))
        assertEquals("مادة واحدة", formatItemsCount(isArabic = true, count = 1))
        assertEquals("مادتان", formatItemsCount(isArabic = true, count = 2))
        assertEquals("\u20665\u2069 مواد", formatItemsCount(isArabic = true, count = 5))
        assertEquals("\u206615\u2069 مادة", formatItemsCount(isArabic = true, count = 15))
    }

    @Test
    fun formatDuplicateBarcodesCountBody_handlesEnglishAndArabicPlurals() {
        assertEquals(
            "There are 0 duplicate barcodes in your catalog.",
            formatDuplicateBarcodesCountBody(isArabic = false, count = 0)
        )
        assertEquals(
            "لا توجد باركودات مكررة في قائمة المواد.",
            formatDuplicateBarcodesCountBody(isArabic = true, count = 0)
        )
        assertEquals(
            "يوجد باركود مكرر واحد في قائمة المواد.",
            formatDuplicateBarcodesCountBody(isArabic = true, count = 1)
        )
        assertEquals(
            "يوجد باركودان مكرران في قائمة المواد.",
            formatDuplicateBarcodesCountBody(isArabic = true, count = 2)
        )
        assertEquals(
            "توجد \u20664\u2069 باركودات مكررة في قائمة المواد.",
            formatDuplicateBarcodesCountBody(isArabic = true, count = 4)
        )
    }

    @Test
    fun phase3Formatters_handleArabicPluralsAndEnglishCopy() {
        assertEquals("0 مسح", formatScansCount(isArabic = true, count = 0))
        assertEquals("مسحة واحدة", formatScansCount(isArabic = true, count = 1))
        assertEquals("مسحتان", formatScansCount(isArabic = true, count = 2))
        assertEquals("\u20665\u2069 مسحات", formatScansCount(isArabic = true, count = 5))
        assertEquals("5 scans", formatScansCount(isArabic = false, count = 5))

        assertEquals("مجموعة واحدة", formatGroupsCount(isArabic = true, count = 1))
        assertEquals("مجموعتان", formatGroupsCount(isArabic = true, count = 2))
        assertEquals("\u20663\u2069 مجموعات", formatGroupsCount(isArabic = true, count = 3))

        assertEquals("طلب واحد", formatCallsCount(isArabic = true, count = 1))
        assertEquals("\u20664\u2069 طلبات", formatCallsCount(isArabic = true, count = 4))

        assertEquals("0 (تطابق تام)", formatTypoCharsCount(isArabic = true, count = 0))
        assertEquals("حرف واحد", formatTypoCharsCount(isArabic = true, count = 1))
        assertEquals("حرفان", formatTypoCharsCount(isArabic = true, count = 2))
        assertEquals("\u20663\u2069 أحرف", formatTypoCharsCount(isArabic = true, count = 3))
        assertEquals("0 (Exact match)", formatTypoCharsCount(isArabic = false, count = 0))
    }

    @Test
    fun phase4Formatters_handleArabicAndEnglishCopy() {
        assertEquals("1 of 3 selected", formatSelectedOfTotal(isArabic = false, selected = 1, total = 3))
        assertEquals("تم تحديد \u20661\u2069 من \u20663\u2069", formatSelectedOfTotal(isArabic = true, selected = 1, total = 3))

        assertEquals(
            "10 items • 2 categories • 1 keyword groups",
            formatSyncCatalogSummary(isArabic = false, items = 10, categories = 2, keywordGroups = 1)
        )
        assertEquals(
            "\u206610\u2069 مواد • قسمان • مجموعة واحدة",
            formatSyncCatalogSummary(isArabic = true, items = 10, categories = 2, keywordGroups = 1)
        )

        assertEquals(
            "5 (2 new, 3 updated)",
            formatSentItemsBreakdown(isArabic = false, total = 5, newCount = 2, updatedCount = 3)
        )
        assertEquals(
            "\u20665\u2069 (\u20662\u2069 جديد، \u20663\u2069 محدّث)",
            formatSentItemsBreakdown(isArabic = true, total = 5, newCount = 2, updatedCount = 3)
        )

        assertEquals("مزامنة واردة من Counter 1", formatIncomingSyncFrom(isArabic = true, sender = "Counter 1"))
        assertEquals("Save New (4)", formatSaveNewCount(isArabic = false, count = 4))
    }

    @Test
    fun polishPass2StringsAndThemePresets_matchExpectedArabicCopy() {
        assertTrue(ArabicStrings.loadMoreLabel.contains(isolateLtr("+50")))
        assertEquals("قص", ArabicStrings.tightCrop)

        AppThemePreset.entries.forEach { preset ->
            assertEquals(preset.label, formatThemePresetLabel(isArabic = false, preset = preset))
            val arabicLabel = formatThemePresetLabel(isArabic = true, preset = preset)
            assertTrue("Expected non-blank Arabic label for ${preset.name}", arabicLabel.isNotBlank())
            assertTrue("Expected translated Arabic label for ${preset.name}", arabicLabel != preset.label)
        }
    }

    @Test
    fun themePresetFromId_migratesRetiredPresetsAndAppliesMediumTint() {
        assertEquals(AppThemePreset.PURPLE, AppThemePreset.fromId("LAVENDER"))
        assertEquals(AppThemePreset.EMERALD, AppThemePreset.fromId("SAGE"))
        assertEquals(AppThemePreset.EMERALD, AppThemePreset.fromId("FOREST"))
        assertEquals(AppThemePreset.COBALT, AppThemePreset.fromId("SLATE"))
        assertEquals(AppThemePreset.AMBER, AppThemePreset.fromId("SAND"))
        assertEquals(AppThemePreset.GRAPHITE, AppThemePreset.fromId("UNKNOWN_PRESET"))
        assertEquals(AppThemePreset.GRAPHITE, AppThemePreset.fromId(null))

        assertEquals(Color(0xFF000000), AppThemePreset.OLED.darkBackground)
        assertNotEquals(CalmDarkBackground, AppThemePreset.AMBER.darkBackground)

        // Secret theme visibility and Random pool rules
        val standardOnly = AppThemePreset.availableConcretePresets(emptySet())
        assertEquals(9, standardOnly.size)
        assertTrue(standardOnly.none { it.isSecret })

        val secretPresets = AppThemePreset.entries.filter { it.isSecret }
        assertEquals(5, secretPresets.size)

        val withMadridAndRandom = AppThemePreset.availableConcretePresets(
            setOf(AppThemePreset.MADRID, AppThemePreset.RANDOM)
        )
        assertEquals(10, withMadridAndRandom.size)
        assertTrue(AppThemePreset.MADRID in withMadridAndRandom)
        assertTrue(AppThemePreset.RANDOM !in withMadridAndRandom)
    }
}
