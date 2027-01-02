package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class VisualSearchEngineTest {

    private fun normalizedVector(vararg values: Float): FloatArray {
        var sumSq = 0f
        for (v in values) sumSq += v * v
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        return FloatArray(values.size) { values[it] / norm }
    }

    @Test
    fun dualEmbeddingV7Codec_roundTripsAccurately() {
        val dim = 128
        val rawRgb = FloatArray(dim) { i -> ((i * 7 % 23) - 11).toFloat() / 11f }
        val rawGray = FloatArray(dim) { i -> ((i * 5 % 19) - 9).toFloat() / 9f }
        val rawColor = FloatArray(VisualFeatureExtractor.COLOR_HIST_DIM) { i -> (i + 1).toFloat() }
        val original = VisualFeatureExtractor.DualEmbedding(
            rgb = normalizedVector(*rawRgb),
            gray = normalizedVector(*rawGray),
            colorHist = normalizedVector(*rawColor),
            isNeural = true
        )

        val encoded = VisualFeatureExtractor.dualEmbeddingToStoredString(original)
        assertTrue(encoded.startsWith(VisualFeatureExtractor.VERSION_V8_PREFIX))

        val decoded = VisualFeatureExtractor.storedStringToDualEmbedding(encoded)
        assertNotNull(decoded)
        assertTrue(decoded!!.isNeural)
        assertEquals(dim, decoded.rgb.size)
        assertEquals(dim, decoded.gray.size)
        assertEquals(VisualFeatureExtractor.COLOR_HIST_DIM, decoded.colorHist.size)

        val rgbCos = (0 until dim).sumOf { (original.rgb[it] * decoded.rgb[it]).toDouble() }.toFloat()
        val grayCos = (0 until dim).sumOf { (original.gray[it] * decoded.gray[it]).toDouble() }.toFloat()
        val colorCos = (0 until VisualFeatureExtractor.COLOR_HIST_DIM).sumOf {
            (original.colorHist[it] * decoded.colorHist[it]).toDouble()
        }.toFloat()
        assertTrue("RGB round-trip cosine should be > 0.995, was $rgbCos", rgbCos > 0.995f)
        assertTrue("Gray round-trip cosine should be > 0.995, was $grayCos", grayCos > 0.995f)
        assertTrue("ColorHist round-trip cosine should be > 0.995, was $colorCos", colorCos > 0.995f)
    }

    @Test
    fun computeDualSimilarity_ranksExactAheadOfColorVariantAndRejectsOrthogonal() {
        val qRgb = normalizedVector(1f, 0f, 0f, 0f)
        val qGray = normalizedVector(0f, 1f, 0f, 0f)
        val query = listOf(VisualFeatureExtractor.DualEmbedding(qRgb, qGray, isNeural = true))

        val exactItem = VisualFeatureExtractor.DualEmbedding(
            rgb = normalizedVector(0.95f, 0.05f, 0f, 0f),
            gray = normalizedVector(0f, 0.96f, 0.04f, 0f),
            isNeural = true
        )
        // Different color/flavor: low RGB match, high grayscale structural match
        val colorVariantItem = VisualFeatureExtractor.DualEmbedding(
            rgb = normalizedVector(0.25f, 0f, 0.97f, 0f),
            gray = normalizedVector(0f, 0.96f, 0.04f, 0f),
            isNeural = true
        )
        val unrelatedItem = VisualFeatureExtractor.DualEmbedding(
            rgb = normalizedVector(0f, 0f, 1f, 0f),
            gray = normalizedVector(0f, 0f, 0f, 1f),
            isNeural = true
        )

        val exactScore = VisualFeatureExtractor.computeDualSimilarity(query, exactItem)
        val variantScore = VisualFeatureExtractor.computeDualSimilarity(query, colorVariantItem)
        val unrelatedScore = VisualFeatureExtractor.computeDualSimilarity(query, unrelatedItem)

        assertFalse(exactScore.isColorVariant)
        assertTrue("Should detect color/flavor variant", variantScore.isColorVariant)
        assertTrue("Exact (${exactScore.score}) should outrank variant (${variantScore.score})", exactScore.score > variantScore.score)
        assertTrue("Variant (${variantScore.score}) should score well above threshold", variantScore.score > 0.80f)
        assertEquals(0f, unrelatedScore.score, 0.001f)
    }

    @Test
    fun resolveContentIsRtl_resolvesFirstStrongCharacterAndFallsBackToDefault() {
        // Empty and neutral/digits-only strings use defaultIsRtl
        assertFalse(resolveContentIsRtl("", defaultIsRtl = false))
        assertTrue(resolveContentIsRtl("", defaultIsRtl = true))
        assertFalse(resolveContentIsRtl("12345 - ", defaultIsRtl = false))
        assertTrue(resolveContentIsRtl("12345 - ", defaultIsRtl = true))

        // First strong character overrides default direction
        assertTrue(resolveContentIsRtl("بيبسي", defaultIsRtl = false))
        assertFalse(resolveContentIsRtl("Pepsi", defaultIsRtl = true))

        // Leading digits followed by Arabic or English resolve to that script
        assertTrue(resolveContentIsRtl("250 بيبسي", defaultIsRtl = false))
        assertFalse(resolveContentIsRtl("250 Pepsi", defaultIsRtl = true))
    }

    @Test
    fun barcodeStickerMasker_expandsAcrossWhiteStickerWithTextAndStopsAtBorder() {
        val w = 100
        val h = 100
        val brown = 0xFF9C7A52.toInt()
        val white = 0xFFF5F5F5.toInt()
        val black = 0xFF101010.toInt()
        val pixels = IntArray(w * h) { brown }

        // Draw white sticker at [25..75, 28..72]
        for (y in 28 until 72) {
            for (x in 25 until 75) {
                pixels[y * w + x] = white
            }
        }
        // Draw dark barcode bars at [35..65, 42..56] and a text line above at y=34
        for (y in 42 until 56) {
            for (x in 35 until 65 step 2) {
                pixels[y * w + x] = black
            }
        }
        for (x in 32 until 68 step 2) {
            pixels[34 * w + x] = black
        }

        val expanded = BarcodeStickerMasker.expandToWhiteStickerRect(
            pixels = pixels,
            width = w,
            height = h,
            barcodeRect = BarcodeStickerMasker.PixelRect(35, 42, 65, 56)
        )
        assertNotNull(expanded)
        assertTrue("Left should expand to sticker edge (~25), was ${expanded!!.left}", expanded.left in 21..28)
        assertTrue("Right should expand to sticker edge (~75), was ${expanded.right}", expanded.right in 72..79)
        assertTrue("Top should cross text line to sticker edge (~28), was ${expanded.top}", expanded.top in 24..31)
        assertTrue("Bottom should expand to sticker edge (~72), was ${expanded.bottom}", expanded.bottom in 69..76)

        BarcodeStickerMasker.fillRectWithSurroundingTexture(pixels, w, h, expanded)
        // Center barcode pixel should now be replaced with surrounding brown product color
        assertEquals(brown, pixels[48 * w + 50])
    }

    @Test
    fun barcodeStickerMasker_safetyGuardPreservesWhiteProductBox() {
        val w = 100
        val h = 100
        val white = 0xFFFFFFFF.toInt()
        val pixels = IntArray(w * h) { white }
        val barcode = BarcodeStickerMasker.PixelRect(40, 42, 60, 58)

        val result = BarcodeStickerMasker.expandToWhiteStickerRect(pixels, w, h, barcode)
        assertNotNull(result)
        val fraction = result!!.area.toFloat() / (w * h).toFloat()
        assertTrue("Safety guard must keep masked area well below 65%, was $fraction", fraction < 0.15f)
    }
}
