package com.example.util

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Safely detects and removes white thermal barcode stickers from catalog product photos
 * in memory during embedding extraction only (saved JPEGs on disk are never modified,
 * and live visual search pays 0 ms overhead).
 */
object BarcodeStickerMasker {

    /**
     * Pure integer rectangle with exclusive [right] and [bottom] bounds so geometry and
     * texture-fill logic are directly unit-testable on the JVM without Android dependencies.
     */
    data class PixelRect(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int
    ) {
        val width: Int get() = (right - left).coerceAtLeast(0)
        val height: Int get() = (bottom - top).coerceAtLeast(0)
        val area: Int get() = width * height
    }

    private const val MAX_SAFE_AREA_FRACTION = 0.65f
    private const val TEXTURE_BAND_MAX = 28
    private const val MIN_VALID_BORDER = 6

    /**
     * Detects barcodes via ML Kit, expands each bar region across its surrounding white thermal
     * sticker (store name, digits, expiry date), and fills the masked area with mirrored nearby
     * product texture. Returns [source] untouched if no barcode is detected.
     */
    fun maskBarcodeStickers(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 16 || h < 16) return source

        val detected = BarcodeDecoderUtil.detectBarcodeBoundingBoxes(source)
        if (detected.isEmpty()) return source

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var modified = false
        for (rect in detected) {
            val rawRect = PixelRect(
                left = rect.left.coerceIn(0, w - 1),
                top = rect.top.coerceIn(0, h - 1),
                right = rect.right.coerceIn(1, w),
                bottom = rect.bottom.coerceIn(1, h)
            )
            if (rawRect.width <= 0 || rawRect.height <= 0) continue

            val stickerRect = expandToWhiteStickerRect(pixels, w, h, rawRect) ?: continue
            fillRectWithSurroundingTexture(pixels, w, h, stickerRect)
            modified = true
        }

