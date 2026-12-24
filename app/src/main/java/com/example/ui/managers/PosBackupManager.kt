package com.example.ui.managers

import android.content.Context
import android.net.Uri
import com.example.data.BarcodeItem
import com.example.data.BarcodeRepository
import com.example.data.CategoryEntity
import com.example.data.ScanEventEntity
import com.example.mesh.CatalogSyncKeywordGroupPayload
import com.example.util.AppLog
import com.example.util.KeywordGroup
import com.example.util.VisualFeatureExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Dedicated domain manager for JSON backup serialization, validation, parsing,
 * URI stream I/O, and keyword equivalence group persistence/merging.
 */
object PosBackupManager {

    fun isValidParsedBackup(parsed: BarcodeRepository.ParsedBackup): Boolean {
        return parsed.items.isNotEmpty() ||
            parsed.categories.isNotEmpty() ||
            parsed.keywordGroups.isNotEmpty() ||
            parsed.scanEvents.isNotEmpty()
    }

    suspend fun writeBackupToUri(context: Context, uri: Uri, jsonString: String): Boolean =
        withContext(Dispatchers.IO) {
            val outStream = context.contentResolver.openOutputStream(uri) ?: return@withContext false
            outStream.use { out ->
                out.write(jsonString.toByteArray(Charsets.UTF_8))
            }
            true
        }

