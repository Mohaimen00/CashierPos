package com.example.util

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.EnumMap
import java.util.concurrent.TimeUnit

object BarcodeDecoderUtil {

    data class DecodedBarcodeResult(
        val text: String,
        val format: BarcodeFormat? = null
    )

    enum class ColorChannelMode {
        LUMA_STRETCHED,
        RED_CHANNEL,
        GREEN_CHANNEL,
        BLUE_CHANNEL,
        RED_GREEN_OPPONENT,
        BLUE_YELLOW_OPPONENT
    }

    private val zxingHints: Map<DecodeHintType, Any> = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
        put(DecodeHintType.TRY_HARDER, true)
        put(DecodeHintType.ALSO_INVERTED, true)
        put(
            DecodeHintType.POSSIBLE_FORMATS,
            listOf(
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.UPC_E,
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39,
                BarcodeFormat.CODE_93,
                BarcodeFormat.ITF,
                BarcodeFormat.CODABAR,
                BarcodeFormat.QR_CODE,
                BarcodeFormat.DATA_MATRIX,
                BarcodeFormat.PDF_417
            )
        )
    }

    private val mlKitScanner: BarcodeScanner? by lazy {
        try {
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_CODE_93,
                    Barcode.FORMAT_ITF,
                    Barcode.FORMAT_CODABAR,
                    Barcode.FORMAT_QR_CODE,
                    Barcode.FORMAT_DATA_MATRIX,
                    Barcode.FORMAT_PDF417
                )
                .build()
            BarcodeScanning.getClient(options)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Validates standard GS1 Modulo-10 check digits for retail barcodes:
     * EAN-8 (8 digits), UPC-A (12 digits), EAN-13 (13 digits), GTIN-14/ITF-14 (14 digits),
     * and 8-digit UPC-E.
     */
    fun hasValidGs1Checksum(rawCode: String): Boolean {
        val clean = rawCode.trim()
        if (clean.length !in intArrayOf(8, 12, 13, 14)) return false
        if (!clean.all { it in '0'..'9' }) return false

        if (computeGs1Modulo10Valid(clean)) {
            return true
        }
        // Check 8-digit UPC-E by expanding to 12-digit UPC-A
        if (clean.length == 8 && (clean[0] == '0' || clean[0] == '1')) {
            val expanded = expandUpcEToUpcA(clean)
            if (expanded != null && computeGs1Modulo10Valid(expanded)) {
                return true
            }
        }
        return false
    }

    private fun computeGs1Modulo10Valid(digits: String): Boolean {
        val len = digits.length
        if (len < 8) return false
        var sum = 0
        for (i in 0 until len - 1) {
            val d = digits[i] - '0'
            if (d !in 0..9) return false
            val posFromRight = (len - 2) - i
            val weight = if (posFromRight % 2 == 0) 3 else 1
            sum += d * weight
        }
        val expectedCheck = (10 - (sum % 10)) % 10
        val actualCheck = digits[len - 1] - '0'
        return expectedCheck == actualCheck
    }

    private fun expandUpcEToUpcA(upcE: String): String? {
        if (upcE.length != 8) return null
        val numberSystem = upcE[0]
        if (numberSystem != '0' && numberSystem != '1') return null
        val d1 = upcE[1]
        val d2 = upcE[2]
        val d3 = upcE[3]
        val d4 = upcE[4]
        val d5 = upcE[5]
        val d6 = upcE[6]
        val check = upcE[7]
        val middle = when (d6) {
            '0', '1', '2' -> "$d1$d2$d6" + "0000" + "$d3$d4$d5"
            '3' -> "$d1$d2$d3" + "00000" + "$d4$d5"
            '4' -> "$d1$d2$d3$d4" + "00000" + "$d5"
            '5', '6', '7', '8', '9' -> "$d1$d2$d3$d4$d5" + "0000" + "$d6"
            else -> return null
        }
        return "$numberSystem$middle$check"
    }

    /**
     * Determines whether a decoded barcode is mathematically self-verifying and should be
     * confirmed on the very first frame without waiting for a second frame:
     * 1. Any standard retail barcode (EAN-13, UPC-A, EAN-8, UPC-E, GTIN-14) with a valid GS1 Modulo-10 check digit.
     * 2. Any 2D barcode format with Reed-Solomon error correction (QR_CODE, DATA_MATRIX, PDF_417, AZTEC).
     */
    fun isSelfVerifyingBarcode(code: String, format: BarcodeFormat? = null): Boolean {
        val clean = code.trim()
        if (clean.isEmpty()) return false
        if (format == BarcodeFormat.QR_CODE ||
            format == BarcodeFormat.DATA_MATRIX ||
            format == BarcodeFormat.PDF_417 ||
            format == BarcodeFormat.AZTEC
        ) {
            return true
        }
        return hasValidGs1Checksum(clean)
    }

    /**
     * Fast in-memory ZXing + Color-Channel pass without IPC overhead.
     */
    fun decodeZxingFast(bitmap: Bitmap): String? = decodeWithZxingBitmapResult(bitmap)?.text

    /**
     * Decodes a barcode from a saved Bitmap image on the phone using Hybrid ML Kit + Multi-Channel Color ZXing passes.
     */
    suspend fun decodeFromBitmap(bitmap: Bitmap): String? = withContext(Dispatchers.Default) {
        // 1. Try fast synchronous ZXing (including color-channel projections for colored barcodes) on original bitmap
        val zxingDirect = decodeWithZxingBitmapResult(bitmap)?.text
        if (!zxingDirect.isNullOrBlank()) return@withContext zxingDirect

        // 2. Try ML Kit neural barcode scanner on the bitmap (handles perspective skew, blur, and colored packaging)
        val mlKitDirect = decodeWithMlKitBitmap(bitmap)?.text
        if (!mlKitDirect.isNullOrBlank()) return@withContext mlKitDirect

        // 3. Try downscaled if bitmap is large
        if (bitmap.width > 1000 || bitmap.height > 1000) {
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                800,
                (800f * bitmap.height / bitmap.width).toInt().coerceAtLeast(200),
                true
            )
            val zxingScaled = decodeWithZxingBitmapResult(scaled)?.text
            if (!zxingScaled.isNullOrBlank()) return@withContext zxingScaled
        }

        // 4. Try rotated 90 degrees
        val rotated90 = rotateBitmap(bitmap, 90f)
        val zxingRotated90 = decodeWithZxingBitmapResult(rotated90)?.text
        if (!zxingRotated90.isNullOrBlank()) return@withContext zxingRotated90

        // 5. Try rotated 270 degrees
        val rotated270 = rotateBitmap(bitmap, 270f)
        decodeWithZxingBitmapResult(rotated270)?.text
    }

    private fun decodeWithMlKitBitmap(bitmap: Bitmap): DecodedBarcodeResult? {
        val scanner = mlKitScanner ?: return null
        return try {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val barcodes = Tasks.await(scanner.process(inputImage), 450L, TimeUnit.MILLISECONDS)
            val best = barcodes?.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return null
            val raw = best.rawValue?.trim().orEmpty()
            if (raw.isEmpty()) null else DecodedBarcodeResult(raw, mapMlKitFormat(best.format))
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Detects bounding boxes of all barcodes in [bitmap] (mapped back to [bitmap]'s coordinate space).
     * Upscales small thumbnails (min side < 400px) by 2x so thermal sticker barcodes inside 220x220
     * catalog photos are reliably found. Returns an empty list on error or when ML Kit is unavailable.
     */
    fun detectBarcodeBoundingBoxes(bitmap: Bitmap): List<android.graphics.Rect> {
        val scanner = mlKitScanner ?: return emptyList()
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return emptyList()

        val scale = if (kotlin.math.min(w, h) < 400) 2 else 1
        var scaled: Bitmap? = null
        return try {
            val target = if (scale > 1) {
                Bitmap.createScaledBitmap(bitmap, w * scale, h * scale, true).also { scaled = it }
            } else {
                bitmap
            }
            val inputImage = InputImage.fromBitmap(target, 0)
            val barcodes = Tasks.await(scanner.process(inputImage), 400L, TimeUnit.MILLISECONDS)
            if (barcodes.isNullOrEmpty()) return emptyList()

            val boxes = ArrayList<android.graphics.Rect>(barcodes.size)
            for (barcode in barcodes) {
                val box = barcode.boundingBox ?: continue
                val left = (box.left / scale).coerceIn(0, w - 1)
                val top = (box.top / scale).coerceIn(0, h - 1)
                val right = ((box.right + scale - 1) / scale).coerceIn(left + 1, w)
                val bottom = ((box.bottom + scale - 1) / scale).coerceIn(top + 1, h)
                if (right > left && bottom > top) {
                    boxes.add(android.graphics.Rect(left, top, right, bottom))
                }
            }
            boxes
        } catch (_: Throwable) {
            emptyList()
        } finally {
            val tmp = scaled
            if (tmp != null && tmp !== bitmap && !tmp.isRecycled) {
                tmp.recycle()
            }
        }
    }

    fun decodeWithZxingBitmapResult(bitmap: Bitmap): DecodedBarcodeResult? {
        return try {
            val width = bitmap.width
            val height = bitmap.height
            if (width <= 0 || height <= 0) return null
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val reader = MultiFormatReader().apply { setHints(zxingHints) }

            // Pass 1: Standard RGB Luminance
            val stdSource = RGBLuminanceSource(width, height, pixels)
            tryDecodeSource(reader, stdSource)?.let { return it }

            // Pass 2: Multi-channel color projections + contrast stretching for colored/low-contrast barcodes
            val channels = arrayOf(
                ColorChannelMode.LUMA_STRETCHED,
                ColorChannelMode.RED_CHANNEL,
                ColorChannelMode.BLUE_CHANNEL,
                ColorChannelMode.RED_GREEN_OPPONENT,
                ColorChannelMode.GREEN_CHANNEL,
                ColorChannelMode.BLUE_YELLOW_OPPONENT
            )
            for (channel in channels) {
                val channelBytes = extractColorChannelLuminance(pixels, width, height, channel)
                val channelSource = PlanarYUVLuminanceSource(
                    channelBytes, width, height, 0, 0, width, height, false
                )
                tryDecodeSource(reader, channelSource)?.let { return it }
            }
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Projects an ARGB pixel buffer onto a specific color or opponent-color channel and stretches its
     * dynamic range to [0..255] so colored bars on colored backgrounds achieve crisp black/white contrast.
     */
    fun extractColorChannelLuminance(
        pixels: IntArray,
        width: Int,
        height: Int,
        mode: ColorChannelMode
    ): ByteArray {
        val size = width * height
        val raw = ByteArray(size)
        for (i in 0 until size) {
            val px = pixels[i]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val value = when (mode) {
                ColorChannelMode.LUMA_STRETCHED -> (r * 77 + g * 150 + b * 29) shr 8
                ColorChannelMode.RED_CHANNEL -> r
                ColorChannelMode.GREEN_CHANNEL -> g
                ColorChannelMode.BLUE_CHANNEL -> b
                ColorChannelMode.RED_GREEN_OPPONENT -> ((r - g + 255) shr 1).coerceIn(0, 255)
                ColorChannelMode.BLUE_YELLOW_OPPONENT -> ((b - ((r + g) shr 1) + 255) shr 1).coerceIn(0, 255)
            }
            raw[i] = value.toByte()
        }
        return stretchContrast(raw, width, height)
    }

    /**
     * Stretches the 2nd-to-98th percentile luminance histogram of a single-channel image to [0..255].
     * Enhances faded, tinted, colored, or dimly lit barcodes.
     */
    fun stretchContrast(luma: ByteArray, width: Int, height: Int): ByteArray {
        val total = luma.size
        if (total <= 16 || width <= 0 || height <= 0) return luma

        val hist = IntArray(256)
        // Sample center region to avoid dark/bright outer borders skewing the barcode contrast
        val startX = (width * 0.12f).toInt().coerceIn(0, width - 1)
        val endX = (width * 0.88f).toInt().coerceIn(startX + 1, width)
        val startY = (height * 0.12f).toInt().coerceIn(0, height - 1)
        val endY = (height * 0.88f).toInt().coerceIn(startY + 1, height)

        var sampleCount = 0
        for (y in startY until endY) {
            val rowOffset = y * width
            for (x in startX until endX) {
                val v = luma[rowOffset + x].toInt() and 0xFF
                hist[v]++
                sampleCount++
            }
        }
        if (sampleCount <= 0) return luma

        val lowTarget = (sampleCount * 0.02f).toInt().coerceAtLeast(1)
        val highTarget = (sampleCount * 0.98f).toInt().coerceAtLeast(lowTarget + 1)

        var cumulative = 0
        var low = 0
        for (i in 0..255) {
            cumulative += hist[i]
            if (cumulative >= lowTarget) {
                low = i
                break
            }
        }

        cumulative = 0
        var high = 255
        for (i in 0..255) {
            cumulative += hist[i]
            if (cumulative >= highTarget) {
                high = i
                break
            }
        }

        val range = high - low
        if (range < 8) return luma

        val out = ByteArray(total)
        val scale = (255 shl 16) / range
        for (i in 0 until total) {
            val v = luma[i].toInt() and 0xFF
            val stretched = when {
                v <= low -> 0
                v >= high -> 255
                else -> ((v - low) * scale) shr 16
            }
            out[i] = stretched.coerceIn(0, 255).toByte()
        }
        return out
    }

    private fun tryDecodeSource(
        reader: MultiFormatReader,
        source: com.google.zxing.LuminanceSource
    ): DecodedBarcodeResult? {
        try {
            reader.reset()
            val res = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
            val text = res.text?.trim()
            if (!text.isNullOrEmpty()) {
                return DecodedBarcodeResult(text, res.barcodeFormat)
            }
        } catch (_: Exception) {
        }
        try {
            reader.reset()
            val res = reader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(source)))
            val text = res.text?.trim()
            if (!text.isNullOrEmpty()) {
                return DecodedBarcodeResult(text, res.barcodeFormat)
            }
        } catch (_: Exception) {
        }
        return null
    }

    private var lastFrameAnalysisTimestampMs: Long = 0L
    private const val FRAME_THROTTLE_INTERVAL_MS = 45L // ~22 FPS analysis rate

    /**
     * Smart barcode verifier:
     * - Checksummed retail barcodes (EAN-13, UPC-A, EAN-8, UPC-E, GTIN-14) and 2D codes (QR, DataMatrix, PDF417)
     *   confirm INSTANTLY on the first valid read when instantConfirmChecksummed is enabled.
     * - Non-checksummed 1D codes confirm across 2 fast frames (<150ms) to filter out stray line noise.
     */
    class BarcodeStabilityVerifier(
        val requiredDurationMs: Long = 40L,
        val requiredMatches: Int = 2,
        val maxFrameGapMs: Long = 1200L,
        val instantConfirmChecksummed: Boolean = requiredDurationMs <= 100L
    ) {
        data class VerificationUpdate(
            val candidateCode: String?,
            val progress: Float,
            val matchCount: Int,
            val isConfirmed: Boolean
        )

        @Volatile
        var candidateCode: String? = null
            private set

        @Volatile
        var firstSeenMs: Long = 0L
            private set

        @Volatile
        var lastSeenMs: Long = 0L
            private set

        @Volatile
        var matchCount: Int = 0
            private set

        @Synchronized
        fun onFrameDecoded(
            rawCode: String,
            nowMs: Long = System.currentTimeMillis(),
            format: BarcodeFormat? = null
        ): VerificationUpdate {
            val clean = rawCode.trim()
            if (clean.isEmpty()) {
                return currentStatus(nowMs)
            }

            // Instant confirmation for self-verifying checksummed retail barcodes (EAN/UPC) and 2D QR codes
            if (instantConfirmChecksummed && isSelfVerifyingBarcode(clean, format)) {
                candidateCode = clean
                firstSeenMs = nowMs
                lastSeenMs = nowMs
                matchCount = 1
                return VerificationUpdate(
                    candidateCode = clean,
                    progress = 1f,
                    matchCount = 1,
                    isConfirmed = true
                )
            }

            val currentCandidate = candidateCode
            if (currentCandidate == clean && (nowMs - lastSeenMs) <= maxFrameGapMs) {
                lastSeenMs = nowMs
                matchCount += 1
                val elapsed = (nowMs - firstSeenMs).coerceAtLeast(0L)
                val effectiveDuration = requiredDurationMs.coerceAtLeast(1L)
                val timeProgress = (elapsed.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
                val matchProgress = (matchCount.toFloat() / requiredMatches.toFloat()).coerceIn(0f, 1f)
                val overallProgress = minOf(timeProgress, matchProgress).coerceIn(0.22f, 1f)
                val confirmed = elapsed >= requiredDurationMs && matchCount >= requiredMatches
                return VerificationUpdate(
                    candidateCode = clean,
                    progress = if (confirmed) 1f else overallProgress,
                    matchCount = matchCount,
                    isConfirmed = confirmed
                )
            } else {
                candidateCode = clean
                firstSeenMs = nowMs
                lastSeenMs = nowMs
                matchCount = 1
                val confirmed = requiredMatches <= 1 && requiredDurationMs <= 0L
                return VerificationUpdate(
                    candidateCode = clean,
                    progress = if (confirmed) 1f else 0.5f,
                    matchCount = 1,
                    isConfirmed = confirmed
                )
            }
        }

        @Synchronized
        fun resetIfStale(nowMs: Long = System.currentTimeMillis()): Boolean {
            val currentCandidate = candidateCode ?: return false
            if (currentCandidate.isNotEmpty() && (nowMs - lastSeenMs) > maxFrameGapMs) {
                reset()
                return true
            }
            return false
        }

        @Synchronized
        fun reset() {
            candidateCode = null
            firstSeenMs = 0L
            lastSeenMs = 0L
            matchCount = 0
        }

        @Synchronized
        fun currentStatus(nowMs: Long = System.currentTimeMillis()): VerificationUpdate {
            val code = candidateCode ?: return VerificationUpdate(null, 0f, 0, false)
            if ((nowMs - lastSeenMs) > maxFrameGapMs) {
                reset()
                return VerificationUpdate(null, 0f, 0, false)
            }
            val elapsed = (nowMs - firstSeenMs).coerceAtLeast(0L)
            val effectiveDuration = requiredDurationMs.coerceAtLeast(1L)
            val confirmed = (instantConfirmChecksummed && isSelfVerifyingBarcode(code, null)) ||
                (elapsed >= requiredDurationMs && matchCount >= requiredMatches)
            val timeProgress = (elapsed.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
            val matchProgress = (matchCount.toFloat() / requiredMatches.toFloat()).coerceIn(0f, 1f)
            val progress = if (confirmed) {
                1f
            } else {
                minOf(timeProgress, matchProgress).coerceIn(0.22f, 0.96f)
            }
            return VerificationUpdate(code, progress, matchCount, confirmed)
        }
    }

    /**
     * Analyzes a live CameraX ImageProxy frame using the Hybrid ML Kit + Multi-Channel Color ZXing engine.
     */
    fun analyzeCameraFrame(
        imageProxy: ImageProxy,
        minIntervalMs: Long = FRAME_THROTTLE_INTERVAL_MS,
        onDetected: (String) -> Unit
    ) {
        analyzeCameraFrameWithFormat(imageProxy, minIntervalMs) { result ->
            onDetected(result.text)
        }
    }

    /**
     * Analyzes a live CameraX ImageProxy frame and returns both the barcode string and its BarcodeFormat
     * so checksummed EAN/UPC and 2D QR codes can be confirmed immediately on the first read.
     */
    fun analyzeCameraFrameWithFormat(
        imageProxy: ImageProxy,
        minIntervalMs: Long = FRAME_THROTTLE_INTERVAL_MS,
        onDetected: (DecodedBarcodeResult) -> Unit
    ) {
        val now = System.currentTimeMillis()
        if (now - lastFrameAnalysisTimestampMs < minIntervalMs) {
            try {
                imageProxy.close()
            } catch (_: Throwable) {
            }
            return
        }
        lastFrameAnalysisTimestampMs = now

        try {
            // 1. Try Google ML Kit Barcode Scanner first (handles perspective distortion, blur, and curved/colored labels)
            val mlKitResult = decodeMlKitFromImageProxy(imageProxy)
            if (mlKitResult != null && mlKitResult.text.isNotBlank()) {
                onDetected(mlKitResult)
                return
            }

            // 2. Run Multi-Channel Color & Contrast-Stretched ZXing on YUV_420_888 planes
            val zxingResult = decodeZxingMultiChannelFromYuv(imageProxy)
            if (zxingResult != null && zxingResult.text.isNotBlank()) {
                onDetected(zxingResult)
            }
        } catch (_: Throwable) {
        } finally {
            try {
                imageProxy.close()
            } catch (_: Throwable) {
            }
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun decodeMlKitFromImageProxy(imageProxy: ImageProxy): DecodedBarcodeResult? {
        val scanner = mlKitScanner ?: return null
        return try {
            val mediaImage = imageProxy.image ?: return null
            val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val barcodes = Tasks.await(scanner.process(inputImage), 85L, TimeUnit.MILLISECONDS)
            val best = barcodes?.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return null
            val raw = best.rawValue?.trim().orEmpty()
            if (raw.isEmpty()) null else DecodedBarcodeResult(raw, mapMlKitFormat(best.format))
        } catch (_: Throwable) {
            null
        }
    }

    private fun mapMlKitFormat(mlKitFormat: Int): BarcodeFormat? {
        return when (mlKitFormat) {
            Barcode.FORMAT_EAN_13 -> BarcodeFormat.EAN_13
            Barcode.FORMAT_EAN_8 -> BarcodeFormat.EAN_8
            Barcode.FORMAT_UPC_A -> BarcodeFormat.UPC_A
            Barcode.FORMAT_UPC_E -> BarcodeFormat.UPC_E
            Barcode.FORMAT_CODE_128 -> BarcodeFormat.CODE_128
            Barcode.FORMAT_CODE_39 -> BarcodeFormat.CODE_39
            Barcode.FORMAT_CODE_93 -> BarcodeFormat.CODE_93
            Barcode.FORMAT_ITF -> BarcodeFormat.ITF
            Barcode.FORMAT_CODABAR -> BarcodeFormat.CODABAR
            Barcode.FORMAT_QR_CODE -> BarcodeFormat.QR_CODE
            Barcode.FORMAT_DATA_MATRIX -> BarcodeFormat.DATA_MATRIX
            Barcode.FORMAT_PDF417 -> BarcodeFormat.PDF_417
            Barcode.FORMAT_AZTEC -> BarcodeFormat.AZTEC
            else -> null
        }
    }

    private fun decodeZxingMultiChannelFromYuv(imageProxy: ImageProxy): DecodedBarcodeResult? {
        return try {
            val planes = imageProxy.planes
            if (planes.isEmpty()) return null
            val yPlane = planes[0]
            val yBuffer = yPlane.buffer
            yBuffer.rewind()
            val yBytes = ByteArray(yBuffer.remaining())
            yBuffer.get(yBytes)

            val width = imageProxy.width
            val height = imageProxy.height
            val yRowStride = yPlane.rowStride

            val yuvData = if (yRowStride == width) {
                yBytes
            } else {
                val packed = ByteArray(width * height)
                for (y in 0 until height) {
                    val srcOffset = y * yRowStride
                    if (srcOffset + width <= yBytes.size) {
                        System.arraycopy(yBytes, srcOffset, packed, y * width, width)
                    }
                }
                packed
            }

            val reader = MultiFormatReader().apply { setHints(zxingHints) }

            // Pass 1: Standard full-frame Y plane
            val fullSource = PlanarYUVLuminanceSource(
                yuvData, width, height, 0, 0, width, height, false
            )
            tryDecodeSource(reader, fullSource)?.let { return it }

            // Center viewfinder crop coordinates (focuses on the barcode inside the reticle)
            val cropW = (width * 0.78f).toInt().coerceIn(1, width)
            val cropH = (height * 0.68f).toInt().coerceIn(1, height)
            val cropLeft = ((width - cropW) / 2).coerceAtLeast(0)
            val cropTop = ((height - cropH) / 2).coerceAtLeast(0)

            // Extract tight center Y array
            val centerY = ByteArray(cropW * cropH)
            for (y in 0 until cropH) {
                System.arraycopy(yuvData, (cropTop + y) * width + cropLeft, centerY, y * cropW, cropW)
            }

            // Pass 2: Contrast-Stretched Center Y (resolves low-contrast, faded, or glossy barcodes)
            val stretchedCenterY = stretchContrast(centerY, cropW, cropH)
            val stretchedCenterSource = PlanarYUVLuminanceSource(
                stretchedCenterY, cropW, cropH, 0, 0, cropW, cropH, false
            )
            tryDecodeSource(reader, stretchedCenterSource)?.let { return it }

            // Pass 3: Chrominance / Color-Channel Projections from U and V planes (resolves colored barcodes!)
            if (planes.size >= 3) {
                val uPlane = planes[1]
                val vPlane = planes[2]
                val uBuffer = uPlane.buffer
                val vBuffer = vPlane.buffer
                uBuffer.rewind()
                vBuffer.rewind()
                val uBytes = ByteArray(uBuffer.remaining())
                val vBytes = ByteArray(vBuffer.remaining())
                uBuffer.get(uBytes)
                vBuffer.get(vBytes)

                val uvRowStride = uPlane.rowStride
                val uvPixelStride = uPlane.pixelStride

                val redChannelCrop = ByteArray(cropW * cropH)
                val blueChannelCrop = ByteArray(cropW * cropH)
                val redGreenOpponentCrop = ByteArray(cropW * cropH)

                for (cy in 0 until cropH) {
                    val imgY = cropTop + cy
                    val uvRowOffset = (imgY shr 1) * uvRowStride
                    val yRowOffset = cy * cropW
                    for (cx in 0 until cropW) {
                        val imgX = cropLeft + cx
                        val uvIdx = uvRowOffset + (imgX shr 1) * uvPixelStride
                        val yVal = centerY[yRowOffset + cx].toInt() and 0xFF
                        val uVal = if (uvIdx in uBytes.indices) (uBytes[uvIdx].toInt() and 0xFF) - 128 else 0
                        val vVal = if (uvIdx in vBytes.indices) (vBytes[uvIdx].toInt() and 0xFF) - 128 else 0

                        // Synthesized Red channel: R = Y + 1.402 * V
                        val r = (yVal + ((359 * vVal) shr 8)).coerceIn(0, 255)
                        // Synthesized Blue channel: B = Y + 1.772 * U
                        val b = (yVal + ((454 * uVal) shr 8)).coerceIn(0, 255)
                        // Pure Chrominance Red-Green difference (isolates colored bars with identical Y brightness)
                        val rgOpponent = (128 + vVal * 2).coerceIn(0, 255)

                        val outIdx = yRowOffset + cx
                        redChannelCrop[outIdx] = r.toByte()
                        blueChannelCrop[outIdx] = b.toByte()
                        redGreenOpponentCrop[outIdx] = rgOpponent.toByte()
                    }
                }

                // Try Contrast-Stretched Red Channel (red/orange/pink/brown barcodes)
                val stretchedRed = stretchContrast(redChannelCrop, cropW, cropH)
                tryDecodeSource(
                    reader,
                    PlanarYUVLuminanceSource(stretchedRed, cropW, cropH, 0, 0, cropW, cropH, false)
                )?.let { return it }

                // Try Contrast-Stretched Red-Green Chrominance Opponent (colored bars with equal grayscale brightness)
                val stretchedOpponent = stretchContrast(redGreenOpponentCrop, cropW, cropH)
                tryDecodeSource(
                    reader,
                    PlanarYUVLuminanceSource(stretchedOpponent, cropW, cropH, 0, 0, cropW, cropH, false)
                )?.let { return it }

                // Try Contrast-Stretched Blue Channel (blue/purple/yellow barcodes)
                val stretchedBlue = stretchContrast(blueChannelCrop, cropW, cropH)
                tryDecodeSource(
                    reader,
                    PlanarYUVLuminanceSource(stretchedBlue, cropW, cropH, 0, 0, cropW, cropH, false)
                )?.let { return it }

                // Also try 90-degree rotated Red Channel for portrait camera orientation on colored barcodes
                val rotatedRed = rotateByteArray90(stretchedRed, cropW, cropH)
                tryDecodeSource(
                    reader,
                    PlanarYUVLuminanceSource(rotatedRed, cropH, cropW, 0, 0, cropH, cropW, false)
                )?.let { return it }
            }

            // Pass 4: 90-degree rotated Contrast-Stretched Center Y for portrait camera frames
            val rotatedCenter = rotateByteArray90(stretchedCenterY, cropW, cropH)
            val rotatedSource = PlanarYUVLuminanceSource(
                rotatedCenter, cropH, cropW, 0, 0, cropH, cropW, false
            )
            tryDecodeSource(reader, rotatedSource)?.let { return it }

            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun rotateByteArray90(data: ByteArray, width: Int, height: Int): ByteArray {
        val rotated = ByteArray(width * height)
        for (y in 0 until height) {
            val rowOffset = y * width
            val targetX = height - y - 1
            for (x in 0 until width) {
                rotated[x * height + targetX] = data[rowOffset + x]
            }
        }
        return rotated
    }

    private fun rotateBitmap(source: Bitmap, angle: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(angle) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}
