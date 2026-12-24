package com.example.mesh

import android.content.Context
import com.example.data.BarcodeItem
import com.example.util.AppLog
import com.example.util.VisualFeatureExtractor
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Packs and unpacks Unified Sync V2 archives over `Payload.Type.FILE`:
 * - `manifest.json` is compressed with `ZipEntry.DEFLATED`
 * - `.jpg` photos are stored verbatim with `ZipEntry.STORED` (zero CPU wasted re-compressing JPEGs)
 * - Every photo carries a SHA-256 hash verified on unpack before promoting to a review offer
 * - Zip-Slip canonical path guard prevents unsafe entry paths
 */
object UnifiedSyncArchiveCodec {
    private const val TAG = "UnifiedSyncArchiveCodec"

    const val SYNC_PROTOCOL_VERSION = 2
    const val SYNC_OUTBOUND_DIR = "sync_outbound"
    const val SYNC_STAGING_DIR = "sync_staging"

    const val ARCHIVE_TYPE_REQ = "UNIFIED_SYNC_REQ_FILE"
    const val ARCHIVE_TYPE_DIFF_RESP = "UNIFIED_SYNC_DIFF_RESP_FILE"
    const val ARCHIVE_TYPE_BUNDLE = "UNIFIED_SYNC_BUNDLE_V2"

    private const val MANIFEST_ENTRY_NAME = "manifest.json"
    private const val MIN_CONTROL_USABLE_BYTES = 5L * 1024L * 1024L
    private const val MIN_BUNDLE_HEADROOM_BYTES = 10L * 1024L * 1024L
    private const val ESTIMATED_MANIFEST_OVERHEAD_BYTES = 1024L

    data class SyncBundleItemSource(
        val item: BarcodeItem,
        val includePhoto: Boolean,
        val sourceImageFile: File?,
        val photoSha256: String?
    )

    sealed class UnpackedSyncArchive {
        data class ControlJson(val json: JSONObject) : UnpackedSyncArchive()
        data class SyncBundle(
            val sessionId: String,
            val senderDeviceName: String,
            val fieldSelection: UnifiedSyncFieldSelection,
            val items: List<CatalogSyncItemPayload>,
            val categories: List<CatalogSyncCategoryPayload>,
            val keywordGroups: List<CatalogSyncKeywordGroupPayload>,
            val stagingDirPath: String
        ) : UnpackedSyncArchive()
        data class Invalid(val reason: String, val sessionId: String? = null) : UnpackedSyncArchive()
    }

