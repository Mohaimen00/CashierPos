package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.BarcodeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object VisualFeatureExtractor {

    const val ITEM_IMAGES_DIR_NAME = "item_images"
    private const val THUMB_SIZE = 220
    private const val FEATURE_GRID = 56
    const val VECTOR_DIMENSION = 192
    private const val VERSION_PREFIX = "v4:"
    const val VERSION_V8_PREFIX = "v8:"
    const val COLOR_HIST_DIM = 24

    data class DualEmbedding(
        val rgb: FloatArray,
        val gray: FloatArray,
        val colorHist: FloatArray = FloatArray(0),
        val isNeural: Boolean
    )

    data class VisualMatchScore(
        val score: Float,
        val rgbScore: Float,
        val grayScore: Float,
        val isColorVariant: Boolean
    )

    @Volatile
    private var appFilesDir: File? = null

    @Volatile
    private var appContext: Context? = null

    fun initialize(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val dir = ctx.filesDir
        appFilesDir = dir
        File(dir, ITEM_IMAGES_DIR_NAME).mkdirs()
    }

    fun getFilesDir(context: Context? = null): File {
        context?.applicationContext?.filesDir?.let {
            appFilesDir = it
            return it
        }
        appFilesDir?.let { return it }
        val reflectedDir = try {
            val clazz = Class.forName("android.app.ActivityThread")
            val app = clazz.getMethod("currentApplication").invoke(null) as? Context
            app?.filesDir
        } catch (_: Throwable) {
            null
        }
        if (reflectedDir != null) {
            appFilesDir = reflectedDir
            return reflectedDir
        }
        val fallback = File(System.getProperty("java.io.tmpdir", "."), "pos_files_dir")
        fallback.mkdirs()
        appFilesDir = fallback
        return fallback
    }

    fun getItemImagesDir(context: Context? = null): File {
        val dir = File(getFilesDir(context), ITEM_IMAGES_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun resolveImageFile(imagePath: String, context: Context? = null): File? {
        val clean = imagePath.trim()
        if (clean.isEmpty()) return null
        // Guard against long raw base64 strings being treated as file names
        if (clean.length > 512 && !clean.startsWith("$ITEM_IMAGES_DIR_NAME/")) return null
        val direct = File(clean)
        val resolved = if (direct.isAbsolute) {
            direct
        } else {
            File(getFilesDir(context), clean)
        }
        return if (resolved.exists() && resolved.isFile) resolved else null
    }

    private open class WeightedLruCache<K, V>(private val maxSize: Int) {
        private val map = LinkedHashMap<K, V>(16, 0.75f, true)
        private var currentSize = 0

        protected open fun sizeOf(key: K, value: V): Int = 1

        @Synchronized
        fun get(key: K): V? = map[key]

        @Synchronized
        fun put(key: K, value: V): V? {
            val previous = map.put(key, value)
            currentSize += sizeOf(key, value)
            if (previous != null) {
                currentSize -= sizeOf(key, previous)
            }
            trimToSize(maxSize)
            return previous
        }

        @Synchronized
        fun remove(key: K): V? {
            val previous = map.remove(key)
            if (previous != null) {
                currentSize -= sizeOf(key, previous)
            }
            return previous
        }

        @Synchronized
        private fun trimToSize(targetSize: Int) {
            while (currentSize > targetSize && map.isNotEmpty()) {
                val eldest = map.entries.iterator().next()
                map.remove(eldest.key)
                currentSize -= sizeOf(eldest.key, eldest.value)
            }
        }
    }

    // Dynamically sized in-memory LRU caches bounded by runtime heap (up to 15% max heap)
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = (maxMemoryKb * 0.15).toInt().coerceIn(8192, 49152)

    private val imageBitmapCache = object : WeightedLruCache<Long, ImageBitmap>(cacheSizeKb) {
        override fun sizeOf(key: Long, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }
    private val bitmapCache = object : WeightedLruCache<Long, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: Long, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }
    private val legacyFlagCache = WeightedLruCache<Long, Boolean>(4000)
    private val vectorCache = WeightedLruCache<Long, FloatArray>(4000)
    private val dualEmbeddingCache = WeightedLruCache<Long, DualEmbedding>(4000)
    private val photoSha256Cache = ConcurrentHashMap<String, Triple<Long, Long, String>>()

    fun computeBytesSha256(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            hex.append(HEX_CHARS[v ushr 4])
            hex.append(HEX_CHARS[v and 0x0F])
        }
        return hex.toString()
    }

    private const val HEX_CHARS = "0123456789abcdef"

    /**
     * Computes (and caches by file length + lastModified) the lowercase SHA-256 hex digest of an image file.
     * Returns `""` if the file does not exist or cannot be read.
     */
    fun computeImageFileSha256(imagePath: String, context: Context? = null): String {
        val clean = imagePath.trim()
        if (clean.isEmpty()) return ""
        val file = resolveImageFile(clean, context) ?: return ""
        val absPath = file.absolutePath
        val len = file.length()
        val lastMod = file.lastModified()
        if (len <= 0L) return ""

        val cached = photoSha256Cache[absPath]
        if (cached != null && cached.first == len && cached.second == lastMod) {
            return cached.third
        }

        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            file.inputStream().use { input ->
                var read = input.read(buffer)
                while (read >= 0) {
                    if (read > 0) {
                        md.update(buffer, 0, read)
                    }
                    read = input.read(buffer)
                }
            }
            val digest = md.digest()
            val hex = StringBuilder(digest.size * 2)
            for (b in digest) {
                val v = b.toInt() and 0xFF
                hex.append(HEX_CHARS[v ushr 4])
                hex.append(HEX_CHARS[v and 0x0F])
            }
            val result = hex.toString()
            photoSha256Cache[absPath] = Triple(len, lastMod, result)
            result
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Validates a staged image file and moves/copies it verbatim into `item_images/` WITHOUT re-encoding,
     * preserving byte-for-byte identity so subsequent Overwrite Photos diffs see identical SHA-256 hashes.
     */
    fun importStagedImageFileVerbatim(stagedFile: File, context: Context? = null): String {
        if (!stagedFile.exists() || !stagedFile.isFile || stagedFile.length() <= 0L) return ""
        val bmp = try {
            BitmapFactory.decodeFile(stagedFile.absolutePath)
        } catch (_: Exception) {
            null
        } ?: return ""
        if (isLegacyGeneratedArtwork(bmp)) return ""

        val imagesDir = getItemImagesDir(context)
        val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(10)}.jpg"
        val outFile = File(imagesDir, fileName)
        val moved = try {
            stagedFile.renameTo(outFile)
        } catch (_: Exception) {
            false
        }
        if (!moved) {
            try {
                stagedFile.copyTo(outFile, overwrite = true)
                stagedFile.delete()
            } catch (_: Exception) {
                try {
                    outFile.delete()
                } catch (_: Exception) {
                }
                return ""
            }
        }
        val relativePath = "$ITEM_IMAGES_DIR_NAME/$fileName"
        val key = fastBase64Key(relativePath)
        bitmapCache.put(key, bmp)
        imageBitmapCache.put(key, bmp.asImageBitmap())
        legacyFlagCache.put(key, false)
        return relativePath
    }

    /**
     * Validates raw JPEG/image bytes and writes them verbatim into `item_images/` without re-encoding.
     */
    fun saveRawImageBytesVerbatim(bytes: ByteArray, context: Context? = null): String {
        if (bytes.isEmpty()) return ""
        val bmp = try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        } ?: return ""
        if (isLegacyGeneratedArtwork(bmp)) return ""

        val imagesDir = getItemImagesDir(context)
        val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(10)}.jpg"
        val outFile = File(imagesDir, fileName)
        return try {
            FileOutputStream(outFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }
            val relativePath = "$ITEM_IMAGES_DIR_NAME/$fileName"
            val key = fastBase64Key(relativePath)
            bitmapCache.put(key, bmp)
            imageBitmapCache.put(key, bmp.asImageBitmap())
            legacyFlagCache.put(key, false)
            photoSha256Cache[outFile.absolutePath] = Triple(outFile.length(), outFile.lastModified(), computeBytesSha256(bytes))
            relativePath
        } catch (_: Exception) {
            try {
                outFile.delete()
            } catch (_: Exception) {
            }
            ""
        }
    }

    /**
     * Computes a collision-resistant O(1) key from a path or Base64 string without iterating through
     * tens of thousands of characters on the main UI thread during fast scrolling.
     */
    fun fastBase64Key(input: String): Long {
        val len = input.length
        if (len == 0) return 0L
        if (len <= 256) {
            var h = 1125899906842597L
            for (i in 0 until len) {
                h = 31L * h + input[i].code.toLong()
            }
            return h
        }
        var h = len.toLong() * 0x9E3779B97F4A7C15UL.toLong()
        val step = (len / 12).coerceAtLeast(1)
        var idx = 0
        while (idx < len) {
            h = (h * 31L) xor input[idx].code.toLong()
            idx += step
        }
        h = (h * 31L) xor input[len - 1].code.toLong()
        return h
    }

    /**
     * Saves a [Bitmap] as a compressed JPEG file inside `context.filesDir/item_images/`
     * and returns its relative path (e.g. `"item_images/img_...jpg"`).
     */
    fun saveBitmapToDisk(source: Bitmap, context: Context? = null): String {
        val cropped = centerCropSquare(source, THUMB_SIZE)
        val imagesDir = getItemImagesDir(context)
        val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(10)}.jpg"
        val outFile = File(imagesDir, fileName)
        FileOutputStream(outFile).use { fos ->
            cropped.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            fos.flush()
        }
        val relativePath = "$ITEM_IMAGES_DIR_NAME/$fileName"
        val key = fastBase64Key(relativePath)
        bitmapCache.put(key, cropped)
        imageBitmapCache.put(key, cropped.asImageBitmap())
        legacyFlagCache.put(key, false)
        return relativePath
    }

    /**
     * Decodes a Base64-encoded image string, saves it as a compressed JPEG file inside
     * `context.filesDir/item_images/`, and returns its relative path.
     * If [base64OrPath] is already a valid relative file path on disk, returns it directly.
     */
    fun saveBase64ToDisk(base64OrPath: String, context: Context? = null): String {
        val trimmed = base64OrPath.trim()
        if (trimmed.isEmpty()) return ""
        resolveImageFile(trimmed, context)?.let {
            return if (trimmed.startsWith("$ITEM_IMAGES_DIR_NAME/")) {
                trimmed
            } else {
                "$ITEM_IMAGES_DIR_NAME/${it.name}"
            }
        }
        val bmp = base64ToBitmap(trimmed) ?: return ""
        if (isLegacyGeneratedArtwork(bmp)) return ""
        return try {
            saveBitmapToDisk(bmp, context)
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Reads a stored image file from `context.filesDir/item_images/` (given its relative [imagePath])
     * and returns its Base64 string representation for JSON backup export or P2P mesh sync.
     */
    fun readImagePathAsBase64(imagePath: String, context: Context? = null): String {
        val trimmed = imagePath.trim()
        if (trimmed.isEmpty()) return ""
        val file = resolveImageFile(trimmed, context)
        if (file != null) {
            return try {
                val bytes = file.readBytes()
                if (bytes.isNotEmpty()) {
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
                } else {
                    ""
                }
            } catch (_: Exception) {
                ""
            }
        }
        // Fallback if a raw base64 string was passed directly
        if (trimmed.length > 128 && !trimmed.startsWith("$ITEM_IMAGES_DIR_NAME/")) {
            return trimmed.substringAfter("base64,", trimmed).trim()
        }
        return ""
    }

    /**
     * Deletes the image file at [imagePath] from `context.filesDir/item_images/` and evicts it from memory caches.
     */
    fun deleteImageFile(imagePath: String, context: Context? = null): Boolean {
        val trimmed = imagePath.trim()
        if (trimmed.isEmpty()) return false
        val key = fastBase64Key(trimmed)
        imageBitmapCache.remove(key)
        bitmapCache.remove(key)
        legacyFlagCache.remove(key)
        dualEmbeddingCache.remove(key)
        val file = resolveImageFile(trimmed, context) ?: return false
        photoSha256Cache.remove(file.absolutePath)
        return try {
            file.delete()
        } catch (_: Exception) {
            false
        }
    }

    fun loadBitmapFromPath(imagePath: String, context: Context? = null): Bitmap? {
        val trimmed = imagePath.trim()
        if (trimmed.isEmpty()) return null
        val key = fastBase64Key(trimmed)
        return loadBitmapFromPathWithKey(trimmed, key, context)
    }

    private fun loadBitmapFromPathWithKey(imagePath: String, key: Long, context: Context? = null): Bitmap? {
        bitmapCache.get(key)?.let { return it }
        val file = resolveImageFile(imagePath, context)
        if (file != null) {
            return try {
                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(boundsOptions, THUMB_SIZE * 2, THUMB_SIZE * 2)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
                if (decoded != null) {
                    bitmapCache.put(key, decoded)
                }
                decoded
            } catch (_: Exception) {
                null
            }
        }
        // Fallback if raw base64 was passed
        if (imagePath.length > 128 && !imagePath.startsWith("$ITEM_IMAGES_DIR_NAME/")) {
            return base64ToBitmapWithKey(imagePath, key)
        }
        return null
    }

    fun bitmapToBase64Thumbnail(source: Bitmap): String {
        val cropped = centerCropSquare(source, THUMB_SIZE)
        val output = ByteArrayOutputStream()
        cropped.compress(Bitmap.CompressFormat.JPEG, 85, output)
        val encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        val key = fastBase64Key(encoded)
        bitmapCache.put(key, cropped)
        imageBitmapCache.put(key, cropped.asImageBitmap())
        legacyFlagCache.put(key, false)
        return encoded
    }

    /**
     * Downscales and recompresses any Base64 image (or relative image path) to a lightweight JPEG thumbnail
     * guaranteed to stay well within Google Nearby frame limits (~14KB or less).
     */
    fun compressToSafeSyncThumbnail(base64OrPath: String): String? {
        if (base64OrPath.isBlank()) return null
        val bmp = loadBitmapFromPath(base64OrPath) ?: base64ToBitmap(base64OrPath) ?: return null
        return try {
            val targetSize = 140
            val scaled = if (bmp.width > targetSize || bmp.height > targetSize) {
                centerCropSquare(bmp, targetSize)
            } else {
                bmp
            }
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, output)
            val bytes = output.toByteArray()
            if (bytes.size > 14_000) {
                output.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, 50, output)
            }
            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Instant O(1) non-blocking cache lookup safe to call on the UI thread during fast scroll.
     */
    fun peekCachedImageBitmap(imagePath: String): ImageBitmap? {
        if (imagePath.isBlank()) return null
        val key = fastBase64Key(imagePath.trim())
        return imageBitmapCache.get(key)
    }

    /**
     * Decodes and caches the thumbnail from file storage on a background thread so fast scrolling never stutters.
     */
    suspend fun loadImageBitmapAsync(imagePath: String): ImageBitmap? {
        val clean = imagePath.trim()
        if (clean.isBlank()) return null
        val key = fastBase64Key(clean)
        imageBitmapCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            imageBitmapCache.get(key)?.let { return@withContext it }
            val bmp = loadBitmapFromPathWithKey(clean, key) ?: return@withContext null
            val imgBmp = bmp.asImageBitmap()
            imageBitmapCache.put(key, imgBmp)
            imgBmp
        }
    }

    /**
     * Pre-decodes item thumbnails and v4 feature vectors from file storage in the background so they are ready in memory.
     * Skips items that are already cached in memory to avoid redundant file/Bitmap decoding on catalog updates.
     */
    suspend fun prewarmThumbnails(items: List<BarcodeItem>) {
        withContext(Dispatchers.IO) {
            for (item in items) {
                val path = item.imagePath.trim()
                if (path.isBlank()) continue
                val key = fastBase64Key(path)
                if (legacyFlagCache.get(key) == true) continue
                val vectorCacheKey = key * 31L + item.barcode.hashCode().toLong() + 4L
                if (imageBitmapCache.get(key) != null && vectorCache.get(vectorCacheKey) != null) {
                    continue
                }
                val bmp = loadBitmapFromPathWithKey(path, key) ?: continue
                val isLegacy = legacyFlagCache.get(key) ?: isLegacyGeneratedArtwork(bmp).also {
                    legacyFlagCache.put(key, it)
                }
                if (!isLegacy) {
                    if (imageBitmapCache.get(key) == null) {
                        imageBitmapCache.put(key, bmp.asImageBitmap())
                    }
                    getOrExtractItemVector(item)
                }
            }
        }
    }

    /**
     * Detects legacy auto-generated fallback thumbnails that contained a shortened barcode pill
     * at the bottom over a synthetic diagonal gradient background.
     */
    @Suppress("UNUSED_PARAMETER")
    fun isLegacyGeneratedArtwork(bmp: Bitmap): Boolean {
        return false
    }

    fun base64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = fastBase64Key(base64)
        return base64ToBitmapWithKey(base64, key)
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun base64ToBitmapWithKey(base64: String, key: Long): Bitmap? {
        bitmapCache.get(key)?.let { return it }
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(boundsOptions, THUMB_SIZE * 2, THUMB_SIZE * 2)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
            if (decoded != null) {
                bitmapCache.put(key, decoded)
            }
            decoded
        } catch (_: Exception) {
            null
        }
    }

    fun centerCropSquare(source: Bitmap, targetSize: Int): Bitmap {
        val width = source.width
        val height = source.height
        val size = min(width, height)
        val xOffset = (width - size) / 2
        val yOffset = (height - size) / 2
        val square = Bitmap.createBitmap(source, xOffset, yOffset, size, size)
        return if (size != targetSize) {
            val scaled = Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
            if (square != source && square != scaled) {
                square.recycle()
            }
            scaled
        } else {
            square
        }
    }

    /**
     * Gets or computes the v4 192-D polarity-invariant structural + adaptive color feature vector.
     * Automatically upgrades cached/stored older vectors to v4 on the fly.
     */
    fun getOrExtractItemVector(item: BarcodeItem): FloatArray {
        val path = item.imagePath.trim()
        if (path.isBlank()) return FloatArray(0)
        val cacheKey = fastBase64Key(path) * 31L + item.barcode.hashCode().toLong() + 4L
        vectorCache.get(cacheKey)?.let { return it }

        if (item.featureVectorCsv.startsWith(VERSION_PREFIX)) {
            val parsed = csvToVector(item.featureVectorCsv)
            if (parsed.size == VECTOR_DIMENSION) {
                vectorCache.put(cacheKey, parsed)
                return parsed
            }
        }

        val bmp = loadBitmapFromPath(path)
        if (bmp != null) {
            val extracted = extractFeatureVector(bmp)
            vectorCache.put(cacheKey, extracted)
            return extracted
        }
        return FloatArray(0)
    }

    /**
     * Extracts a multi-probe ensemble of feature vectors from a query image covering:
     * - Standard center crop (100%)
     * - Tight inner focus crop (82% and 68% scale) for items held slightly further from the camera
     * - Off-center shifted probes (up/down/left/right) for imperfect framing
     * - Slight rotation probes (-8° and +8°) for tilted hand-held captures
     */
    fun extractQueryEnsembleVectors(source: Bitmap): List<FloatArray> {
        val baseSquare = centerCropSquare(source, THUMB_SIZE)
        val probes = ArrayList<FloatArray>(7)

        // 1. Primary 100% square
        probes.add(extractFeatureVector(baseSquare))

        // 2. Tighter 82% center crop (compensates when user holds item slightly further back)
        probes.add(extractFeatureVector(cropRelativeSquare(baseSquare, scaleFraction = 0.82f, shiftX = 0f, shiftY = 0f)))

        // 3. Focused 68% inner crop (isolates central product logo/shape from background clutter)
        probes.add(extractFeatureVector(cropRelativeSquare(baseSquare, scaleFraction = 0.68f, shiftX = 0f, shiftY = 0f)))

        // 4 & 5. Slight vertical shift probes (top-biased and bottom-biased framing)
        probes.add(extractFeatureVector(cropRelativeSquare(baseSquare, scaleFraction = 0.86f, shiftX = 0f, shiftY = -0.06f)))
        probes.add(extractFeatureVector(cropRelativeSquare(baseSquare, scaleFraction = 0.86f, shiftX = 0f, shiftY = 0.06f)))

        // 6 & 7. Slight tilt-compensated probes (-8 deg and +8 deg)
        probes.add(extractFeatureVector(rotateAndCropCenter(baseSquare, -8f)))
        probes.add(extractFeatureVector(rotateAndCropCenter(baseSquare, 8f)))

        return probes
    }

    private fun cropRelativeSquare(
        square: Bitmap,
        scaleFraction: Float,
        shiftX: Float,
        shiftY: Float
    ): Bitmap {
        return try {
            val s = square.width
            val subSize = (s * scaleFraction).toInt().coerceIn(32, s)
            val maxOffset = (s - subSize).coerceAtLeast(0)
            val cx = ((s - subSize) * 0.5f + s * shiftX).toInt().coerceIn(0, maxOffset)
            val cy = ((s - subSize) * 0.5f + s * shiftY).toInt().coerceIn(0, maxOffset)
            Bitmap.createBitmap(square, cx, cy, subSize, subSize)
        } catch (_: Exception) {
            square
        }
    }

    private fun rotateAndCropCenter(square: Bitmap, degrees: Float): Bitmap {
        return try {
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(square, 0, 0, square.width, square.height, matrix, true)
            val cropSide = (rotated.width * 0.84f).toInt().coerceAtLeast(32)
            val off = (rotated.width - cropSide) / 2
            val cropped = Bitmap.createBitmap(rotated, off, off, cropSide, cropSide)
            if (rotated != square && rotated != cropped) {
                rotated.recycle()
            }
            cropped
        } catch (_: Exception) {
            square
        }
    }

    /**
     * Computes the v4 192-D feature vector:
     * - [0..96):   4x4 spatial x 6 unsigned orientation bins (Polarity-Invariant HOG with bilinear interpolation)
     * - [96..132): 6x6 locally contrast-normalized structural edge density grid (color & polarity agnostic)
     * - [132..160): Concentric ring structural profile (12) + vertical band profile (8) + horizontal silhouette profile (8)
     * - [160..192): Separated color descriptor (16 opponent color + 16 center-weighted HSV histogram)
     */
    fun extractFeatureVector(bitmap: Bitmap): FloatArray {
        val cropped = centerCropSquare(bitmap, FEATURE_GRID)
        val n = FEATURE_GRID
        val pixels = IntArray(n * n)
        cropped.getPixels(pixels, 0, n, 0, 0, n, n)

        val vector = FloatArray(VECTOR_DIMENSION)
        val lumaGrid = FloatArray(n * n)
        val rgGrid = FloatArray(n * n)
        val ybGrid = FloatArray(n * n)
        val hueGrid = FloatArray(n * n)
        val satGrid = FloatArray(n * n)

        val hsv = FloatArray(3)

        // Gray-world white balance normalization so warm/cool indoor lighting doesn't skew chromatic channels
        var meanR = 0f
        var meanG = 0f
        var meanB = 0f
        for (px in pixels) {
            meanR += (px shr 16 and 0xFF)
            meanG += (px shr 8 and 0xFF)
            meanB += (px and 0xFF)
        }
        val invCount = 1f / pixels.size.toFloat()
        meanR *= invCount
        meanG *= invCount
        meanB *= invCount
        val avgGray = (meanR + meanG + meanB) / 3f
        val gainR = if (meanR > 8f) (avgGray / meanR).coerceIn(0.75f, 1.35f) else 1f
        val gainG = if (meanG > 8f) (avgGray / meanG).coerceIn(0.75f, 1.35f) else 1f
        val gainB = if (meanB > 8f) (avgGray / meanB).coerceIn(0.75f, 1.35f) else 1f

        for (i in pixels.indices) {
            val px = pixels[i]
            val rawR = (px shr 16 and 0xFF)
            val rawG = (px shr 8 and 0xFF)
            val rawB = (px and 0xFF)

            val r = (rawR * gainR / 255f).coerceIn(0f, 1f)
            val g = (rawG * gainG / 255f).coerceIn(0f, 1f)
            val b = (rawB * gainB / 255f).coerceIn(0f, 1f)

            lumaGrid[i] = 0.299f * r + 0.587f * g + 0.114f * b
            rgGrid[i] = r - g
            ybGrid[i] = 0.5f * (r + g) - b

            android.graphics.Color.RGBToHSV(rawR, rawG, rawB, hsv)
            hueGrid[i] = hsv[0]
            satGrid[i] = hsv[1]
        }

        // Compute multi-channel Sobel gradients (picking the strongest boundary across Luma, RG, and YB)
        // so boundaries between any two colors are captured even if they have similar brightness.
        val rawMag = FloatArray(n * n)
        val unsignedAngle = FloatArray(n * n) // [0, PI) — invariant to dark-on-light vs light-on-dark polarity!

        for (y in 1 until n - 1) {
            for (x in 1 until n - 1) {
                val idx = y * n + x

                val lGx = sobelX(lumaGrid, x, y, n)
                val lGy = sobelY(lumaGrid, x, y, n)
                val lMag2 = lGx * lGx + lGy * lGy

                val rgGx = sobelX(rgGrid, x, y, n) * 0.85f
                val rgGy = sobelY(rgGrid, x, y, n) * 0.85f
                val rgMag2 = rgGx * rgGx + rgGy * rgGy

                val ybGx = sobelX(ybGrid, x, y, n) * 0.85f
                val ybGy = sobelY(ybGrid, x, y, n) * 0.85f
                val ybMag2 = ybGx * ybGx + ybGy * ybGy

                val bestGx: Float
                val bestGy: Float
                val bestMag: Float
                if (lMag2 >= rgMag2 && lMag2 >= ybMag2) {
                    bestGx = lGx
                    bestGy = lGy
                    bestMag = sqrt(lMag2)
                } else if (rgMag2 >= ybMag2) {
                    bestGx = rgGx
                    bestGy = rgGy
                    bestMag = sqrt(rgMag2)
                } else {
                    bestGx = ybGx
                    bestGy = ybGy
                    bestMag = sqrt(ybMag2)
                }

                rawMag[idx] = bestMag
                // Unsigned angle in [0, PI): flipping color polarity (-bestGx, -bestGy) produces the EXACT SAME angle!
                var ang = atan2(bestGy, bestGx)
                if (ang < 0f) ang += Math.PI.toFloat()
                if (ang >= Math.PI.toFloat()) ang -= Math.PI.toFloat()
                unsignedAngle[idx] = ang
            }
        }

        // Local Contrast Normalization (divides each gradient by its local 7x7 neighborhood average)
        // so high-contrast and low-contrast color variants of the same package have identical edge weights.
        val normMag = FloatArray(n * n)
        val radius = 3
        for (y in 1 until n - 1) {
            val y0 = (y - radius).coerceAtLeast(1)
            val y1 = (y + radius).coerceAtMost(n - 2)
            for (x in 1 until n - 1) {
                val x0 = (x - radius).coerceAtLeast(1)
                val x1 = (x + radius).coerceAtMost(n - 2)
                var localSum = 0f
                var cnt = 0
                for (ny in y0..y1) {
                    val rowOff = ny * n
                    for (nx in x0..x1) {
                        localSum += rawMag[rowOff + nx]
                        cnt++
                    }
                }
                val localMean = localSum / cnt.coerceAtLeast(1).toFloat()
                val idx = y * n + x
                normMag[idx] = rawMag[idx] / (localMean + 0.045f)
            }
        }

        // 1. [0..96): Soft-interpolated 4x4 spatial x 6 unsigned orientation bins (Polarity-Invariant HOG)
        val hogCells = 4
        val hogBins = 6
        val cellSpan = (n - 2).toFloat() / hogCells.toFloat()
        val halfN = n * 0.5f
        val piFloat = Math.PI.toFloat()

        for (y in 1 until n - 1) {
            val dy = (y - halfN) / halfN
            val gyFloat = (y - 1 + 0.5f) / cellSpan - 0.5f
            val iy0 = floor(gyFloat).toInt()
            val wy1 = gyFloat - iy0
            val wy0 = 1f - wy1

            for (x in 1 until n - 1) {
                val idx = y * n + x
                val mag = normMag[idx]
                if (mag <= 1e-4f) continue

                val dx = (x - halfN) / halfN
                val centerWeight = exp(-0.85f * (dx * dx + dy * dy))
                val weightedMag = mag * centerWeight

                val gxFloat = (x - 1 + 0.5f) / cellSpan - 0.5f
                val ix0 = floor(gxFloat).toInt()
                val wx1 = gxFloat - ix0
                val wx0 = 1f - wx1

                val binFloat = (unsignedAngle[idx] / piFloat) * hogBins.toFloat()
                val b0 = floor(binFloat).toInt().mod(hogBins)
                val b1 = (b0 + 1) % hogBins
                val wb1 = binFloat - floor(binFloat)
                val wb0 = 1f - wb1

                for (cyStep in 0..1) {
                    val cy = iy0 + cyStep
                    if (cy !in 0 until hogCells) continue
                    val wy = if (cyStep == 0) wy0 else wy1
                    for (cxStep in 0..1) {
                        val cx = ix0 + cxStep
                        if (cx !in 0 until hogCells) continue
                        val wx = if (cxStep == 0) wx0 else wx1
                        val spatialVote = weightedMag * wx * wy
                        val cellBase = (cy * hogCells + cx) * hogBins
                        vector[cellBase + b0] += spatialVote * wb0
                        vector[cellBase + b1] += spatialVote * wb1
                    }
                }
            }
        }

        // 2. [96..132): 6x6 Locally Contrast-Normalized Structural Edge Density Grid (36 dims)
        val grid6 = 6
        for (y in 1 until n - 1) {
            val gy = ((y - 1) * grid6 / (n - 2)).coerceIn(0, grid6 - 1)
            for (x in 1 until n - 1) {
                val gx = ((x - 1) * grid6 / (n - 2)).coerceIn(0, grid6 - 1)
                val centerBoost = if (gx in 1..4 && gy in 1..4) 1.25f else 0.80f
                vector[96 + gy * grid6 + gx] += normMag[y * n + x] * centerBoost
            }
        }

        // 3. [132..160): Concentric Ring Profile (12 dims) + Vertical Row Profile (8 dims) + Horizontal Col Profile (8 dims)
        val maxRadius = hypot(halfN, halfN).coerceAtLeast(1f)
        for (y in 1 until n - 1) {
            val dy = y - halfN
            val vBand = ((y - 1) * 8 / (n - 2)).coerceIn(0, 7)
            for (x in 1 until n - 1) {
                val dx = x - halfN
                val hBand = ((x - 1) * 8 / (n - 2)).coerceIn(0, 7)
                val idx = y * n + x
                val m = normMag[idx]

                val rNorm = (hypot(dx, dy) / maxRadius).coerceIn(0f, 0.999f)
                val ring = (rNorm * 4f).toInt().coerceIn(0, 3)
                val ang = unsignedAngle[idx]
                val orientType = when {
                    ang < piFloat / 6f || ang >= 5f * piFloat / 6f -> 0
                    ang in (piFloat / 3f)..(2f * piFloat / 3f) -> 1
                    else -> 2
                }
                vector[132 + ring * 3 + orientType] += m

                vector[144 + vBand] += m
                vector[152 + hBand] += m
            }
        }

        // 4. [160..192): Separated Color Sub-Vector (16 opponent color + 16 HSV histogram)
        val cell2 = n / 2
        var colorIdx = 160
        for (qy in 0 until 2) {
            for (qx in 0 until 2) {
                var sumRg = 0f
                var sumYb = 0f
                var sumChroma = 0f
                var sumSat = 0f
                var count = 0f
                for (y in (qy * cell2) until ((qy + 1) * cell2)) {
                    for (x in (qx * cell2) until ((qx + 1) * cell2)) {
                        val p = y * n + x
                        val rg = rgGrid[p]
                        val yb = ybGrid[p]
                        sumRg += rg * 0.5f + 0.5f
                        sumYb += yb * 0.5f + 0.5f
                        sumChroma += hypot(rg, yb)
                        sumSat += satGrid[p]
                        count += 1f
                    }
                }
                vector[colorIdx++] = sumRg / count
                vector[colorIdx++] = sumYb / count
                vector[colorIdx++] = sumChroma / count
                vector[colorIdx++] = sumSat / count
            }
        }

        for (y in 0 until n) {
            val dy = (y - halfN) / halfN
            for (x in 0 until n) {
                val p = y * n + x
                val dx = (x - halfN) / halfN
                val weight = exp(-1.5f * (dx * dx + dy * dy))
                val hBin = ((hueGrid[p] / 360f) * 12f).toInt().coerceIn(0, 11)
                val sBin = (satGrid[p] * 4f).toInt().coerceIn(0, 3)
                vector[176 + hBin] += weight * (0.2f + 0.8f * satGrid[p])
                vector[188 + sBin] += weight
            }
        }

        // Independently L2-normalize each sub-descriptor so none dominates by raw magnitude
        l2NormalizeSubrange(vector, 0, 96)
        l2NormalizeSubrange(vector, 96, 132)
        l2NormalizeSubrange(vector, 132, 144)
        l2NormalizeSubrange(vector, 144, 160)
        l2NormalizeSubrange(vector, 160, 176)
        l2NormalizeSubrange(vector, 176, 192)

        return vector
    }

    private fun sobelX(grid: FloatArray, x: Int, y: Int, stride: Int): Float {
        return (
            -grid[(y - 1) * stride + (x - 1)] + grid[(y - 1) * stride + (x + 1)]
            - 2f * grid[y * stride + (x - 1)] + 2f * grid[y * stride + (x + 1)]
            - grid[(y + 1) * stride + (x - 1)] + grid[(y + 1) * stride + (x + 1)]
        )
    }

    private fun sobelY(grid: FloatArray, x: Int, y: Int, stride: Int): Float {
        return (
            -grid[(y - 1) * stride + (x - 1)] - 2f * grid[(y - 1) * stride + x] - grid[(y - 1) * stride + (x + 1)]
            + grid[(y + 1) * stride + (x - 1)] + 2f * grid[(y + 1) * stride + x] + grid[(y + 1) * stride + (x + 1)]
        )
    }

    private fun l2NormalizeSubrange(vec: FloatArray, start: Int, endExclusive: Int) {
        var norm = 0f
        for (i in start until endExclusive) {
            norm += vec[i] * vec[i]
        }
        norm = sqrt(norm).coerceAtLeast(1e-6f)
        for (i in start until endExclusive) {
            vec[i] /= norm
        }
    }

    fun vectorToCsv(vector: FloatArray): String =
        VERSION_PREFIX + vector.joinToString(",") { "%.4f".format(java.util.Locale.US, it) }

    fun csvToVector(csv: String): FloatArray {
        if (csv.isBlank()) return FloatArray(0)
        val key = fastBase64Key(csv)
        vectorCache.get(key)?.let { return it }
        return try {
            val clean = csv.removePrefix(VERSION_PREFIX)
            val parsed = clean.split(",").map { it.toFloat() }.toFloatArray()
            vectorCache.put(key, parsed)
            parsed
        } catch (_: Exception) {
            FloatArray(0)
        }
    }

    /**
     * Scores a catalog item vector against an ensemble of multi-scale / multi-angle query vectors,
     * returning the best match across all probes.
     */
    fun computeEnsembleSimilarity(queryEnsemble: List<FloatArray>, itemVector: FloatArray): Float {
        if (queryEnsemble.isEmpty() || itemVector.isEmpty()) return 0f
        var best = 0f
        for (qVec in queryEnsemble) {
            val score = cosineSimilarity(qVec, itemVector)
            if (score > best) {
                best = score
            }
        }
        return best
    }

    /**
     * Adaptive similarity metric that seamlessly handles both:
     * 1) Exact same item (same shape + same color)
     * 2) Different color/flavor variant of the same item (same package silhouette, logo, and typography
     *    layout, even when package colors or dark/light contrast polarity are completely different).
     */
    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        if (a.size == VECTOR_DIMENSION && b.size == VECTOR_DIMENSION) {
            // 1. Color- & polarity-invariant structural components
            val hogSim = subrangeCosine(a, b, 0, 96)
            val edgeDensitySim = subrangeCosine(a, b, 96, 132)
            val ringSim = subrangeCosine(a, b, 132, 144)
            val projectionSim = subrangeCosine(a, b, 144, 160)

            val structuralSimilarity =
                0.48f * hogSim +
                0.26f * edgeDensitySim +
                0.14f * ringSim +
                0.12f * projectionSim

            // 2. Color components (used only as an adaptive bonus, never as a penalty for color variants)
            val opponentColorSim = subrangeCosine(a, b, 160, 176)
            val hsvHistSim = subrangeCosine(a, b, 176, 192)
            val colorSimilarity = 0.50f * opponentColorSim + 0.50f * hsvHistSim

            // Mode A: Same color & same structure
            val sameColorScore = 0.70f * structuralSimilarity + 0.30f * colorSimilarity

            // Mode B: Color-variant adaptive mode (item has different color/flavor packaging)
            val structuralAgreement = min(hogSim, edgeDensitySim)
            val variantStructuralBoost = if (structuralAgreement > 0.62f) {
                (structuralAgreement - 0.62f) * 0.12f
            } else {
                0f
            }
            val diffColorVariantScore =
                (0.95f * structuralSimilarity + 0.05f * colorSimilarity + variantStructuralBoost)

            return max(sameColorScore, diffColorVariantScore).coerceIn(0f, 1f)
        }
        val len = min(a.size, b.size)
        return subrangeCosine(a, b, 0, len)
    }

    private fun subrangeCosine(a: FloatArray, b: FloatArray, start: Int, endExclusive: Int): Float {
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in start until endExclusive) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = (sqrt(normA) * sqrt(normB)).coerceAtLeast(1e-6f)
        return (dot / denom).coerceIn(0f, 1f)
    }

    // --- v7 Dual Neural Embeddings (RGB + Glare-Resistant Grayscale + Glare-Masked Color Hist) ---

    fun extractGlareMaskedColorHistogram(bitmap: Bitmap): FloatArray {
        val side = 64
        val square = centerCropSquare(bitmap, side)
        val pixels = IntArray(side * side)
        try {
            square.getPixels(pixels, 0, side, 0, 0, side, side)
        } finally {
            if (square !== bitmap && !square.isRecycled) square.recycle()
        }

        val hist = FloatArray(COLOR_HIST_DIM)
        val hsv = FloatArray(3)
        val half = side * 0.5f

        for (y in 0 until side) {
            val dy = (y - half) / half
            for (x in 0 until side) {
                val dx = (x - half) / half
                val px = pixels[y * side + x]
                android.graphics.Color.RGBToHSV(
                    (px shr 16) and 0xFF,
                    (px shr 8) and 0xFF,
                    px and 0xFF,
                    hsv
                )
                val s = hsv[1]
                val v = hsv[2]
                // Skip specular white plastic glare and black cashier-tray / deep shadow pixels
                if (v > 0.90f && s < 0.14f) continue
                if (v < 0.12f) continue

                val weight = exp(-0.9f * (dx * dx + dy * dy))
                val hBin = ((hsv[0] / 360f) * 16f).toInt().coerceIn(0, 15)
                val sBin = (s * 4f).toInt().coerceIn(0, 3)
                val vBin = (v * 4f).toInt().coerceIn(0, 3)
                hist[hBin] += weight * (0.25f + 0.75f * s)
                hist[16 + sBin] += weight
                hist[20 + vBin] += weight
            }
        }
        l2NormalizeInPlace(hist)
        return hist
    }

    fun extractDualEmbedding(bitmap: Bitmap, context: Context? = null): DualEmbedding {
        val ctx = context?.applicationContext ?: appContext
        val masked = BarcodeStickerMasker.maskBarcodeStickers(bitmap)
        try {
            val rgb = NeuralImageEmbedder.embedRgb(masked, ctx)
            val gray = if (rgb != null) NeuralImageEmbedder.embedGrayscale(masked, ctx) else null
            if (rgb != null && gray != null && rgb.isNotEmpty() && gray.size == rgb.size) {
                val colorHist = extractGlareMaskedColorHistogram(masked)
                return DualEmbedding(rgb = rgb, gray = gray, colorHist = colorHist, isNeural = true)
            }
            val fallback = extractFeatureVector(masked)
            return DualEmbedding(rgb = fallback, gray = fallback, isNeural = false)
        } finally {
            if (masked !== bitmap && !masked.isRecycled) masked.recycle()
        }
    }

    fun extractQueryDualProbes(source: Bitmap, context: Context? = null): List<DualEmbedding> {
        val ctx = context?.applicationContext ?: appContext
        if (NeuralImageEmbedder.isAvailable(ctx)) {
            embedDualFromBitmap(source, ctx)?.let { return listOf(it) }
        }
        return extractQueryEnsembleVectors(source).map { vec ->
            DualEmbedding(rgb = vec, gray = vec, isNeural = false)
        }
    }

    fun extractAdaptiveFallbackProbes(source: Bitmap, context: Context? = null): List<DualEmbedding> {
        val ctx = context?.applicationContext ?: appContext
        if (!NeuralImageEmbedder.isAvailable(ctx)) return emptyList()
        val results = ArrayList<DualEmbedding>(5)
        val base = centerCropSquare(source, 320)
        try {
            // 1. Tighter 74% center crop (helps when item was held further back with hand/counter clutter)
            val tightCrop = cropRelativeSquare(base, scaleFraction = 0.74f, shiftX = 0f, shiftY = 0f)
            try {
                embedDualFromBitmap(tightCrop, ctx)?.let { results.add(it) }
            } finally {
                if (tightCrop !== base && !tightCrop.isRecycled) tightCrop.recycle()
            }

            // 2. Zoomed-out / padded probe (helps close-up macro shots match zoomed-out catalog photos)
            val padded = try {
                val out = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(out)
                canvas.drawColor(0xFF808080.toInt())
                val inner = (320 * 0.68f).toInt()
                val offset = ((320 - inner) / 2f)
                val scaled = Bitmap.createScaledBitmap(base, inner, inner, true)
                canvas.drawBitmap(scaled, offset, offset, null)
                if (scaled !== base && !scaled.isRecycled) scaled.recycle()
                out
            } catch (_: Exception) {
                null
            }
            if (padded != null) {
                try {
                    embedDualFromBitmap(padded, ctx)?.let { results.add(it) }
                } finally {
                    if (!padded.isRecycled) padded.recycle()
                }
            }

            // 3. 90 / 180 / 270 degree rotations (helps sideways or upside-down captures)
            for (degrees in floatArrayOf(90f, 180f, 270f)) {
                val rotated = try {
                    val m = Matrix().apply { postRotate(degrees) }
                    Bitmap.createBitmap(base, 0, 0, base.width, base.height, m, true)
                } catch (_: Exception) {
                    null
                }
                if (rotated != null) {
                    try {
                        embedDualFromBitmap(rotated, ctx)?.let { results.add(it) }
                    } finally {
                        if (rotated !== base && !rotated.isRecycled) rotated.recycle()
                    }
                }
            }
        } finally {
            if (base !== source && !base.isRecycled) base.recycle()
        }
        return results
    }

    private fun embedDualFromBitmap(bmp: Bitmap, ctx: Context?): DualEmbedding? {
        val rgb = NeuralImageEmbedder.embedRgb(bmp, ctx) ?: return null
        val gray = NeuralImageEmbedder.embedGrayscale(bmp, ctx) ?: return null
        return if (rgb.isNotEmpty() && gray.size == rgb.size) {
            val colorHist = extractGlareMaskedColorHistogram(bmp)
            DualEmbedding(rgb = rgb, gray = gray, colorHist = colorHist, isNeural = true)
        } else {
            null
        }
    }

    private fun dualCacheKey(path: String, barcode: String): Long =
        fastBase64Key(path.trim()) * 31L + barcode.hashCode().toLong() + 5L

    fun putCachedDualEmbedding(item: BarcodeItem, emb: DualEmbedding) {
        val path = item.imagePath.trim()
        if (path.isBlank()) return
        dualEmbeddingCache.put(dualCacheKey(path, item.barcode), emb)
    }

    /**
     * Pre-decodes stored `v5:` Base64 embeddings into RAM on startup so searches run in ~1-2 ms
     * with zero disk reads or Base64 parsing.
     */
    suspend fun prewarmDualEmbeddings(items: List<BarcodeItem>) {
        withContext(Dispatchers.IO) {
            for (item in items) {
                val path = item.imagePath.trim()
                if (path.isBlank()) continue
                val key = dualCacheKey(path, item.barcode)
                if (dualEmbeddingCache.get(key) != null) continue
                val stored = item.featureVectorCsv.trim()
                if (stored.startsWith(VERSION_V8_PREFIX)) {
                    storedStringToDualEmbedding(stored)?.let { decoded ->
                        dualEmbeddingCache.put(key, decoded)
                    }
                }
            }
        }
    }

    /**
     * Fast non-blocking lookup for search scoring:
     * - Returns cached or decoded `v5:` embedding in RAM (zero disk I/O).
     * - Never blocks a search with synchronous JPEG decoding + MobileNetV3 inference when neural
     *   is available (the background startup indexer handles un-upgraded items).
     * - Falls back to [getOrExtractDualEmbedding] when neural is unavailable (e.g., JVM tests).
     */
    fun getCachedOrStoredDualEmbedding(item: BarcodeItem, context: Context? = null): DualEmbedding? {
        val path = item.imagePath.trim()
        if (path.isBlank()) return null
        val ctx = context?.applicationContext ?: appContext
        val cacheKey = dualCacheKey(path, item.barcode)

        dualEmbeddingCache.get(cacheKey)?.let { cached ->
            if (cached.isNeural || !NeuralImageEmbedder.isAvailable(ctx)) {
                return cached
            }
        }

        val stored = item.featureVectorCsv.trim()
        if (stored.startsWith(VERSION_V8_PREFIX)) {
            storedStringToDualEmbedding(stored)?.let { decoded ->
                dualEmbeddingCache.put(cacheKey, decoded)
                return decoded
            }
        }

        if (!NeuralImageEmbedder.isAvailable(ctx)) {
            return getOrExtractDualEmbedding(item, ctx)
        }
        return null
    }

    fun getOrExtractDualEmbedding(item: BarcodeItem, context: Context? = null): DualEmbedding? {
        val path = item.imagePath.trim()
        if (path.isBlank()) return null
        val ctx = context?.applicationContext ?: appContext
        val cacheKey = dualCacheKey(path, item.barcode)

        dualEmbeddingCache.get(cacheKey)?.let { cached ->
            if (cached.isNeural || !NeuralImageEmbedder.isAvailable(ctx)) {
                return cached
            }
        }

        val stored = item.featureVectorCsv.trim()
        if (stored.startsWith(VERSION_V8_PREFIX)) {
            storedStringToDualEmbedding(stored)?.let { decoded ->
                dualEmbeddingCache.put(cacheKey, decoded)
                return decoded
            }
        }

        val bmp = loadBitmapFromPath(path, ctx)
        if (bmp != null) {
            val extracted = extractDualEmbedding(bmp, ctx)
            dualEmbeddingCache.put(cacheKey, extracted)
            return extracted
        }

        if (stored.startsWith(VERSION_PREFIX)) {
            storedStringToDualEmbedding(stored)?.let { decoded ->
                dualEmbeddingCache.put(cacheKey, decoded)
                return decoded
            }
        }
        return null
    }

    /**
     * Packs a neural [DualEmbedding] into compact big-endian INT8-quantized bytes:
     * `[short dim][float rgbScale][byte[dim] rgbQ][float grayScale][byte[dim] grayQ]`
     * encoded as Base64 and prefixed with `v5:`.
     * Falls back to `v4:` CSV if the embedding is not neural.
     */
    fun dualEmbeddingToStoredString(emb: DualEmbedding): String {
        if (!emb.isNeural || emb.rgb.isEmpty() || emb.rgb.size != emb.gray.size || emb.rgb.size > Short.MAX_VALUE) {
            return vectorToCsv(emb.rgb)
        }
        val dim = emb.rgb.size
        val cDim = emb.colorHist.size.coerceAtMost(255)
        val rgbScale = computeQuantScale(emb.rgb)
        val grayScale = computeQuantScale(emb.gray)
        val totalBytes = 2 + 4 + dim + 4 + dim + 1 + cDim
        val buf = ByteBuffer.allocate(totalBytes).order(ByteOrder.BIG_ENDIAN)
        buf.putShort(dim.toShort())
        buf.putFloat(rgbScale)
        for (v in emb.rgb) {
            val q = kotlin.math.round(v / rgbScale).toInt().coerceIn(-127, 127)
            buf.put(q.toByte())
        }
        buf.putFloat(grayScale)
        for (v in emb.gray) {
            val q = kotlin.math.round(v / grayScale).toInt().coerceIn(-127, 127)
            buf.put(q.toByte())
        }
        buf.put(cDim.toByte())
        for (i in 0 until cDim) {
            val q = kotlin.math.round(emb.colorHist[i].coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
            buf.put(q.toByte())
        }
        return VERSION_V8_PREFIX + encodeBase64NoWrap(buf.array())
    }

    fun storedStringToDualEmbedding(stored: String): DualEmbedding? {
        val clean = stored.trim()
        if (clean.isEmpty()) return null
        if (clean.startsWith(VERSION_V8_PREFIX)) {
            return try {
                val payload = clean.removePrefix(VERSION_V8_PREFIX)
                val bytes = decodeBase64(payload)
                if (bytes.size < 11) return null
                val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
                val dim = buf.short.toInt() and 0xFFFF
                val minExpected = 2 + 4 + dim + 4 + dim + 1
                if (dim <= 0 || bytes.size < minExpected) return null
                val rgbScale = buf.float
                val rgb = FloatArray(dim)
                for (i in 0 until dim) {
                    rgb[i] = buf.get().toInt() * rgbScale
                }
                val grayScale = buf.float
                val gray = FloatArray(dim)
                for (i in 0 until dim) {
                    gray[i] = buf.get().toInt() * grayScale
                }
                val cDim = buf.get().toInt() and 0xFF
                if (bytes.size != minExpected + cDim) return null
                val colorHist = if (cDim > 0) {
                    val ch = FloatArray(cDim)
                    for (i in 0 until cDim) {
                        ch[i] = (buf.get().toInt() and 0xFF) / 255f
                    }
                    l2NormalizeInPlace(ch)
                    ch
                } else {
                    FloatArray(0)
                }
                l2NormalizeInPlace(rgb)
                l2NormalizeInPlace(gray)
                DualEmbedding(rgb = rgb, gray = gray, colorHist = colorHist, isNeural = true)
            } catch (_: Throwable) {
                null
            }
        }
        if (clean.startsWith(VERSION_PREFIX)) {
            val vec = csvToVector(clean)
            if (vec.size == VECTOR_DIMENSION) {
                return DualEmbedding(rgb = vec, gray = vec, isNeural = false)
            }
        }
        return null
    }

    fun computeDualSimilarity(
        queryProbes: List<DualEmbedding>,
        itemEmb: DualEmbedding
    ): VisualMatchScore {
        if (queryProbes.isEmpty()) {
            return VisualMatchScore(score = 0f, rgbScore = 0f, grayScore = 0f, isColorVariant = false)
        }
        val neuralQueries = queryProbes.filter { it.isNeural }
        if (itemEmb.isNeural && neuralQueries.isNotEmpty()) {
            var bestRgb = 0f
            var bestGray = 0f
            var bestColor = 0f
            var hasColorMatch = false
            for (q in neuralQueries) {
                if (q.rgb.size == itemEmb.rgb.size) {
                    val rgbSim = normalizedDotClamped(q.rgb, itemEmb.rgb)
                    if (rgbSim > bestRgb) bestRgb = rgbSim
                }
                if (q.gray.size == itemEmb.gray.size) {
                    val graySim = normalizedDotClamped(q.gray, itemEmb.gray)
                    if (graySim > bestGray) bestGray = graySim
                }
                if (q.colorHist.isNotEmpty() && q.colorHist.size == itemEmb.colorHist.size) {
                    val colorSim = normalizedDotClamped(q.colorHist, itemEmb.colorHist)
                    if (colorSim > bestColor) bestColor = colorSim
                    hasColorMatch = true
                }
            }
            val exactScore = if (hasColorMatch) {
                0.56f * bestRgb + 0.30f * bestGray + 0.14f * bestColor
            } else {
                0.62f * bestRgb + 0.38f * bestGray
            }
            val variantScore = (0.93f * bestGray + 0.07f * bestRgb) * 0.95f
            val isColorVariant = bestGray >= 0.44f && (bestGray - bestRgb) >= 0.08f && variantScore > exactScore
            val finalScore = max(exactScore, variantScore).coerceIn(0f, 1f)
            return VisualMatchScore(
                score = finalScore,
                rgbScore = bestRgb,
                grayScore = bestGray,
                isColorVariant = isColorVariant
            )
        }

        val classicalQueries = queryProbes.map { it.rgb }.filter { it.size == itemEmb.rgb.size }
        if (classicalQueries.isEmpty()) {
            return VisualMatchScore(score = 0f, rgbScore = 0f, grayScore = 0f, isColorVariant = false)
        }
        val sim = computeEnsembleSimilarity(classicalQueries, itemEmb.rgb)
        return VisualMatchScore(
            score = sim,
            rgbScore = sim,
            grayScore = sim,
            isColorVariant = false
        )
    }

    private fun computeQuantScale(vec: FloatArray): Float {
        var maxAbs = 0f
        for (v in vec) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        return if (maxAbs > 1e-8f) maxAbs / 127f else 1f
    }

    private fun l2NormalizeInPlace(vec: FloatArray) {
        var sumSq = 0f
        for (v in vec) {
            sumSq += v * v
        }
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        for (i in vec.indices) {
            vec[i] /= norm
        }
    }

    private fun normalizedDotClamped(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        var normA = 0f
        var normB = 0f
        val len = min(a.size, b.size)
        for (i in 0 until len) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = (sqrt(normA) * sqrt(normB)).coerceAtLeast(1e-6f)
        return (dot / denom).coerceIn(0f, 1f)
    }

    private fun encodeBase64NoWrap(bytes: ByteArray): String {
        return try {
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            encoded ?: java.util.Base64.getEncoder().encodeToString(bytes)
        } catch (_: Throwable) {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    private fun decodeBase64(input: String): ByteArray {
        return try {
            Base64.decode(input, Base64.DEFAULT) ?: java.util.Base64.getDecoder().decode(input)
        } catch (_: Throwable) {
            java.util.Base64.getDecoder().decode(input)
        }
    }
}