        if (!modified) return source
        return try {
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } catch (_: Throwable) {
            source
        }
    }

    /**
     * Expands [barcodeRect] outward into bright, low-saturation white sticker paper pixels
     * (crossing dark printed text like Arabic names and expiry dates) and stops at the sticker
     * boundary. Guards against wiping out white product boxes (> 65% of image area).
     */
    fun expandToWhiteStickerRect(
        pixels: IntArray,
        width: Int,
        height: Int,
        barcodeRect: PixelRect
    ): PixelRect? {
        val totalArea = width * height
        if (totalArea <= 0 || barcodeRect.width <= 0 || barcodeRect.height <= 0) return null

        val rawFraction = barcodeRect.area.toFloat() / totalArea.toFloat()
        if (rawFraction > MAX_SAFE_AREA_FRACTION) return null

        val bw = barcodeRect.width
        val bh = barcodeRect.height
        val minPadX = (bw * 0.10f).toInt().coerceAtLeast(2)
        val minPadY = (bh * 0.20f).toInt().coerceAtLeast(2)

        var left = (barcodeRect.left - minPadX).coerceAtLeast(0)
        var top = (barcodeRect.top - minPadY).coerceAtLeast(0)
        var right = (barcodeRect.right + minPadX).coerceAtMost(width)
        var bottom = (barcodeRect.bottom + minPadY).coerceAtMost(height)

        val maxExpand = (max(bw, bh) * 1.1f).toInt().coerceAtLeast(8)
        val maxLeft = (left - maxExpand).coerceAtLeast(0)
        val maxTop = (top - maxExpand).coerceAtLeast(0)
        val maxRight = (right + maxExpand).coerceAtMost(width)
        val maxBottom = (bottom + maxExpand).coerceAtMost(height)

        while (left > maxLeft && isStickerStrip(pixels, width, x = left - 1, yStart = top, yEnd = bottom, isVertical = true)) {
            left--
        }
        while (right < maxRight && isStickerStrip(pixels, width, x = right, yStart = top, yEnd = bottom, isVertical = true)) {
            right++
        }
        while (top > maxTop && isStickerStrip(pixels, width, x = top - 1, yStart = left, yEnd = right, isVertical = false)) {
            top--
        }
        while (bottom < maxBottom && isStickerStrip(pixels, width, x = bottom, yStart = left, yEnd = right, isVertical = false)) {
            bottom++
        }

        val hitAllBounds = left == maxLeft && right == maxRight && top == maxTop && bottom == maxBottom

        // Small 3px margin to catch anti-aliased sticker corners
        val finalRect = PixelRect(
            left = (left - 3).coerceAtLeast(0),
            top = (top - 3).coerceAtLeast(0),
            right = (right + 3).coerceAtMost(width),
            bottom = (bottom + 3).coerceAtMost(height)
        )

        val expandedFraction = finalRect.area.toFloat() / totalArea.toFloat()
        // If expansion hit every side's cap without finding a sticker border (e.g., white product box),
        // or exceeded the 65% safety limit, fall back to a tight 1.15x box around the barcode bars only.
        if (hitAllBounds || expandedFraction > MAX_SAFE_AREA_FRACTION) {
            val tightPadX = (bw * 0.075f).toInt().coerceAtLeast(1)
            val tightPadY = (bh * 0.075f).toInt().coerceAtLeast(1)
            val tightRect = PixelRect(
                left = (barcodeRect.left - tightPadX).coerceAtLeast(0),
                top = (barcodeRect.top - tightPadY).coerceAtLeast(0),
                right = (barcodeRect.right + tightPadX).coerceAtMost(width),
                bottom = (barcodeRect.bottom + tightPadY).coerceAtMost(height)
            )
            return if (tightRect.area.toFloat() / totalArea.toFloat() <= MAX_SAFE_AREA_FRACTION) tightRect else null
        }

        return finalRect
    }

    private fun isStickerStrip(
        pixels: IntArray,
        stride: Int,
        x: Int,
        yStart: Int,
        yEnd: Int,
        isVertical: Boolean
    ): Boolean {
        val len = yEnd - yStart
        if (len <= 0) return false
        var whiteCount = 0
        var inkCount = 0
        for (k in yStart until yEnd) {
            val px = if (isVertical) pixels[k * stride + x] else pixels[x * stride + k]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val sat = if (maxC > 0) (maxC - minC).toFloat() / maxC.toFloat() else 0f

            if (luma >= 0.58f && sat <= 0.24f) {
                whiteCount++
            } else if (luma <= 0.35f) {
                inkCount++
            }
        }
        val whiteRatio = whiteCount.toFloat() / len.toFloat()
        val stickerRatio = (whiteCount + inkCount).toFloat() / len.toFloat()
        return whiteRatio >= 0.32f && stickerRatio >= 0.72f
    }

    /**
     * Fills pixels inside [rect] by mirroring/sampling surrounding product texture from the
     * nearest border side with sufficient outside context (>= 6px), wrapping within a 28px band.
     */
    fun fillRectWithSurroundingTexture(
        pixels: IntArray,
        width: Int,
        height: Int,
        rect: PixelRect
    ) {
        val availLeft = rect.left
        val availRight = width - rect.right
        val availTop = rect.top
        val availBottom = height - rect.bottom

        val hasLeft = availLeft >= MIN_VALID_BORDER
        val hasRight = availRight >= MIN_VALID_BORDER
        val hasTop = availTop >= MIN_VALID_BORDER
        val hasBottom = availBottom >= MIN_VALID_BORDER

        if (!hasLeft && !hasRight && !hasTop && !hasBottom) return

        // Snapshot unmodified source pixels so fill never reads its own newly written values
        val src = pixels.copyOf()

        for (y in rect.top until rect.bottom) {
            val dTop = y - rect.top
            val dBottom = rect.bottom - 1 - y
            for (x in rect.left until rect.right) {
                val dLeft = x - rect.left
                val dRight = rect.right - 1 - x

                var bestDist = Int.MAX_VALUE
                var srcX = x
                var srcY = y

                if (hasLeft && dLeft < bestDist) {
                    bestDist = dLeft
                    val band = min(availLeft, TEXTURE_BAND_MAX)
                    srcX = (rect.left - 1 - (dLeft % band)).coerceIn(0, width - 1)
                    srcY = y
                }
                if (hasRight && dRight < bestDist) {
                    bestDist = dRight
                    val band = min(availRight, TEXTURE_BAND_MAX)
                    srcX = (rect.right + (dRight % band)).coerceIn(0, width - 1)
                    srcY = y
                }
                if (hasTop && dTop < bestDist) {
                    bestDist = dTop
                    val band = min(availTop, TEXTURE_BAND_MAX)
                    srcX = x
                    srcY = (rect.top - 1 - (dTop % band)).coerceIn(0, height - 1)
                }
                if (hasBottom && dBottom < bestDist) {
                    bestDist = dBottom
                    val band = min(availBottom, TEXTURE_BAND_MAX)
                    srcX = x
                    srcY = (rect.bottom + (dBottom % band)).coerceIn(0, height - 1)
                }

                pixels[y * width + x] = src[srcY * width + srcX]
            }
        }
    }
}
