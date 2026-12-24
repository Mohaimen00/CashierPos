package com.example.util

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.NumberFormat
import java.util.Locale

private val CURRENCY_CLEANUP_REGEX = Regex("(?i)usd|eur|jpy|iqd|try|aud|hkd|\\$|€|¥|₺|د\\.?ع")

fun formatPrice(rawPrice: String, currency: String = "IQD"): String {
    val clean = normalizeToWesternDigits(rawPrice).trim()
        .replace(CURRENCY_CLEANUP_REGEX, "")
        .replace(",", "")
        .trim()
    if (clean.isEmpty()) return ""
    val digitsOnly = clean.toLongOrNull()
    return if (digitsOnly != null) {
        "${NumberFormat.getNumberInstance(Locale.US).format(digitsOnly)} $currency"
    } else {
        "${clean} $currency"
    }
}

fun formatIqdPrice(rawPrice: String): String = formatPrice(rawPrice, "IQD")

data class PrecomputedBarcodeRuns(
    val totalModules: Int,
    val packedRuns: IntArray
)

object BarcodeEncoder {

    private val runsCache = object : android.util.LruCache<String, PrecomputedBarcodeRuns>(256) {}

    private val CODE128_PATTERNS = arrayOf(
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312",
        "132212", "221213", "221312", "231212", "112232", "122132", "122231", "113222",
        "123122", "123221", "223211", "221132", "221231", "213212", "223112", "312131",
        "311222", "321122", "321221", "312212", "322112", "322211", "212123", "212321",
        "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121",
        "313121", "211331", "231131", "213113", "213311", "213131", "311123", "311321",
        "331121", "312113", "312311", "332111", "314111", "221411", "431111", "111224",
        "111422", "121124", "121421", "141122", "141221", "112214", "112412", "122114",
        "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112",
        "421211", "212141", "214121", "412121", "111143", "111341", "131141", "114113",
        "114311", "411113", "411311", "113141", "114131", "311141", "411131", "211412",
        "211214", "211232", "2331112"
    )

    private const val START_CODE_B = 104
    private const val STOP_CODE = 106

    fun encodeCode128B(rawContent: String): BooleanArray {
        val sanitized = rawContent.trim().ifEmpty { "000000000000" }
            .map { ch -> if (ch.code in 32..126) ch else '0' }
            .joinToString("")

        val codeValues = mutableListOf<Int>()
        codeValues.add(START_CODE_B)
        var checksum = START_CODE_B

        for ((index, ch) in sanitized.withIndex()) {
            val codeVal = (ch.code - 32).coerceIn(0, 94)
            codeValues.add(codeVal)
            checksum += codeVal * (index + 1)
        }

        val checkDigit = checksum % 103
        codeValues.add(checkDigit)
        codeValues.add(STOP_CODE)

        val modules = mutableListOf<Boolean>()
        repeat(10) { modules.add(false) }

        for (code in codeValues) {
            val pattern = CODE128_PATTERNS[code]
            var isBar = true
            for (widthChar in pattern) {
                val width = widthChar.digitToInt()
                repeat(width) { modules.add(isBar) }
                isBar = !isBar
            }
        }

        repeat(10) { modules.add(false) }
        return modules.toBooleanArray()
    }

    fun encodeRuns(rawContent: String): PrecomputedBarcodeRuns {
        val cacheKey = rawContent.trim()
        synchronized(runsCache) {
            runsCache.get(cacheKey)?.let { return it }
        }
        val modules = encodeCode128B(cacheKey)
        if (modules.isEmpty()) return PrecomputedBarcodeRuns(0, IntArray(0))
        val runs = ArrayList<Int>(modules.size / 2)
        var idx = 0
        while (idx < modules.size) {
            if (modules[idx]) {
                var runLength = 1
                while (idx + runLength < modules.size && modules[idx + runLength]) {
                    runLength++
                }
                runs.add((idx shl 16) or (runLength and 0xFFFF))
                idx += runLength
            } else {
                idx++
            }
        }
        val computed = PrecomputedBarcodeRuns(modules.size, runs.toIntArray())
        synchronized(runsCache) {
            runsCache.put(cacheKey, computed)
        }
        return computed
    }
}

@Composable
fun HighContrastBarcodeCard(
    barcodeNumber: String,
    modifier: Modifier = Modifier,
    barHeight: Dp = 136.dp,
    verticalPadding: Dp = 18.dp,
    textSpacerHeight: Dp = 10.dp
) {
    val precomputed = remember(barcodeNumber) {
        BarcodeEncoder.encodeRuns(barcodeNumber)
    }

    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
            ) {
                val total = precomputed.totalModules
                if (total <= 0) return@Canvas
                val moduleWidth = size.width / total.toFloat()
                val packed = precomputed.packedRuns
                val h = size.height

                for (i in packed.indices) {
                    val entry = packed[i]
                    val startIdx = entry ushr 16
                    val runLen = entry and 0xFFFF
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(x = startIdx * moduleWidth, y = 0f),
                        size = Size(
                            width = (runLen * moduleWidth) + 0.4f,
                            height = h
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(textSpacerHeight))

            Text(
                text = normalizeToWesternDigits(barcodeNumber).trim(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = 2.sp,
                style = LocalTextStyle.current.copy(
                    textDirection = TextDirection.Ltr
                ),
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

data class PrecomputedQrMatrix(
    val dimension: Int,
    val modules: BooleanArray
)

fun encodeQrMatrix(content: String): PrecomputedQrMatrix {
    val clean = content.trim()
    if (clean.isEmpty()) return PrecomputedQrMatrix(dimension = 1, modules = BooleanArray(1))
    return try {
        val hints = mapOf(
            com.google.zxing.EncodeHintType.MARGIN to 1,
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            clean,
            com.google.zxing.BarcodeFormat.QR_CODE,
            0,
            0,
            hints
        )
        val width = bitMatrix.width
        val height = bitMatrix.height
        val dim = maxOf(width, height).coerceAtLeast(1)
        val flat = BooleanArray(dim * dim)
        for (y in 0 until height) {
            for (x in 0 until width) {
                flat[y * dim + x] = bitMatrix.get(x, y)
            }
        }
        PrecomputedQrMatrix(dimension = dim, modules = flat)
    } catch (_: Throwable) {
        PrecomputedQrMatrix(dimension = 1, modules = BooleanArray(1))
    }
}

@Composable
fun MeshQrCodeCard(
    title: String,
    qrContent: String,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    qrSize: Dp = 200.dp
) {
    val matrix = remember(qrContent) { encodeQrMatrix(qrContent) }

    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(
            width = 2.dp,
            color = accentColor
        ),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp,
                color = Color.Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(
                        width = 1.dp,
                        color = Color.Black.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .height(qrSize)
                        .fillMaxWidth()
                ) {
                    val dim = matrix.dimension
                    if (dim <= 0) return@Canvas
                    val squareSide = minOf(size.width, size.height)
                    val offsetX = (size.width - squareSide) / 2f
                    val offsetY = (size.height - squareSide) / 2f
                    val cellSize = squareSide / dim.toFloat()
                    val modules = matrix.modules

                    for (row in 0 until dim) {
                        val rowOffset = row * dim
                        for (col in 0 until dim) {
                            if (modules[rowOffset + col]) {
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(
                                        x = offsetX + col * cellSize,
                                        y = offsetY + row * cellSize
                                    ),
                                    size = Size(
                                        width = cellSize + 0.6f,
                                        height = cellSize + 0.6f
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