    suspend fun readBackupTextFromUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
        }

    fun serializeBackupJson(
        items: List<BarcodeItem>,
        categories: List<CategoryEntity>,
        keywordGroups: List<KeywordGroup> = emptyList(),
        scanEvents: List<ScanEventEntity> = emptyList(),
        exportedByDeviceId: String = "",
        context: Context? = null
    ): String {
        val root = JSONObject()
        root.put("version", 5)
        root.put("exportedAt", System.currentTimeMillis())
        if (exportedByDeviceId.isNotBlank()) {
            root.put("exportedByDeviceId", exportedByDeviceId.trim())
        }

        val catArr = JSONArray()
        for (cat in categories) {
            val cObj = JSONObject()
            cObj.put("name", cat.name)
            cObj.put("iconKey", cat.iconKey)
            cObj.put("createdAt", cat.createdAt)
            catArr.put(cObj)
        }
        root.put("categories", catArr)

        val kwArr = JSONArray()
        for (group in keywordGroups) {
            val cleanedWords = group.words.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (cleanedWords.isEmpty()) continue
            val gObj = JSONObject()
            gObj.put("id", group.id)
            val wArr = JSONArray()
            for (word in cleanedWords) {
                wArr.put(word)
            }
            gObj.put("words", wArr)
            kwArr.put(gObj)
        }
        root.put("keywordGroups", kwArr)

        val arr = JSONArray()
        for (item in items) {
            val obj = JSONObject()
            obj.put("barcode", item.barcode.trim())
            obj.put("name", item.name)
            obj.put("category", item.category)
            obj.put("price", item.price)
            obj.put("notes", item.notes)
            val exportedBase64 = if (item.imagePath.isNotBlank()) {
                VisualFeatureExtractor.readImagePathAsBase64(item.imagePath, context)
            } else {
                ""
            }
            obj.put("imageBase64", exportedBase64)
            obj.put("featureVectorCsv", item.featureVectorCsv)
            obj.put("createdAt", item.createdAt)
            obj.put("usageCount", item.usageCount)
            obj.put("lastUsedAt", item.lastUsedAt)
            obj.put("restrictSavingAndScreenshots", item.restrictSavingAndScreenshots)
            arr.put(obj)
        }
        root.put("items", arr)

        val scanEventsArr = JSONArray()
        for (ev in scanEvents) {
            val cleanOrigin = ev.originDeviceId.trim()
            if (cleanOrigin.isEmpty() || ev.localSeq <= 0L) continue
            val eObj = JSONObject()
            eObj.put("originDeviceId", cleanOrigin)
            eObj.put("localSeq", ev.localSeq)
            eObj.put("barcode", ev.barcode.trim())
            eObj.put("itemName", ev.itemName)
            eObj.put("category", ev.category)
            eObj.put("hasBarcode", ev.hasBarcode)
            eObj.put("dateStr", ev.dateStr)
            eObj.put("timestamp", ev.timestamp)
            scanEventsArr.put(eObj)
        }
        root.put("scanEvents", scanEventsArr)

        return root.toString(2)
    }

    fun parseBackupJson(
        jsonString: String,
        context: Context? = null
    ): BarcodeRepository.ParsedBackup {
        val parsedItems = mutableListOf<BarcodeItem>()
        val parsedCategories = mutableListOf<CategoryEntity>()
        val parsedKeywordGroups = mutableListOf<KeywordGroup>()
        val parsedScanEvents = mutableListOf<ScanEventEntity>()
        var exportedByDeviceId = ""
        val trimmed = jsonString.trim()
        if (trimmed.isEmpty()) {
            return BarcodeRepository.ParsedBackup(emptyList(), emptyList(), emptyList())
        }

        val arr: JSONArray
        if (trimmed.startsWith("[")) {
            arr = JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            exportedByDeviceId = root.optString("exportedByDeviceId", "").trim()
            arr = root.optJSONArray("items") ?: JSONArray()
            val catArr = root.optJSONArray("categories")
            if (catArr != null) {
                for (i in 0 until catArr.length()) {
                    val cObj = catArr.optJSONObject(i) ?: continue
                    val cName = cObj.optString("name", "").trim()
                    if (cName.isNotEmpty()) {
                        parsedCategories.add(
                            CategoryEntity(
                                name = cName,
                                iconKey = cObj.optString("iconKey", "BASKET"),
                                createdAt = cObj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
            val kwArr = root.optJSONArray("keywordGroups")
            if (kwArr != null) {
                for (i in 0 until kwArr.length()) {
                    val gObj = kwArr.optJSONObject(i) ?: continue
                    val id = gObj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }
                    val wArr = gObj.optJSONArray("words") ?: continue
                    val words = mutableListOf<String>()
                    for (j in 0 until wArr.length()) {
                        val w = wArr.optString(j, "").trim()
                        if (w.isNotEmpty() && words.none { it.equals(w, ignoreCase = true) }) {
                            words.add(w)
                        }
                    }
                    if (words.isNotEmpty()) {
                        parsedKeywordGroups.add(KeywordGroup(id = id, words = words))
                    }
                }
            }
            val scanArr = root.optJSONArray("scanEvents")
            if (scanArr != null) {
                for (i in 0 until scanArr.length()) {
                    val eObj = scanArr.optJSONObject(i) ?: continue
                    val originId = eObj.optString("originDeviceId", "").trim()
                    val seq = eObj.optLong("localSeq", 0L)
                    val dateStr = eObj.optString("dateStr", "").trim()
                    if (originId.isEmpty() || seq <= 0L || dateStr.isEmpty()) continue
                    val barcode = eObj.optString("barcode", "").trim()
                    val hasBarcode = eObj.optBoolean("hasBarcode", barcode.isNotEmpty())
                    parsedScanEvents.add(
                        ScanEventEntity(
                            id = 0L,
                            originDeviceId = originId,
                            localSeq = seq,
                            itemId = 0L,
                            barcode = barcode,
                            itemName = eObj.optString("itemName", "").trim(),
                            category = eObj.optString("category", "").trim(),
                            hasBarcode = hasBarcode,
                            dateStr = dateStr,
                            timestamp = eObj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val barcode = obj.optString("barcode", "").trim()
            val name = obj.optString("name", "").trim()
            if (barcode.isEmpty() || name.isEmpty()) continue

            val category = obj.optString("category", "").trim()
            if (category.isNotEmpty() && parsedCategories.none { it.name.equals(category, ignoreCase = true) }) {
                parsedCategories.add(CategoryEntity(name = category, iconKey = "BASKET"))
            }

            val rawImage = obj.optString("imageBase64", "").ifBlank {
                obj.optString("imagePath", "")
            }
            var savedImagePath = ""
            var vectorCsv = obj.optString("featureVectorCsv", "")

            if (rawImage.isNotBlank()) {
                val bmp = VisualFeatureExtractor.base64ToBitmap(rawImage)
                    ?: VisualFeatureExtractor.loadBitmapFromPath(rawImage, context)
                if (bmp != null && !VisualFeatureExtractor.isLegacyGeneratedArtwork(bmp)) {
                    savedImagePath = VisualFeatureExtractor.saveBitmapToDisk(bmp, context)
                    vectorCsv = if (savedImagePath.isNotBlank()) {
                        VisualFeatureExtractor.vectorToCsv(VisualFeatureExtractor.extractFeatureVector(bmp))
                    } else {
                        ""
                    }
                }
            }

            val price = obj.optString("price", "").trim()
            val notes = obj.optString("notes", "").trim()

            parsedItems.add(
                BarcodeItem(
                    id = 0L,
                    barcode = barcode,
                    name = name,
                    category = category,
                    price = price,
                    notes = notes,
                    imagePath = savedImagePath,
                    featureVectorCsv = vectorCsv,
                    createdAt = obj.optLong("createdAt", now - i * 1000L),
                    usageCount = obj.optInt("usageCount", 0),
                    lastUsedAt = obj.optLong("lastUsedAt", 0L),
                    restrictSavingAndScreenshots = obj.optBoolean("restrictSavingAndScreenshots", false)
                )
            )
        }
        return BarcodeRepository.ParsedBackup(
            items = parsedItems,
            categories = parsedCategories,
            keywordGroups = parsedKeywordGroups,
            scanEvents = parsedScanEvents,
            exportedByDeviceId = exportedByDeviceId
        )
    }

    fun parseKeywordGroupsJson(rawJson: String?): List<KeywordGroup> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<KeywordGroup>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }
                val wordsArr = obj.optJSONArray("words") ?: continue
                val words = mutableListOf<String>()
                for (j in 0 until wordsArr.length()) {
                    val w = wordsArr.optString(j, "").trim()
                    if (w.isNotEmpty() && words.none { it.equals(w, ignoreCase = true) }) {
                        words.add(w)
                    }
                }
                if (words.isNotEmpty()) {
                    result.add(KeywordGroup(id = id, words = words))
                }
            }
            result
        } catch (e: Exception) {
            AppLog.w("PosBackupManager", "Failed parsing backup payload", e)
            emptyList()
        }
    }

    fun serializeKeywordGroupsJson(groups: List<KeywordGroup>): String {
        val arr = JSONArray()
        for (group in groups) {
            val cleanedWords = group.words.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanedWords.isEmpty()) continue
            val obj = JSONObject()
            obj.put("id", group.id)
            val wordsArr = JSONArray()
            for (word in cleanedWords) {
                wordsArr.put(word)
            }
            obj.put("words", wordsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun normalizeKeywordInputWords(rawWords: List<String>): List<String> {
        val cleaned = mutableListOf<String>()
        for (raw in rawWords) {
            val parts = raw.split(',', '،', ';', '؛', '\n')
            for (part in parts) {
                val trimmed = part.trim()
                if (trimmed.isNotEmpty() && cleaned.none { it.equals(trimmed, ignoreCase = true) }) {
                    cleaned.add(trimmed)
                }
            }
        }
        return cleaned
    }

    fun mergeKeywordGroupsOnBackupImport(
        existingGroups: List<KeywordGroup>,
        importedGroups: List<KeywordGroup>,
        overrideExisting: Boolean
    ): List<KeywordGroup> {
        if (overrideExisting) return importedGroups
        if (importedGroups.isEmpty()) return existingGroups

        val merged = existingGroups.toMutableList()
        for (importedGroup in importedGroups) {
            val matchingIdx = merged.indexOfFirst { g ->
                g.id == importedGroup.id ||
                    g.words.any { ew -> importedGroup.words.any { iw -> ew.equals(iw, ignoreCase = true) } }
            }
            if (matchingIdx >= 0) {
                val current = merged[matchingIdx]
                val mergedWords = current.words.toMutableList()
                for (w in importedGroup.words) {
                    if (mergedWords.none { it.equals(w, ignoreCase = true) }) {
                        mergedWords.add(w)
                    }
                }
                merged[matchingIdx] = current.copy(words = mergedWords)
            } else {
                merged.add(importedGroup)
            }
        }
        return merged
    }

    fun mergeIncomingSyncKeywordGroups(
        existingGroups: List<KeywordGroup>,
        incomingGroups: List<CatalogSyncKeywordGroupPayload>,
        forceOverwrite: Boolean
    ): Pair<List<KeywordGroup>, Int> {
        if (incomingGroups.isEmpty()) return existingGroups to 0
        val existing = existingGroups.toMutableList()
        var mergedKeywordsCount = 0

        for (incomingGroup in incomingGroups) {
            val cleanedIncomingWords = incomingGroup.words
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            if (cleanedIncomingWords.isEmpty()) continue

            val matchingIdx = existing.indexOfFirst { g ->
                g.id == incomingGroup.id ||
                    g.words.any { ew -> cleanedIncomingWords.any { iw -> ew.equals(iw, ignoreCase = true) } }
            }
            if (matchingIdx >= 0) {
                val current = existing[matchingIdx]
                val mergedWords = current.words.toMutableList()
                var addedAnyWord = false
                for (w in cleanedIncomingWords) {
                    if (mergedWords.none { it.equals(w, ignoreCase = true) }) {
                        mergedWords.add(w)
                        addedAnyWord = true
                    }
                }
                if (forceOverwrite) {
                    if (mergedWords != current.words) {
                        existing[matchingIdx] = current.copy(words = mergedWords)
                        mergedKeywordsCount++
                    }
                } else if (addedAnyWord) {
                    existing[matchingIdx] = current.copy(words = mergedWords)
                    mergedKeywordsCount++
                }
            } else {
                existing.add(KeywordGroup(id = incomingGroup.id, words = cleanedIncomingWords))
                mergedKeywordsCount++
            }
        }
        return existing to mergedKeywordsCount
    }
}