    fun packControlJsonToZipFile(
        context: Context,
        prefix: String,
        sessionId: String,
        json: JSONObject
    ): File? {
        return try {
            if (context.cacheDir.usableSpace < MIN_CONTROL_USABLE_BYTES) {
                AppLog.w(TAG, "Insufficient cache space to pack control JSON archive ($prefix)")
                return null
            }
            val outboundDir = File(context.cacheDir, SYNC_OUTBOUND_DIR).apply { mkdirs() }
            val safeSession = sessionId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
            val outFile = File(outboundDir, "${prefix}_${safeSession}_${System.nanoTime()}.zip")
            val manifestBytes = json.toString().toByteArray(Charsets.UTF_8)

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                val entry = ZipEntry(MANIFEST_ENTRY_NAME).apply {
                    method = ZipEntry.DEFLATED
                }
                zos.putNextEntry(entry)
                zos.write(manifestBytes)
                zos.closeEntry()
                zos.flush()
            }
            outFile
        } catch (t: Throwable) {
            AppLog.e(TAG, "Failed packing control JSON archive ($prefix)", t)
            null
        }
    }

    fun packSyncBundleToZipFile(
        context: Context,
        sessionId: String,
        senderDeviceName: String,
        fieldSelection: UnifiedSyncFieldSelection,
        items: List<SyncBundleItemSource>,
        categories: List<CatalogSyncCategoryPayload>,
        keywordGroups: List<CatalogSyncKeywordGroupPayload>
    ): File? {
        var outFile: File? = null
        return try {
            var estimatedBytes = ESTIMATED_MANIFEST_OVERHEAD_BYTES + (items.size * 512L)
            for (src in items) {
                if (src.includePhoto && src.sourceImageFile != null && src.sourceImageFile.exists()) {
                    estimatedBytes += src.sourceImageFile.length()
                }
            }
            val requiredSpace = (estimatedBytes * 2L) + MIN_BUNDLE_HEADROOM_BYTES
            if (context.cacheDir.usableSpace < requiredSpace) {
                AppLog.w(TAG, "Insufficient cache space for sync bundle (need=$requiredSpace, free=${context.cacheDir.usableSpace})")
                return null
            }

            val outboundDir = File(context.cacheDir, SYNC_OUTBOUND_DIR).apply { mkdirs() }
            val safeSession = sessionId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
            outFile = File(outboundDir, "bundle_${safeSession}_${System.nanoTime()}.zip")

            val itemsArr = JSONArray()
            data class PhotoEntryToWrite(val entryName: String, val file: File)
            val photosToWrite = ArrayList<PhotoEntryToWrite>()

            items.forEachIndexed { index, src ->
                val item = src.item
                val cleanBarcode = item.barcode.trim()
                val resolvedName = if (fieldSelection.syncNames && item.name.isNotBlank() && item.name.trim() != cleanBarcode) {
                    item.name.trim()
                } else {
                    cleanBarcode
                }
                val resolvedPrice = if (fieldSelection.syncPrices) item.price.trim() else ""
                val resolvedCategory = if (fieldSelection.syncCategories) item.category.trim() else ""
                val resolvedNotes = if (fieldSelection.syncNotes) item.notes.trim() else ""

                val itemObj = JSONObject().apply {
                    put("barcode", cleanBarcode)
                    put("name", resolvedName)
                    put("category", resolvedCategory)
                    put("price", resolvedPrice)
                    put("notes", resolvedNotes)
                    put("createdAt", item.createdAt)
                    if (src.includePhoto && src.sourceImageFile != null && src.sourceImageFile.exists() && src.sourceImageFile.length() > 0L) {
                        val photoEntry = "photos/$index.jpg"
                        val sha = src.photoSha256?.takeIf { it.isNotBlank() }
                            ?: VisualFeatureExtractor.computeImageFileSha256(src.sourceImageFile.absolutePath, context)
                        put("photoEntry", photoEntry)
                        if (sha.isNotEmpty()) {
                            put("photoSha256", sha)
                        }
                        if (item.featureVectorCsv.isNotBlank()) {
                            put("featureVectorCsv", item.featureVectorCsv)
                        }
                        photosToWrite.add(PhotoEntryToWrite(photoEntry, src.sourceImageFile))
                    }
                }
                itemsArr.put(itemObj)
            }

            val catsArr = JSONArray()
            categories.forEach { catsArr.put(it.toJson()) }

            val kwArr = JSONArray()
            keywordGroups.forEach { kwArr.put(it.toJson()) }

            val manifestJson = JSONObject().apply {
                put("archiveType", ARCHIVE_TYPE_BUNDLE)
                put("protocolVersion", SYNC_PROTOCOL_VERSION)
                put("sessionId", sessionId)
                put("senderDeviceName", senderDeviceName)
                put("fieldSelection", fieldSelection.toJson())
                put("expectedItemCount", itemsArr.length())
                put("expectedPhotoCount", photosToWrite.size)
                put("items", itemsArr)
                put("categories", catsArr)
                put("keywordGroups", kwArr)
            }
            val manifestBytes = manifestJson.toString().toByteArray(Charsets.UTF_8)

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                // 1. Deflate manifest.json (text compresses heavily)
                val manifestEntry = ZipEntry(MANIFEST_ENTRY_NAME).apply {
                    method = ZipEntry.DEFLATED
                }
                zos.putNextEntry(manifestEntry)
                zos.write(manifestBytes)
                zos.closeEntry()

                // 2. Store JPEGs verbatim with ZipEntry.STORED (zero CPU wasted re-compressing)
                val crc = CRC32()
                for (photo in photosToWrite) {
                    val bytes = photo.file.readBytes()
                    if (bytes.isEmpty()) continue
                    crc.reset()
                    crc.update(bytes)
                    val entry = ZipEntry(photo.entryName).apply {
                        method = ZipEntry.STORED
                        size = bytes.size.toLong()
                        compressedSize = bytes.size.toLong()
                        this.crc = crc.value
                    }
                    zos.putNextEntry(entry)
                    zos.write(bytes)
                    zos.closeEntry()
                }
                zos.flush()
            }
            outFile
        } catch (t: Throwable) {
            AppLog.e(TAG, "Failed packing sync bundle ZIP for session=$sessionId", t)
            cleanupFileQuietly(outFile)
            null
        }
    }

    fun unpackArchiveFromStream(
        context: Context,
        inputStream: InputStream
    ): UnpackedSyncArchive {
        val stagingRoot = File(context.cacheDir, SYNC_STAGING_DIR).apply { mkdirs() }
        val stagingDir = File(
            stagingRoot,
            "stage_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        )
        stagingDir.mkdirs()

        var sessionIdForError: String? = null
        return try {
            val stagingCanonicalPrefix = stagingDir.canonicalPath + File.separator
            val buffer = ByteArray(16 * 1024)
            var manifestFile: File? = null

            ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && entryName.isNotBlank()) {
                        val targetFile = File(stagingDir, entryName)
                        val targetCanonical = targetFile.canonicalPath
                        if (!targetCanonical.startsWith(stagingCanonicalPrefix)) {
                            throw SecurityException("Blocked unsafe ZIP entry path: $entryName")
                        }
                        targetFile.parentFile?.mkdirs()
                        BufferedOutputStream(FileOutputStream(targetFile)).use { out ->
                            var read = zis.read(buffer)
                            while (read >= 0) {
                                if (read > 0) {
                                    out.write(buffer, 0, read)
                                }
                                read = zis.read(buffer)
                            }
                            out.flush()
                        }
                        if (entryName == MANIFEST_ENTRY_NAME) {
                            manifestFile = targetFile
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val resolvedManifest = manifestFile
            if (resolvedManifest == null || !resolvedManifest.exists()) {
                cleanupStagingDir(stagingDir.absolutePath)
                return UnpackedSyncArchive.Invalid("Missing manifest.json in sync archive")
            }

            val manifestJson = JSONObject(resolvedManifest.readText(Charsets.UTF_8))
            sessionIdForError = manifestJson.optString("sessionId", "").takeIf { it.isNotBlank() }

            val archiveType = manifestJson.optString("archiveType", "")
            val msgType = manifestJson.optString("msgType", "")
            if (archiveType == ARCHIVE_TYPE_REQ ||
                archiveType == ARCHIVE_TYPE_DIFF_RESP ||
                msgType == "UNIFIED_SYNC_REQ" ||
                msgType == "UNIFIED_SYNC_DIFF_RESP"
            ) {
                cleanupStagingDir(stagingDir.absolutePath)
                return UnpackedSyncArchive.ControlJson(manifestJson)
            }

            if (archiveType != ARCHIVE_TYPE_BUNDLE) {
                cleanupStagingDir(stagingDir.absolutePath)
                return UnpackedSyncArchive.Invalid("Unsupported archiveType: $archiveType", sessionIdForError)
            }

            val sessionId = manifestJson.optString("sessionId", "").trim()
            if (sessionId.isEmpty()) {
                cleanupStagingDir(stagingDir.absolutePath)
                return UnpackedSyncArchive.Invalid("Bundle missing sessionId")
            }
            val senderName = manifestJson.optString("senderDeviceName", "Peer Register").ifBlank { "Peer Register" }
            val fieldSelection = UnifiedSyncFieldSelection.fromJson(manifestJson.optJSONObject("fieldSelection"))
            val itemsArr = manifestJson.optJSONArray("items") ?: JSONArray()
            val expectedItemCount = manifestJson.optInt("expectedItemCount", itemsArr.length())
            if (itemsArr.length() != expectedItemCount) {
                cleanupStagingDir(stagingDir.absolutePath)
                return UnpackedSyncArchive.Invalid(
                    "Item count mismatch (expected=$expectedItemCount, got=${itemsArr.length()})",
                    sessionId
                )
            }

            val expectedPhotoCount = manifestJson.optInt("expectedPhotoCount", -1)
            var verifiedPhotoCount = 0
            val parsedItems = ArrayList<CatalogSyncItemPayload>(itemsArr.length())

            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val barcode = obj.optString("barcode", "").trim()
                if (barcode.isEmpty()) continue
                val name = obj.optString("name", "").trim().ifEmpty { barcode }
                val category = obj.optString("category", "").trim()
                val price = obj.optString("price", "").trim()
                val notes = obj.optString("notes", "").trim()
                val featureVectorCsv = obj.optString("featureVectorCsv", "").trim().takeIf { it.isNotEmpty() }
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())

                val photoEntry = obj.optString("photoEntry", "").trim()
                val expectedSha = obj.optString("photoSha256", "").trim().lowercase()
                var stagedPhotoPath: String? = null

                if (photoEntry.isNotEmpty()) {
                    val photoFile = File(stagingDir, photoEntry)
                    if (!photoFile.canonicalPath.startsWith(stagingCanonicalPrefix) ||
                        !photoFile.exists() ||
                        photoFile.length() <= 0L
                    ) {
                        cleanupStagingDir(stagingDir.absolutePath)
                        return UnpackedSyncArchive.Invalid(
                            "Missing or empty staged photo '$photoEntry' for barcode $barcode",
                            sessionId
                        )
                    }
                    if (expectedSha.isNotEmpty()) {
                        val actualSha = VisualFeatureExtractor.computeImageFileSha256(photoFile.absolutePath, context)
                        if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                            cleanupStagingDir(stagingDir.absolutePath)
                            return UnpackedSyncArchive.Invalid(
                                "Photo SHA-256 checksum mismatch for barcode $barcode",
                                sessionId
                            )
                        }
                    }
                    stagedPhotoPath = photoFile.absolutePath
                    verifiedPhotoCount++
                }

                parsedItems.add(
                    CatalogSyncItemPayload(
                        barcode = barcode,
                        name = name,
                        category = category,
                        price = price,
                        notes = notes,
                        imageBase64 = null,
                        featureVectorCsv = featureVectorCsv,
                        createdAt = createdAt,
                        stagedPhotoPath = stagedPhotoPath,
                        photoSha256 = expectedSha.takeIf { it.isNotEmpty() }
                    )
                )
            }

            if (expectedPhotoCount >= 0 && verifiedPhotoCount != expectedPhotoCount) {
                cleanupStagingDir(stagingDir.absolutePath)
                return UnpackedSyncArchive.Invalid(
                    "Photo count mismatch (expected=$expectedPhotoCount, got=$verifiedPhotoCount)",
                    sessionId
                )
            }

            val catsArr = manifestJson.optJSONArray("categories") ?: JSONArray()
            val parsedCategories = mutableListOf<CatalogSyncCategoryPayload>()
            for (i in 0 until catsArr.length()) {
                val catObj = catsArr.optJSONObject(i) ?: continue
                CatalogSyncCategoryPayload.fromJson(catObj)?.let { parsedCategories.add(it) }
            }

            val kwArr = manifestJson.optJSONArray("keywordGroups") ?: JSONArray()
            val parsedKeywords = mutableListOf<CatalogSyncKeywordGroupPayload>()
            for (i in 0 until kwArr.length()) {
                val kwObj = kwArr.optJSONObject(i) ?: continue
                CatalogSyncKeywordGroupPayload.fromJson(kwObj)?.let { parsedKeywords.add(it) }
            }

            UnpackedSyncArchive.SyncBundle(
                sessionId = sessionId,
                senderDeviceName = senderName,
                fieldSelection = fieldSelection,
                items = parsedItems,
                categories = parsedCategories,
                keywordGroups = parsedKeywords,
                stagingDirPath = stagingDir.absolutePath
            )
        } catch (t: Throwable) {
            AppLog.e(TAG, "Failed unpacking sync archive", t)
            cleanupStagingDir(stagingDir.absolutePath)
            UnpackedSyncArchive.Invalid(t.message ?: "Corrupted sync archive", sessionIdForError)
        }
    }

    fun cleanupStagingDir(dirPath: String?) {
        if (dirPath.isNullOrBlank()) return
        try {
            val dir = File(dirPath)
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        } catch (_: Throwable) {
        }
    }

    fun cleanupFileQuietly(file: File?) {
        if (file == null) return
        try {
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Throwable) {
        }
    }

    fun cleanupStaleSyncTempDirs(context: Context, maxAgeMs: Long = 3_600_000L) {
        val now = System.currentTimeMillis()
        for (dirName in listOf(SYNC_OUTBOUND_DIR, SYNC_STAGING_DIR)) {
            try {
                val root = File(context.cacheDir, dirName)
                if (!root.exists()) continue
                root.listFiles()?.forEach { child ->
                    if ((now - child.lastModified()) > maxAgeMs) {
                        if (child.isDirectory) {
                            child.deleteRecursively()
                        } else {
                            child.delete()
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }
}
