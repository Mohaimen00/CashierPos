package com.example.data

import android.content.Context
import com.example.mesh.CatalogSyncCategoryPayload
import com.example.mesh.UnifiedSyncAppliedItemChange
import com.example.mesh.UnifiedSyncFieldSelection
import com.example.ui.managers.PosBackupManager
import com.example.util.KeywordGroup
import com.example.util.AppLog
import com.example.util.VisualFeatureExtractor
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

data class RecentlyDeletedItem(
    val entryId: String = UUID.randomUUID().toString(),
    val originalId: Long = 0L,
    val barcode: String,
    val name: String,
    val price: String = "",
    val notes: String = "",
    val category: String = "",
    val imagePath: String = "",
    val featureVectorCsv: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L,
    val restrictSavingAndScreenshots: Boolean = false,
    val deletedAtTimestampMs: Long = System.currentTimeMillis()
) {
    fun remainingTimeBeforePurgeMs(nowMs: Long = System.currentTimeMillis()): Long {
        val elapsed = (nowMs - deletedAtTimestampMs).coerceAtLeast(0L)
        return (BarcodeRepository.RECENTLY_DELETED_RETENTION_MS - elapsed).coerceAtLeast(0L)
    }

    fun toBarcodeItem(): BarcodeItem = BarcodeItem(
        id = 0L,
        barcode = barcode.trim(),
        name = name.trim(),
        category = category.trim(),
        price = price.trim(),
        notes = notes.trim(),
        imagePath = imagePath.trim(),
        featureVectorCsv = featureVectorCsv.trim(),
        createdAt = createdAt,
        usageCount = usageCount,
        lastUsedAt = lastUsedAt,
        restrictSavingAndScreenshots = restrictSavingAndScreenshots
    )
}

class BarcodeRepository(
    private val dao: BarcodeDao,
    private val context: Context? = null
) {

    companion object {
        const val RECENTLY_DELETED_PREFS_NAME = "pos_recently_deleted_prefs"
        const val RECENTLY_DELETED_PREFS_KEY = "recently_deleted_items_v1"
        const val RECENTLY_DELETED_RETENTION_MS = 24L * 60L * 60L * 1000L
    }

    private val recentlyDeletedPrefs = context?.applicationContext?.getSharedPreferences(
        RECENTLY_DELETED_PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val unifiedSyncApplyMutex = Mutex()

    private val _recentlyDeletedItemsFlow = MutableStateFlow<List<RecentlyDeletedItem>>(
        loadRecentlyDeletedFromPrefs()
    )
    val recentlyDeletedItems: StateFlow<List<RecentlyDeletedItem>> = _recentlyDeletedItemsFlow.asStateFlow()

    init {
        if (context != null) {
            VisualFeatureExtractor.initialize(context)
        }
    }

    val allItems: Flow<List<BarcodeItem>> = dao.getAllItems()
    val allCategories: Flow<List<CategoryEntity>> = dao.getAllCategories()

    private fun BarcodeItem.withNormalizedBarcode(): BarcodeItem =
        if (barcode == barcode.trim()) this else copy(barcode = barcode.trim())

    private fun loadRecentlyDeletedFromPrefs(): List<RecentlyDeletedItem> {
        val raw = recentlyDeletedPrefs?.getString(RECENTLY_DELETED_PREFS_KEY, null)?.trim()
            ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<RecentlyDeletedItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val barcode = obj.optString("barcode", "").trim()
                val name = obj.optString("name", "").trim()
                if (barcode.isEmpty() && name.isEmpty()) continue
                list.add(
                    RecentlyDeletedItem(
                        entryId = obj.optString("entryId", UUID.randomUUID().toString()),
                        originalId = obj.optLong("originalId", 0L),
                        barcode = barcode,
                        name = name,
                        price = obj.optString("price", ""),
                        notes = obj.optString("notes", ""),
                        category = obj.optString("category", ""),
                        imagePath = obj.optString("imagePath", ""),
                        featureVectorCsv = obj.optString("featureVectorCsv", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        usageCount = obj.optInt("usageCount", 0),
                        lastUsedAt = obj.optLong("lastUsedAt", 0L),
                        restrictSavingAndScreenshots = obj.optBoolean("restrictSavingAndScreenshots", false),
                        deletedAtTimestampMs = obj.optLong("deletedAtTimestampMs", System.currentTimeMillis())
                    )
                )
            }
            list.sortedByDescending { it.deletedAtTimestampMs }
        } catch (e: Exception) {
            AppLog.w("BarcodeRepository", "Failed reading recently deleted items from prefs", e)
            emptyList()
        }
    }

    private fun saveRecentlyDeletedToPrefs(items: List<RecentlyDeletedItem>) {
        val sorted = items.sortedByDescending { it.deletedAtTimestampMs }
        _recentlyDeletedItemsFlow.value = sorted
        val prefs = recentlyDeletedPrefs ?: return
        try {
            val arr = JSONArray()
            for (item in sorted) {
                val obj = JSONObject().apply {
                    put("entryId", item.entryId)
                    put("originalId", item.originalId)
                    put("barcode", item.barcode)
                    put("name", item.name)
                    put("price", item.price)
                    put("notes", item.notes)
                    put("category", item.category)
                    put("imagePath", item.imagePath)
                    put("featureVectorCsv", item.featureVectorCsv)
                    put("createdAt", item.createdAt)
                    put("usageCount", item.usageCount)
                    put("lastUsedAt", item.lastUsedAt)
                    put("restrictSavingAndScreenshots", item.restrictSavingAndScreenshots)
                    put("deletedAtTimestampMs", item.deletedAtTimestampMs)
                }
                arr.put(obj)
            }
            prefs.edit().putString(RECENTLY_DELETED_PREFS_KEY, arr.toString()).apply()
        } catch (e: Exception) {
            AppLog.w("BarcodeRepository", "Failed saving recently deleted items to prefs", e)
        }
    }

    private suspend fun deleteUnreferencedImageFiles(candidatePaths: Collection<String>) {
        val cleanCandidates = candidatePaths.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanCandidates.isEmpty()) return
        val activeDbPaths = cleanCandidates
            .chunked(500)
            .flatMap { chunk -> dao.getReferencedImagePaths(chunk) }
            .map { it.trim() }
            .toSet()
        val recycleBinPaths = _recentlyDeletedItemsFlow.value
            .mapNotNull { it.imagePath.trim().takeIf { p -> p.isNotEmpty() } }
            .toSet()
        for (path in cleanCandidates) {
            if (path !in activeDbPaths && path !in recycleBinPaths) {
                VisualFeatureExtractor.deleteImageFile(path, context)
            }
        }
    }

    suspend fun purgeExpiredRecentlyDeletedItems(nowMs: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) {
            val current = _recentlyDeletedItemsFlow.value
            if (current.isEmpty()) return@withContext 0
            val expired = current.filter { (nowMs - it.deletedAtTimestampMs) > RECENTLY_DELETED_RETENTION_MS }
            if (expired.isEmpty()) return@withContext 0
            val remaining = current.filterNot { (nowMs - it.deletedAtTimestampMs) > RECENTLY_DELETED_RETENTION_MS }
            saveRecentlyDeletedToPrefs(remaining)
            val expiredImagePaths = expired.mapNotNull { it.imagePath.trim().takeIf { p -> p.isNotEmpty() } }
            if (expiredImagePaths.isNotEmpty()) {
                deleteUnreferencedImageFiles(expiredImagePaths)
            }
            expired.size
        }

    suspend fun insertItem(item: BarcodeItem): Long = withContext(Dispatchers.IO) {
        val normalized = item.withNormalizedBarcode()
        val cleanBarcode = normalized.barcode
        val itemToInsert = if (cleanBarcode.isNotEmpty()) {
            val priorScans = dao.getScanEventCountForBarcode(cleanBarcode)
            if (priorScans > 0) {
                val priorLatest = dao.getLatestScanTimestampForBarcode(cleanBarcode)
                normalized.copy(
                    usageCount = if (normalized.usageCount > 0) normalized.usageCount else priorScans,
                    lastUsedAt = maxOf(normalized.lastUsedAt, priorLatest)
                )
            } else {
                normalized
            }
        } else {
            normalized
        }
        val insertedId = dao.insertItem(itemToInsert)
        if (insertedId > 0L && cleanBarcode.isNotEmpty()) {
            dao.linkUncatalogedScanEventsToItem(
                barcode = cleanBarcode,
                itemId = insertedId,
                itemName = itemToInsert.name.trim(),
                category = itemToInsert.category.trim()
            )
        }
        insertedId
    }

    suspend fun insertAllItems(items: List<BarcodeItem>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) {
            for (raw in items) {
                insertItem(raw)
            }
        }
    }

    suspend fun getItemByBarcode(barcode: String): BarcodeItem? = withContext(Dispatchers.IO) {
        val clean = barcode.trim()
        if (clean.isEmpty()) null else dao.getItemByBarcode(clean)
    }

    suspend fun getItemById(id: Long): BarcodeItem? = withContext(Dispatchers.IO) {
        dao.getItemById(id)
    }

    suspend fun updateItem(item: BarcodeItem) = withContext(Dispatchers.IO) {
        val normalized = item.withNormalizedBarcode()
        val previous = dao.getItemById(normalized.id)
        dao.updateItem(normalized)
        val oldPath = previous?.imagePath?.trim().orEmpty()
        if (oldPath.isNotEmpty() && oldPath != normalized.imagePath.trim()) {
            deleteUnreferencedImageFiles(listOf(oldPath))
        }
    }

    suspend fun updateItemWithAnalyticsSync(
        previousItem: BarcodeItem?,
        updatedItem: BarcodeItem
    ): BarcodeItem = withContext(Dispatchers.IO) {
        val currentInDb = dao.getItemById(updatedItem.id)
        val effectiveOldItem = currentInDb ?: previousItem
        val resolvedUsageCount = maxOf(
            updatedItem.usageCount,
            currentInDb?.usageCount ?: 0,
            previousItem?.usageCount ?: 0
        )
        val resolvedLastUsedAt = maxOf(
            updatedItem.lastUsedAt,
            currentInDb?.lastUsedAt ?: 0L,
            previousItem?.lastUsedAt ?: 0L
        )
        val finalEntity = updatedItem.withNormalizedBarcode().copy(
            usageCount = resolvedUsageCount,
            lastUsedAt = resolvedLastUsedAt
        )
        dao.updateItem(finalEntity)

        val oldPaths = listOfNotNull(
            currentInDb?.imagePath?.trim(),
            previousItem?.imagePath?.trim()
        ).filter { it.isNotEmpty() && it != finalEntity.imagePath.trim() }
        if (oldPaths.isNotEmpty()) {
            deleteUnreferencedImageFiles(oldPaths)
        }

        val oldBarcode = effectiveOldItem?.barcode?.trim().orEmpty()
        val oldName = effectiveOldItem?.name?.trim().orEmpty()
        val newBarcode = finalEntity.barcode.trim()
        val newName = finalEntity.name.trim()

        if (oldBarcode.isNotEmpty() && newBarcode.isNotEmpty()) {
            if (!oldBarcode.equals(newBarcode, ignoreCase = false)) {
                val otherStillHasOldBarcode = dao.countOtherItemsWithBarcode(oldBarcode, finalEntity.id) > 0
                if (!otherStillHasOldBarcode) {
                    if (newName.isNotEmpty()) {
                        dao.migrateScanEventsBarcodeAndName(oldBarcode, newBarcode, newName)
                    } else {
                        dao.migrateScanEventsBarcode(oldBarcode, newBarcode)
                    }
                }
            } else if (newName.isNotEmpty() && !oldName.equals(newName, ignoreCase = false)) {
                dao.updateScanEventsItemName(newBarcode, newName)
            }
        }
        finalEntity
    }

    suspend fun incrementUsage(id: Long) = withContext(Dispatchers.IO) {
        dao.incrementUsage(id, System.currentTimeMillis())
    }

    private fun stageItemsIntoRecentlyDeleted(
        itemsToStage: List<BarcodeItem>,
        deletedAtMs: Long = System.currentTimeMillis()
    ): List<String> {
        if (itemsToStage.isEmpty()) return emptyList()
        val incomingBarcodes = itemsToStage.map { it.barcode.trim() }.toSet()
        val existing = _recentlyDeletedItemsFlow.value
        val replacedOldPaths = existing
            .filter { it.barcode.trim() in incomingBarcodes }
            .mapNotNull { it.imagePath.trim().takeIf { p -> p.isNotEmpty() } }
        val keptExisting = existing.filterNot { it.barcode.trim() in incomingBarcodes }
        val newEntries = itemsToStage.map { item ->
            RecentlyDeletedItem(
                entryId = UUID.randomUUID().toString(),
                originalId = item.id,
                barcode = item.barcode.trim(),
                name = item.name.trim(),
                price = item.price.trim(),
                notes = item.notes.trim(),
                category = item.category.trim(),
                imagePath = item.imagePath.trim(),
                featureVectorCsv = item.featureVectorCsv.trim(),
                createdAt = item.createdAt,
                usageCount = item.usageCount,
                lastUsedAt = item.lastUsedAt,
                restrictSavingAndScreenshots = item.restrictSavingAndScreenshots,
                deletedAtTimestampMs = deletedAtMs
            )
        }
        saveRecentlyDeletedToPrefs(newEntries + keptExisting)
        return replacedOldPaths
    }

    suspend fun softDeleteItem(
        item: BarcodeItem,
        deletedAtMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val current = dao.getItemById(item.id) ?: item
        val replacedPaths = stageItemsIntoRecentlyDeleted(listOf(current), deletedAtMs)
        dao.deleteById(current.id)
        if (replacedPaths.isNotEmpty()) {
            deleteUnreferencedImageFiles(replacedPaths)
        }
    }

    suspend fun softDeleteByIds(
        ids: List<Long>,
        deletedAtMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val distinctIds = ids.distinct()
        if (distinctIds.isNotEmpty()) {
            val itemsToSoftDelete = distinctIds
                .chunked(500)
                .flatMap { chunk -> dao.getItemsByIds(chunk) }
            val replacedPaths = stageItemsIntoRecentlyDeleted(itemsToSoftDelete, deletedAtMs)
            distinctIds.chunked(500).forEach { chunk ->
                dao.deleteByIds(chunk)
            }
            if (replacedPaths.isNotEmpty()) {
                deleteUnreferencedImageFiles(replacedPaths)
            }
        }
    }

    suspend fun restoreRecentlyDeletedItem(entryId: String): BarcodeItem? = withContext(Dispatchers.IO) {
        val current = _recentlyDeletedItemsFlow.value
        val target = current.find { it.entryId == entryId } ?: return@withContext null
        val remaining = current.filterNot { it.entryId == entryId }
        saveRecentlyDeletedToPrefs(remaining)

        val cleanCategory = target.category.trim()
        if (cleanCategory.isNotEmpty()) {
            createCategory(cleanCategory, "GENERAL")
        }

        val cleanBarcode = target.barcode.trim()
        val existingInDb = if (cleanBarcode.isNotEmpty()) dao.getItemByBarcode(cleanBarcode) else null
        if (existingInDb != null) {
            val merged = existingInDb.copy(
                name = target.name.trim().ifBlank { existingInDb.name },
                price = target.price.trim().ifBlank { existingInDb.price },
                notes = target.notes.trim().ifBlank { existingInDb.notes },
                category = cleanCategory.ifBlank { existingInDb.category },
                imagePath = target.imagePath.trim().ifBlank { existingInDb.imagePath },
                featureVectorCsv = target.featureVectorCsv.trim().ifBlank { existingInDb.featureVectorCsv },
                usageCount = maxOf(existingInDb.usageCount, target.usageCount),
                lastUsedAt = maxOf(existingInDb.lastUsedAt, target.lastUsedAt),
                restrictSavingAndScreenshots = target.restrictSavingAndScreenshots
            )
            dao.updateItem(merged)
            merged
        } else {
            val restoredEntity = target.toBarcodeItem()
            val newId = insertItem(restoredEntity)
            restoredEntity.copy(id = newId)
        }
    }

    suspend fun permanentlyDeleteRecentlyDeletedItem(entryId: String): Boolean = withContext(Dispatchers.IO) {
        val current = _recentlyDeletedItemsFlow.value
        val target = current.find { it.entryId == entryId } ?: return@withContext false
        val remaining = current.filterNot { it.entryId == entryId }
        saveRecentlyDeletedToPrefs(remaining)
        if (target.imagePath.isNotBlank()) {
            deleteUnreferencedImageFiles(listOf(target.imagePath))
        }
        true
    }

    suspend fun restoreRecentlyDeletedItems(entryIds: Set<String>): Int = withContext(Dispatchers.IO) {
        if (entryIds.isEmpty()) return@withContext 0
        val current = _recentlyDeletedItemsFlow.value
        val targets = current.filter { it.entryId in entryIds }
        if (targets.isEmpty()) return@withContext 0
        val remaining = current.filterNot { it.entryId in entryIds }
        saveRecentlyDeletedToPrefs(remaining)

        var restoredCount = 0
        val seenCategories = HashSet<String>()
        for (target in targets) {
            val cleanCategory = target.category.trim()
            if (cleanCategory.isNotEmpty() && seenCategories.add(cleanCategory.lowercase())) {
                createCategory(cleanCategory, "GENERAL")
            }

            val cleanBarcode = target.barcode.trim()
            val existingInDb = if (cleanBarcode.isNotEmpty()) dao.getItemByBarcode(cleanBarcode) else null
            if (existingInDb != null) {
                val merged = existingInDb.copy(
                    name = target.name.trim().ifBlank { existingInDb.name },
                    price = target.price.trim().ifBlank { existingInDb.price },
                    notes = target.notes.trim().ifBlank { existingInDb.notes },
                    category = cleanCategory.ifBlank { existingInDb.category },
                    imagePath = target.imagePath.trim().ifBlank { existingInDb.imagePath },
                    featureVectorCsv = target.featureVectorCsv.trim().ifBlank { existingInDb.featureVectorCsv },
                    usageCount = maxOf(existingInDb.usageCount, target.usageCount),
                    lastUsedAt = maxOf(existingInDb.lastUsedAt, target.lastUsedAt),
                    restrictSavingAndScreenshots = target.restrictSavingAndScreenshots
                )
                dao.updateItem(merged)
            } else {
                insertItem(target.toBarcodeItem())
            }
            restoredCount++
        }
        restoredCount
    }

    suspend fun permanentlyDeleteRecentlyDeletedItems(entryIds: Set<String>): Int = withContext(Dispatchers.IO) {
        if (entryIds.isEmpty()) return@withContext 0
        val current = _recentlyDeletedItemsFlow.value
        val targets = current.filter { it.entryId in entryIds }
        if (targets.isEmpty()) return@withContext 0
        val remaining = current.filterNot { it.entryId in entryIds }
        saveRecentlyDeletedToPrefs(remaining)
        val imagePaths = targets.mapNotNull { it.imagePath.trim().takeIf { p -> p.isNotEmpty() } }
        if (imagePaths.isNotEmpty()) {
            deleteUnreferencedImageFiles(imagePaths)
        }
        targets.size
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        val existing = dao.getItemById(id)
        dao.deleteById(id)
        if (existing != null && existing.imagePath.isNotBlank()) {
            deleteUnreferencedImageFiles(listOf(existing.imagePath))
        }
    }

    suspend fun deleteByIds(ids: List<Long>) = withContext(Dispatchers.IO) {
        val distinctIds = ids.distinct()
        if (distinctIds.isNotEmpty()) {
            val candidatePaths = distinctIds
                .chunked(500)
                .flatMap { chunk -> dao.getItemsByIds(chunk) }
                .mapNotNull { it.imagePath.takeIf { p -> p.isNotBlank() } }
            distinctIds.chunked(500).forEach { chunk ->
                dao.deleteByIds(chunk)
            }
            deleteUnreferencedImageFiles(candidatePaths)
        }
    }

    suspend fun deleteItemByBarcode(barcode: String): Boolean = withContext(Dispatchers.IO) {
        val clean = barcode.trim()
        if (clean.isEmpty()) return@withContext false
        val matching = dao.getItemsByBarcode(clean)
        val matchingRecycleBin = _recentlyDeletedItemsFlow.value.filter { it.barcode.trim() == clean }
        if (matching.isEmpty() && matchingRecycleBin.isEmpty()) return@withContext false
        if (matchingRecycleBin.isNotEmpty()) {
            val remainingRecycle = _recentlyDeletedItemsFlow.value.filterNot { it.barcode.trim() == clean }
            saveRecentlyDeletedToPrefs(remainingRecycle)
        }
        val candidatePaths = (matching.mapNotNull { it.imagePath.takeIf { p -> p.isNotBlank() } } +
            matchingRecycleBin.mapNotNull { it.imagePath.takeIf { p -> p.isNotBlank() } }).distinct()
        if (matching.isNotEmpty()) {
            dao.deleteByBarcode(clean)
        }
        deleteUnreferencedImageFiles(candidatePaths)
        true
    }

    suspend fun overwriteBarcode(oldBarcode: String, newBarcode: String): Boolean =
        overwriteItemFields(targetBarcode = oldBarcode, newBarcode = newBarcode)

    suspend fun overwriteItemFields(
        targetBarcode: String,
        newBarcode: String? = null,
        newName: String? = null,
        newCategory: String? = null,
        newPrice: String? = null,
        newNotes: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanTarget = targetBarcode.trim()
        if (cleanTarget.isEmpty()) return@withContext false

        val cleanNewBarcode = newBarcode?.trim()?.takeIf { it.isNotEmpty() && it != cleanTarget }
        val cleanNewName = newName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanNewCategory = newCategory?.trim()
        val cleanNewPrice = newPrice?.trim()
        val cleanNewNotes = newNotes?.trim()

        val hasAnyChange = cleanNewBarcode != null ||
            cleanNewName != null ||
            cleanNewCategory != null ||
            cleanNewPrice != null ||
            cleanNewNotes != null
        if (!hasAnyChange) return@withContext false

        val oldMatches = dao.getItemsByBarcode(cleanTarget)
        if (oldMatches.isEmpty()) return@withContext false

        val resolvedCategory = if (cleanNewCategory != null) {
            if (cleanNewCategory.isEmpty()) {
                ""
            } else {
                val existingCat = dao.getCategoryByNameIgnoreCase(cleanNewCategory)
                if (existingCat != null) {
                    existingCat.name
                } else {
                    dao.insertCategory(CategoryEntity(name = cleanNewCategory, iconKey = "GENERAL"))
                    cleanNewCategory
                }
            }
        } else {
            null
        }

        if (cleanNewBarcode != null) {
            val newMatches = dao.getItemsByBarcode(cleanNewBarcode)
            val combined = newMatches + oldMatches
            val totalUsage = combined.sumOf { it.usageCount }
            val latestUsedAt = combined.maxOf { it.lastUsedAt }

            val newestComparator = compareByDescending<BarcodeItem> { it.createdAt }
                .thenByDescending { it.id }

            val keeper = if (newMatches.isNotEmpty()) {
                newMatches.sortedWith(newestComparator).first()
            } else {
                oldMatches.sortedWith(newestComparator).first()
            }

            val updatedKeeper = keeper.copy(
                barcode = cleanNewBarcode,
                name = cleanNewName ?: keeper.name,
                category = resolvedCategory ?: keeper.category,
                price = cleanNewPrice ?: keeper.price,
                notes = cleanNewNotes ?: keeper.notes,
                usageCount = totalUsage,
                lastUsedAt = latestUsedAt
            )
            dao.updateItem(updatedKeeper)

            val removedItems = combined.filter { it.id != keeper.id }
            val idsToDelete = removedItems.map { it.id }
            if (idsToDelete.isNotEmpty()) {
                val candidatePaths = removedItems.mapNotNull { it.imagePath.takeIf { p -> p.isNotBlank() } }
                idsToDelete.chunked(500).forEach { chunk ->
                    dao.deleteByIds(chunk)
                }
                deleteUnreferencedImageFiles(candidatePaths)
            }

            val resolvedName = updatedKeeper.name.trim()
            if (resolvedName.isNotEmpty()) {
                dao.migrateScanEventsBarcodeAndName(cleanTarget, cleanNewBarcode, resolvedName)
            } else {
                dao.migrateScanEventsBarcode(cleanTarget, cleanNewBarcode)
            }
            true
        } else {
            oldMatches.forEach { existing ->
                dao.updateItem(
                    existing.copy(
                        name = cleanNewName ?: existing.name,
                        category = resolvedCategory ?: existing.category,
                        price = cleanNewPrice ?: existing.price,
                        notes = cleanNewNotes ?: existing.notes
                    )
                )
            }
            if (cleanNewName != null) {
                dao.migrateScanEventsBarcodeAndName(cleanTarget, cleanTarget, cleanNewName)
            }
            true
        }
    }

    // Categories Management
    suspend fun createCategory(name: String, iconKey: String): Long = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext -1L
        val existing = dao.getCategoryByNameIgnoreCase(clean)
        if (existing != null) return@withContext existing.id
        dao.insertCategory(
            CategoryEntity(
                name = clean,
                iconKey = iconKey
            )
        )
    }

    suspend fun updateCategory(
        category: CategoryEntity,
        newName: String,
        newIconKey: String
    ) = withContext(Dispatchers.IO) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return@withContext
        val oldName = category.name
        dao.updateCategory(
            category.copy(
                name = cleanName,
                iconKey = newIconKey
            )
        )
        if (!oldName.equals(cleanName, ignoreCase = false)) {
            dao.renameCategoryOnItems(oldName, cleanName)
            dao.renameCategoryOnScanEvents(oldName, cleanName)
        }
    }

    suspend fun deleteCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.clearCategoryFromItems(category.name)
        dao.clearCategoryFromScanEvents(category.name)
        dao.deleteCategoryById(category.id)
    }

    suspend fun moveSelectedItemsToCategory(itemIds: List<Long>, categoryName: String) = withContext(Dispatchers.IO) {
        if (itemIds.isEmpty()) return@withContext
        val cleanCategory = categoryName.trim()
        if (cleanCategory.isNotEmpty()) {
            val existing = dao.getCategoryByNameIgnoreCase(cleanCategory)
            if (existing == null) {
                dao.insertCategory(CategoryEntity(name = cleanCategory, iconKey = "BASKET"))
            }
        }
        itemIds.distinct().chunked(500).forEach { chunk ->
            dao.assignCategoryToItems(chunk, cleanCategory)
        }
    }

    suspend fun cleanupLegacyGeneratedThumbnails() = withContext(Dispatchers.IO) {
        val itemsWithImages = dao.getItemsWithImages()
        val removedPaths = mutableListOf<String>()
        for (item in itemsWithImages) {
            if (item.imagePath.isNotBlank()) {
                val bmp = VisualFeatureExtractor.loadBitmapFromPath(item.imagePath, context)
                if (bmp == null || VisualFeatureExtractor.isLegacyGeneratedArtwork(bmp)) {
                    removedPaths.add(item.imagePath)
                    dao.updateItem(item.copy(imagePath = "", featureVectorCsv = ""))
                }
            }
        }
        if (removedPaths.isNotEmpty()) {
            deleteUnreferencedImageFiles(removedPaths)
        }
    }

    /**
     * Finds and removes duplicate barcodes using an indexed SQLite subquery,
     * keeping the newest entry and deleting older duplicate(s) while summing total usage counts.
     */
    suspend fun deleteDuplicateBarcodes(): Int = withContext(Dispatchers.IO) {
        val duplicateItems = dao.getDuplicateBarcodeItems()
        if (duplicateItems.isEmpty()) return@withContext 0

        val grouped = duplicateItems.groupBy { it.barcode.trim() }
        val idsToDelete = mutableListOf<Long>()
        val removedPaths = mutableListOf<String>()

        for ((cleanBarcode, group) in grouped) {
            if (cleanBarcode.isEmpty() || group.size <= 1) continue
            val sorted = group.sortedWith(
                compareByDescending<BarcodeItem> { it.createdAt }
                    .thenByDescending { it.id }
            )
            val keeper = sorted.first()
            val totalUsage = group.sumOf { it.usageCount }
            if (totalUsage != keeper.usageCount || keeper.barcode != cleanBarcode) {
                dao.updateItem(keeper.copy(barcode = cleanBarcode, usageCount = totalUsage))
            }
            for (dup in sorted.drop(1)) {
                idsToDelete.add(dup.id)
                if (dup.imagePath.isNotBlank()) {
                    removedPaths.add(dup.imagePath)
                }
            }
        }

        if (idsToDelete.isNotEmpty()) {
            idsToDelete.chunked(500).forEach { chunk ->
                dao.deleteByIds(chunk)
            }
            deleteUnreferencedImageFiles(removedPaths)
        }
        idsToDelete.size
    }

    /**
     * Exports all saved barcode items, categories, keyword groups, and scan statistics to a JSON string
     * for saving as a backup file on the phone. Delegates JSON serialization and image encoding to [PosBackupManager].
     */
    suspend fun exportBackupJson(
        keywordGroups: List<KeywordGroup> = emptyList(),
        exportedByDeviceId: String = ""
    ): String = withContext(Dispatchers.IO) {
        val items = dao.getAllItemsList()
        val categories = dao.getAllCategoriesList()
        val scanEvents = dao.getAllScanEventsList()
        PosBackupManager.serializeBackupJson(
            items = items,
            categories = categories,
            keywordGroups = keywordGroups,
            scanEvents = scanEvents,
            exportedByDeviceId = exportedByDeviceId,
            context = context
        )
    }

    data class ParsedBackup(
        val items: List<BarcodeItem>,
        val categories: List<CategoryEntity>,
        val keywordGroups: List<KeywordGroup> = emptyList(),
        val scanEvents: List<ScanEventEntity> = emptyList(),
        val exportedByDeviceId: String = ""
    )

    suspend fun parseBackupJson(jsonString: String): ParsedBackup = withContext(Dispatchers.IO) {
        PosBackupManager.parseBackupJson(jsonString = jsonString, context = context)
    }

    data class BackupApplyResult(
        val addedItemsCount: Int,
        val skippedItemsCount: Int,
        val addedCategoriesCount: Int,
        val restoredScanEventsCount: Int = 0
    )

    suspend fun applyBackup(
        backup: ParsedBackup,
        overrideExisting: Boolean,
        includeStatistics: Boolean = true
    ): BackupApplyResult = withContext(Dispatchers.IO) {
        val oldPathsBeforeOverride = if (overrideExisting) {
            dao.getAllImagePaths()
        } else {
            emptyList()
        }
        if (overrideExisting) {
            dao.deleteAll()
            dao.deleteAllCategories()
        }

        // Restore deduplicated scan statistics when requested (UNIQUE index on originDeviceId + localSeq prevents duplicates)
        var restoredScanEventsCount = 0
        if (includeStatistics && backup.scanEvents.isNotEmpty()) {
            if (overrideExisting) {
                dao.deleteAllScanEvents()
            }
            for (chunk in backup.scanEvents.chunked(500)) {
                val insertedIds = dao.insertScanEvents(chunk)
                restoredScanEventsCount += insertedIds.count { it > 0L }
            }
        }

        val existingCats = dao.getAllCategoriesList().map { it.name.trim().lowercase() }.toMutableSet()
        val newCats = mutableListOf<CategoryEntity>()
        for (cat in backup.categories) {
            val cleanName = cat.name.trim()
            val lower = cleanName.lowercase()
            if (cleanName.isNotEmpty() && existingCats.add(lower)) {
                newCats.add(cat.copy(id = 0L, name = cleanName))
            }
        }
        if (newCats.isNotEmpty()) {
            dao.insertAllCategories(newCats)
        }

        if (overrideExisting) {
            val cleanItems = backup.items.map { it.copy(id = 0L, barcode = it.barcode.trim()) }
            for (item in cleanItems) {
                val cleanBarcode = item.barcode
                val priorScans = if (cleanBarcode.isNotEmpty()) dao.getScanEventCountForBarcode(cleanBarcode) else 0
                val priorLatest = if (priorScans > 0) dao.getLatestScanTimestampForBarcode(cleanBarcode) else 0L
                val reconciled = item.copy(
                    usageCount = when {
                        priorScans > 0 -> priorScans
                        includeStatistics -> item.usageCount
                        else -> 0
                    },
                    lastUsedAt = when {
                        includeStatistics -> maxOf(item.lastUsedAt, priorLatest)
                        else -> priorLatest
                    }
                )
                val newId = dao.insertItem(reconciled)
                if (newId > 0L && cleanBarcode.isNotEmpty() && priorScans > 0) {
                    dao.linkUncatalogedScanEventsToItem(
                        barcode = cleanBarcode,
                        itemId = newId,
                        itemName = reconciled.name.trim(),
                        category = reconciled.category.trim()
                    )
                }
            }
            if (oldPathsBeforeOverride.isNotEmpty()) {
                deleteUnreferencedImageFiles(oldPathsBeforeOverride)
            }
            BackupApplyResult(
                addedItemsCount = cleanItems.size,
                skippedItemsCount = 0,
                addedCategoriesCount = newCats.size,
                restoredScanEventsCount = restoredScanEventsCount
            )
        } else {
            val candidateBarcodes = backup.items
                .map { it.barcode.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val existingBarcodes = if (candidateBarcodes.isNotEmpty()) {
                candidateBarcodes
                    .chunked(500)
                    .flatMap { chunk -> dao.getExistingBarcodesIn(chunk) }
                    .map { it.trim() }
                    .toHashSet()
            } else {
                emptySet()
            }
            val seenNewBarcodes = HashSet<String>()
            val itemsToInsert = mutableListOf<BarcodeItem>()
            val skippedPaths = mutableListOf<String>()
            var skippedCount = 0

            for (item in backup.items) {
                val cleanBarcode = item.barcode.trim()
                if (cleanBarcode.isNotEmpty() &&
                    (existingBarcodes.contains(cleanBarcode) || !seenNewBarcodes.add(cleanBarcode))
                ) {
                    skippedCount++
                    if (item.imagePath.isNotBlank()) {
                        skippedPaths.add(item.imagePath)
                    }
                } else {
                    val priorScans = if (cleanBarcode.isNotEmpty()) dao.getScanEventCountForBarcode(cleanBarcode) else 0
                    val priorLatest = if (priorScans > 0) dao.getLatestScanTimestampForBarcode(cleanBarcode) else 0L
                    itemsToInsert.add(
                        item.copy(
                            id = 0L,
                            barcode = cleanBarcode,
                            usageCount = when {
                                priorScans > 0 -> priorScans
                                includeStatistics -> item.usageCount
                                else -> 0
                            },
                            lastUsedAt = when {
                                includeStatistics -> maxOf(item.lastUsedAt, priorLatest)
                                else -> priorLatest
                            }
                        )
                    )
                }
            }

            for (item in itemsToInsert) {
                val newId = dao.insertItem(item)
                if (newId > 0L && item.barcode.isNotEmpty() && item.usageCount > 0) {
                    dao.linkUncatalogedScanEventsToItem(
                        barcode = item.barcode,
                        itemId = newId,
                        itemName = item.name.trim(),
                        category = item.category.trim()
                    )
                }
            }

            // If statistics were merged into an existing catalog, refresh usage counts on existing items too
            if (restoredScanEventsCount > 0 && existingBarcodes.isNotEmpty()) {
                val existingItems = existingBarcodes.toList()
                    .chunked(500)
                    .flatMap { chunk -> dao.getItemsByBarcodes(chunk) }
                for (existingItem in existingItems) {
                    val cleanBarcode = existingItem.barcode.trim()
                    if (cleanBarcode.isEmpty()) continue
                    val totalScans = dao.getScanEventCountForBarcode(cleanBarcode)
                    val latestTs = if (totalScans > 0) dao.getLatestScanTimestampForBarcode(cleanBarcode) else existingItem.lastUsedAt
                    if (totalScans > existingItem.usageCount || latestTs > existingItem.lastUsedAt) {
                        dao.updateItem(
                            existingItem.copy(
                                usageCount = maxOf(existingItem.usageCount, totalScans),
                                lastUsedAt = maxOf(existingItem.lastUsedAt, latestTs)
                            )
                        )
                    }
                    if (totalScans > 0) {
                        dao.linkUncatalogedScanEventsToItem(
                            barcode = cleanBarcode,
                            itemId = existingItem.id,
                            itemName = existingItem.name.trim(),
                            category = existingItem.category.trim()
                        )
                    }
                }
            }

            if (skippedPaths.isNotEmpty()) {
                deleteUnreferencedImageFiles(skippedPaths)
            }

            BackupApplyResult(
                addedItemsCount = itemsToInsert.size,
                skippedItemsCount = skippedCount,
                addedCategoriesCount = newCats.size,
                restoredScanEventsCount = restoredScanEventsCount
            )
        }
    }

    data class UnifiedSyncApplyResult(
        val addedItemsCount: Int,
        val updatedItemsCount: Int,
        val appliedCategoriesCount: Int
    )

    suspend fun applyUnifiedSyncChanges(
        itemChanges: List<UnifiedSyncAppliedItemChange>,
        categories: List<CatalogSyncCategoryPayload>,
        fieldSelection: UnifiedSyncFieldSelection = UnifiedSyncFieldSelection()
    ): UnifiedSyncApplyResult = withContext(Dispatchers.IO) {
        // Phase 1: Prepare photos outside the DB mutex using O(1) verbatim file moves (zero re-compression)
        data class PreparedChange(
            val change: UnifiedSyncAppliedItemChange,
            val newImgPath: String?,
            val newVecCsv: String?
        )

        val preparedChanges = ArrayList<PreparedChange>(itemChanges.size)
        for (change in itemChanges) {
            val cleanBarcode = change.barcode.trim()
            if (cleanBarcode.isEmpty() || change.acceptedFields.isEmpty()) continue

            var newImgPath: String? = null
            var newVecCsv: String? = null
            if ("Item Photos" in change.acceptedFields) {
                val stagedPath = change.incomingStagedPhotoPath?.trim().orEmpty()
                if (stagedPath.isNotEmpty()) {
                    val savedPath = VisualFeatureExtractor.importStagedImageFileVerbatim(File(stagedPath), context)
                    if (savedPath.isNotBlank()) {
                        newImgPath = savedPath
                        // Reuse sender's precomputed featureVectorCsv directly so apply completes in <1s
                        newVecCsv = change.incomingFeatureVectorCsv?.takeIf { it.isNotBlank() }
                    }
                } else if (!change.incomingImageBase64.isNullOrBlank()) {
                    val bmp = VisualFeatureExtractor.base64ToBitmap(change.incomingImageBase64)
                    val savedPath = if (bmp != null && !VisualFeatureExtractor.isLegacyGeneratedArtwork(bmp)) {
                        VisualFeatureExtractor.saveBitmapToDisk(bmp, context)
                    } else {
                        VisualFeatureExtractor.saveBase64ToDisk(change.incomingImageBase64, context)
                    }
                    if (savedPath.isNotBlank()) {
                        newImgPath = savedPath
                        newVecCsv = change.incomingFeatureVectorCsv?.takeIf { it.isNotBlank() }
                            ?: bmp?.let { VisualFeatureExtractor.vectorToCsv(VisualFeatureExtractor.extractFeatureVector(it)) }
                    }
                }
            }
            preparedChanges.add(PreparedChange(change, newImgPath, newVecCsv))
        }

        // Phase 2: Serialize DB read-check-write inside Mutex + Room @Transaction so concurrent applies cannot create duplicates
        val replacedPaths = mutableListOf<String>()
        val result = unifiedSyncApplyMutex.withLock {
            val candidateBarcodes = preparedChanges
                .map { it.change.barcode.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val existingByBarcode = if (candidateBarcodes.isNotEmpty()) {
                candidateBarcodes
                    .chunked(500)
                    .flatMap { chunk -> dao.getItemsByBarcodes(chunk) }
                    .groupBy { it.barcode.trim() }
            } else {
                emptyMap()
            }
            val existingCatsByLower = dao.getAllCategoriesList()
                .associateBy { it.name.trim().lowercase() }
                .toMutableMap()

            var addedCount = 0
            var updatedCount = 0
            var categoriesApplied = 0

            val itemsToInsert = mutableListOf<BarcodeItem>()
            val itemsToUpdate = mutableListOf<BarcodeItem>()
            val categoriesToInsert = mutableListOf<CategoryEntity>()
            val categoriesToUpdate = mutableListOf<CategoryEntity>()
            val referencedCatNames = LinkedHashSet<String>()

            for (cat in categories) {
                val cleanName = cat.name.trim()
                if (cleanName.isEmpty()) continue
                val lower = cleanName.lowercase()
                val existingCat = existingCatsByLower[lower]
                val cleanIcon = cat.iconKey.ifBlank { "BASKET" }
                if (existingCat == null) {
                    val entity = CategoryEntity(
                        id = 0L,
                        name = cleanName,
                        iconKey = cleanIcon,
                        createdAt = cat.createdAt
                    )
                    categoriesToInsert.add(entity)
                    existingCatsByLower[lower] = entity
                    categoriesApplied++
                } else if (fieldSelection.forceCategories && !existingCat.iconKey.equals(cleanIcon, ignoreCase = true)) {
                    val updatedCat = existingCat.copy(iconKey = cleanIcon)
                    categoriesToUpdate.add(updatedCat)
                    existingCatsByLower[lower] = updatedCat
                    categoriesApplied++
                }
            }

            val seenNewBarcodes = HashSet<String>()
            for (prepared in preparedChanges) {
                val change = prepared.change
                val newImgPath = prepared.newImgPath
                val newVecCsv = prepared.newVecCsv
                val cleanBarcode = change.barcode.trim()

                val matchingLocalItems = existingByBarcode[cleanBarcode].orEmpty()
                if (matchingLocalItems.isEmpty()) {
                    if (!change.isNewBarcode) continue
                    if (!seenNewBarcodes.add(cleanBarcode)) continue

                    val resolvedName = if (
                        "Names" in change.acceptedFields &&
                        change.editedName.isNotBlank() &&
                        change.editedName.trim() != cleanBarcode
                    ) {
                        change.editedName.trim()
                    } else {
                        cleanBarcode
                    }
                    val resolvedPrice = if ("Prices" in change.acceptedFields && change.editedPrice.isNotBlank()) {
                        change.editedPrice.trim()
                    } else {
                        ""
                    }
                    val resolvedCategory = if (
                        "Categories" in change.acceptedFields &&
                        change.editedCategory.isNotBlank() &&
                        !change.editedCategory.trim().equals("GENERAL", ignoreCase = true)
                    ) {
                        change.editedCategory.trim()
                    } else {
                        ""
                    }
                    val resolvedNotes = if ("Notes" in change.acceptedFields && change.editedNotes.isNotBlank()) {
                        change.editedNotes.trim()
                    } else {
                        ""
                    }
                    if (resolvedCategory.isNotEmpty()) {
                        referencedCatNames.add(resolvedCategory)
                    }

                    val priorScans = dao.getScanEventCountForBarcode(cleanBarcode)
                    val priorLatest = if (priorScans > 0) dao.getLatestScanTimestampForBarcode(cleanBarcode) else 0L

                    itemsToInsert.add(
                        BarcodeItem(
                            id = 0L,
                            barcode = cleanBarcode,
                            name = resolvedName,
                            category = resolvedCategory,
                            price = resolvedPrice,
                            notes = resolvedNotes,
                            imagePath = newImgPath.orEmpty(),
                            featureVectorCsv = newVecCsv.orEmpty(),
                            createdAt = change.createdAt,
                            usageCount = priorScans,
                            lastUsedAt = priorLatest
                        )
                    )
                    addedCount++
                } else {
                    for (localItem in matchingLocalItems) {
                        val senderHasName = change.editedName.isNotBlank() && change.editedName.trim() != cleanBarcode
                        val localNameEmpty = localItem.name.isBlank() || localItem.name.trim() == cleanBarcode
                        val nextName = if (
                            "Names" in change.acceptedFields &&
                            senderHasName &&
                            (fieldSelection.forceNames || localNameEmpty)
                        ) {
                            change.editedName.trim()
                        } else {
                            localItem.name
                        }

                        val senderHasPrice = change.editedPrice.isNotBlank()
                        val localPriceEmpty = localItem.price.isBlank()
                        val nextPrice = if (
                            "Prices" in change.acceptedFields &&
                            senderHasPrice &&
                            (fieldSelection.forcePrices || localPriceEmpty)
                        ) {
                            change.editedPrice.trim()
                        } else {
                            localItem.price
                        }

                        val senderHasCategory = change.editedCategory.isNotBlank() &&
                            !change.editedCategory.trim().equals("GENERAL", ignoreCase = true)
                        val localCategoryEmpty = localItem.category.isBlank() ||
                            localItem.category.trim().equals("GENERAL", ignoreCase = true)
                        val nextCategory = if (
                            "Categories" in change.acceptedFields &&
                            senderHasCategory &&
                            (fieldSelection.forceCategories || localCategoryEmpty)
                        ) {
                            change.editedCategory.trim()
                        } else {
                            localItem.category
                        }

                        val senderHasNotes = change.editedNotes.isNotBlank()
                        val localNotesEmpty = localItem.notes.isBlank()
                        val nextNotes = if (
                            "Notes" in change.acceptedFields &&
                            senderHasNotes &&
                            (fieldSelection.forceNotes || localNotesEmpty)
                        ) {
                            change.editedNotes.trim()
                        } else {
                            localItem.notes
                        }

                        val localPhotoEmpty = localItem.imagePath.isBlank()
                        val shouldApplyPhoto = "Item Photos" in change.acceptedFields &&
                            newImgPath != null &&
                            (fieldSelection.forcePhotos || localPhotoEmpty)
                        val nextImg = if (shouldApplyPhoto) {
                            newImgPath.orEmpty()
                        } else {
                            localItem.imagePath
                        }
                        val nextVec = if (shouldApplyPhoto && newVecCsv != null) {
                            newVecCsv
                        } else {
                            localItem.featureVectorCsv
                        }

                        if (nextCategory.isNotEmpty() && !nextCategory.equals("GENERAL", ignoreCase = true)) {
                            referencedCatNames.add(nextCategory)
                        }

                        // Preserve local usageCount and lastUsedAt for existing items
                        val updatedEntity = localItem.copy(
                            barcode = cleanBarcode,
                            name = nextName,
                            price = nextPrice,
                            category = nextCategory,
                            notes = nextNotes,
                            imagePath = nextImg,
                            featureVectorCsv = nextVec,
                            usageCount = localItem.usageCount,
                            lastUsedAt = localItem.lastUsedAt
                        )
                        if (updatedEntity != localItem) {
                            if (localItem.imagePath.isNotBlank() && localItem.imagePath != nextImg) {
                                replacedPaths.add(localItem.imagePath)
                            }
                            itemsToUpdate.add(updatedEntity)
                            updatedCount++
                        } else if (newImgPath != null && newImgPath != localItem.imagePath) {
                            // Photo was imported verbatim on disk but not applied; clean it up later
                            replacedPaths.add(newImgPath)
                        }
                    }
                }
            }

            for (catName in referencedCatNames) {
                val lower = catName.trim().lowercase()
                if (lower.isNotEmpty() && !existingCatsByLower.containsKey(lower)) {
                    val autoCat = CategoryEntity(
                        id = 0L,
                        name = catName.trim(),
                        iconKey = "BASKET"
                    )
                    categoriesToInsert.add(autoCat)
                    existingCatsByLower[lower] = autoCat
                }
            }

            val insertedPairs = dao.applyUnifiedSyncBatch(
                categoriesToInsert = categoriesToInsert,
                categoriesToUpdate = categoriesToUpdate,
                itemsToUpdate = itemsToUpdate,
                itemsToInsert = itemsToInsert
            )
            for ((item, newId) in insertedPairs) {
                if (item.barcode.isNotEmpty() && item.usageCount > 0) {
                    dao.linkUncatalogedScanEventsToItem(
                        barcode = item.barcode,
                        itemId = newId,
                        itemName = item.name.trim(),
                        category = item.category.trim()
                    )
                }
            }

            UnifiedSyncApplyResult(
                addedItemsCount = insertedPairs.size,
                updatedItemsCount = updatedCount,
                appliedCategoriesCount = categoriesApplied
            )
        }

        if (replacedPaths.isNotEmpty()) {
            deleteUnreferencedImageFiles(replacedPaths)
        }

        result
    }

    // Analytics & Volume
    fun getTopUsedItems(limit: Int = 100): Flow<List<BarcodeItem>> = dao.getTopUsedItems(limit)

    fun getAllTopUsedItems(): Flow<List<BarcodeItem>> = dao.getAllTopUsedItems()

    fun getAllTimeTopItemsFlow(): Flow<List<BarcodeItem>> {
        return combine(
            dao.getAllItems(),
            dao.getAllTimeItemScanSummariesFlow()
        ) { allItems, summaries ->
            val localByBarcode = allItems
                .filter { it.barcode.trim().isNotEmpty() }
                .associateBy { it.barcode.trim() }
            summaries.mapNotNull { summary ->
                val cleanBarcode = summary.barcode.trim()
                if (!summary.hasBarcode || cleanBarcode.isEmpty() || summary.scanCount <= 0) {
                    null
                } else {
                    val localItem = localByBarcode[cleanBarcode]
                    localItem?.copy(usageCount = summary.scanCount) ?: BarcodeItem(
                        id = summary.itemId,
                        barcode = cleanBarcode,
                        name = summary.itemName.trim().ifEmpty { cleanBarcode },
                        category = summary.category.trim(),
                        usageCount = summary.scanCount
                    )
                }
            }.sortedWith(
                compareByDescending<BarcodeItem> { it.usageCount }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
        }
    }

    suspend fun getAllTimeTopItems(): List<BarcodeItem> = withContext(Dispatchers.IO) {
        val summaries = dao.getAllTimeItemScanSummaries()
        val summaryBarcodes = summaries
            .mapNotNull { s -> s.barcode.trim().takeIf { s.hasBarcode && it.isNotEmpty() && s.scanCount > 0 } }
            .distinct()
        if (summaryBarcodes.isEmpty()) return@withContext emptyList()

        val localByBarcode = summaryBarcodes
            .chunked(500)
            .flatMap { chunk -> dao.getItemsByBarcodes(chunk) }
            .associateBy { it.barcode.trim() }

        summaries
            .mapNotNull { summary ->
                val cleanBarcode = summary.barcode.trim()
                if (!summary.hasBarcode || cleanBarcode.isEmpty() || summary.scanCount <= 0) {
                    null
                } else {
                    val localItem = localByBarcode[cleanBarcode]
                    localItem?.copy(usageCount = summary.scanCount) ?: BarcodeItem(
                        id = summary.itemId,
                        barcode = cleanBarcode,
                        name = summary.itemName.trim().ifEmpty { cleanBarcode },
                        category = summary.category.trim(),
                        usageCount = summary.scanCount
                    )
                }
            }
            .sortedWith(
                compareByDescending<BarcodeItem> { it.usageCount }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
    }

    suspend fun getTopItemsBetweenDates(startDate: String, endDate: String): List<BarcodeItem> = withContext(Dispatchers.IO) {
        val summaries = dao.getItemScanSummariesBetweenDates(startDate, endDate)
        val summaryBarcodes = summaries
            .mapNotNull { s -> s.barcode.trim().takeIf { s.hasBarcode && it.isNotEmpty() && s.scanCount > 0 } }
            .distinct()
        if (summaryBarcodes.isEmpty()) return@withContext emptyList()

        val localByBarcode = summaryBarcodes
            .chunked(500)
            .flatMap { chunk -> dao.getItemsByBarcodes(chunk) }
            .associateBy { it.barcode.trim() }

        summaries
            .mapNotNull { summary ->
                val cleanBarcode = summary.barcode.trim()
                if (!summary.hasBarcode || cleanBarcode.isEmpty() || summary.scanCount <= 0) {
                    null
                } else {
                    val localItem = localByBarcode[cleanBarcode]
                    localItem?.copy(usageCount = summary.scanCount) ?: BarcodeItem(
                        id = summary.itemId,
                        barcode = cleanBarcode,
                        name = summary.itemName.trim().ifEmpty { cleanBarcode },
                        category = summary.category.trim(),
                        usageCount = summary.scanCount
                    )
                }
            }
            .sortedWith(
                compareByDescending<BarcodeItem> { it.usageCount }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
    }

    suspend fun recordScanEvent(deviceId: String, item: BarcodeItem): ScanEventEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(now))
        val currentMaxSeq = dao.getMaxLocalSeqForDevice(deviceId) ?: 0L
        val nextSeq = currentMaxSeq + 1L

        val event = ScanEventEntity(
            originDeviceId = deviceId.trim(),
            localSeq = nextSeq,
            itemId = item.id,
            barcode = item.barcode.trim(),
            itemName = item.name.trim(),
            category = item.category.trim(),
            hasBarcode = item.barcode.trim().isNotEmpty(),
            dateStr = dateStr,
            timestamp = now
        )
        val rowId = dao.insertScanEvent(event)
        if (rowId > 0L) {
            dao.incrementUsage(item.id, now)
        }
        event
    }

    data class DailyAnalyticsBreakdown(
        val dateStr: String,
        val totalScans: Int,
        val barcodedScans: Int,
        val nonBarcodedScans: Int,
        val topItems: List<ItemScanSummary>,
        val topNonBarcodedItems: List<ItemScanSummary>
    )

    suspend fun getDailyAnalyticsBreakdown(dateStr: String): DailyAnalyticsBreakdown = withContext(Dispatchers.IO) {
        val total = dao.getTotalScansForDate(dateStr)
        val barcoded = dao.getBarcodedScansForDate(dateStr)
        val nonBarcoded = dao.getNonBarcodedScansForDate(dateStr)
        val rawSummaries = dao.getItemScanSummariesForDate(dateStr)
        val summaryBarcodes = rawSummaries
            .mapNotNull { s -> s.barcode.trim().takeIf { s.hasBarcode && it.isNotEmpty() } }
            .distinct()
        val localByBarcode = if (summaryBarcodes.isNotEmpty()) {
            summaryBarcodes
                .chunked(500)
                .flatMap { chunk -> dao.getItemsByBarcodes(chunk) }
                .associateBy { it.barcode.trim() }
        } else {
            emptyMap()
        }
        val topItems = rawSummaries
            .filter { it.hasBarcode && it.barcode.trim().isNotEmpty() }
            .map { summary ->
                val cleanBarcode = summary.barcode.trim()
                val localItem = localByBarcode[cleanBarcode]
                if (localItem != null) {
                    summary.copy(
                        itemId = localItem.id,
                        barcode = cleanBarcode,
                        itemName = localItem.name.trim().ifEmpty { summary.itemName.trim().ifEmpty { cleanBarcode } },
                        category = localItem.category.trim().ifEmpty { summary.category.trim() }
                    )
                } else {
                    summary.copy(
                        barcode = cleanBarcode,
                        itemName = summary.itemName.trim().ifEmpty { cleanBarcode },
                        category = summary.category.trim()
                    )
                }
            }
        val topNonBarcoded = emptyList<ItemScanSummary>()
        DailyAnalyticsBreakdown(
            dateStr = dateStr,
            totalScans = total,
            barcodedScans = barcoded,
            nonBarcodedScans = nonBarcoded,
            topItems = topItems,
            topNonBarcodedItems = topNonBarcoded
        )
    }

    suspend fun getWeeklyChartData(startDate: String, endDate: String): List<DailyDateCount> = withContext(Dispatchers.IO) {
        val rawCounts = dao.getDailyScanCountsBetweenDates(startDate, endDate)
            .associateBy({ it.dateStr }, { it.count })
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val parsedStart = try { sdf.parse(startDate) } catch (_: Exception) { null }
        if (parsedStart == null) {
            dao.getDailyScanCountsBetweenDates(startDate, endDate)
        } else {
            val cal = java.util.Calendar.getInstance()
            cal.time = parsedStart
            (0 until 7).map {
                val dateKey = sdf.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                DailyDateCount(dateStr = dateKey, count = rawCounts[dateKey] ?: 0)
            }
        }
    }

    // Peer Vector-Clock Delta Sync (strictly keyed by peer's permanent originDeviceId UUID)
    suspend fun getUnsyncedDeltaForPeer(deviceId: String, peerOriginDeviceId: String): Pair<List<ScanEventEntity>, Long> = withContext(Dispatchers.IO) {
        val cleanPeerId = peerOriginDeviceId.trim()
        if (cleanPeerId.isEmpty()) return@withContext Pair(emptyList(), 0L)
        val checkpoint = dao.getPeerCheckpoint(cleanPeerId)
        val lastSyncedSeq = checkpoint?.lastSyncedLocalSeq ?: 0L
        val allNewEvents = dao.getScanEventsSinceSeq(deviceId.trim(), lastSyncedSeq)
        val maxSeqInDelta = allNewEvents.maxOfOrNull { it.localSeq } ?: lastSyncedSeq
        val barcodedEvents = allNewEvents.filter { it.hasBarcode && it.barcode.trim().isNotEmpty() }
        if (barcodedEvents.isEmpty() && maxSeqInDelta > lastSyncedSeq) {
            markPeerLocalSeqSynced(cleanPeerId, maxSeqInDelta)
        }
        Pair(barcodedEvents, maxSeqInDelta)
    }

    suspend fun markPeerLocalSeqSynced(peerOriginDeviceId: String, localSeqAcked: Long) = withContext(Dispatchers.IO) {
        val cleanPeerId = peerOriginDeviceId.trim()
        if (cleanPeerId.isEmpty()) return@withContext
        val checkpoint = dao.getPeerCheckpoint(cleanPeerId)
        val updated = (checkpoint ?: PeerSyncCheckpointEntity(peerId = cleanPeerId)).copy(
            lastSyncedLocalSeq = maxOf(checkpoint?.lastSyncedLocalSeq ?: 0L, localSeqAcked),
            lastSyncedAt = System.currentTimeMillis()
        )
        dao.upsertPeerCheckpoint(updated)
    }

    suspend fun getMaxLocalSeqForOrigin(deviceId: String): Long = withContext(Dispatchers.IO) {
        val cleanId = deviceId.trim()
        if (cleanId.isEmpty()) 0L else (dao.getMaxLocalSeqForDevice(cleanId) ?: 0L)
    }

    suspend fun getBarcodedEventsSinceSeq(deviceId: String, afterSeq: Long): List<ScanEventEntity> = withContext(Dispatchers.IO) {
        dao.getScanEventsSinceSeq(deviceId.trim(), afterSeq)
            .filter { it.hasBarcode && it.barcode.trim().isNotEmpty() }
    }

    suspend fun applyIncomingPeerDelta(
        incomingEvents: List<ScanEventEntity>,
        peerOriginDeviceId: String,
        remoteSeqAcknowledged: Long
    ): Int = withContext(Dispatchers.IO) {
        dao.applyPeerDeltaTransaction(incomingEvents, peerOriginDeviceId.trim(), remoteSeqAcknowledged)
    }
}
