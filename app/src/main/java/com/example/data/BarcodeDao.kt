package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BarcodeDao {
    @Query("SELECT * FROM barcode_items ORDER BY createdAt DESC")
    fun getAllItems(): Flow<List<BarcodeItem>>

    @Query("SELECT * FROM barcode_items ORDER BY createdAt DESC")
    suspend fun getAllItemsList(): List<BarcodeItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItemRaw(item: BarcodeItem): Long

    suspend fun insertItem(item: BarcodeItem): Long =
        insertItemRaw(item.copy(barcode = item.barcode.trim()))

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRaw(items: List<BarcodeItem>)

    suspend fun insertAll(items: List<BarcodeItem>) =
        insertAllRaw(items.map { it.copy(barcode = it.barcode.trim()) })

    @Query("SELECT * FROM barcode_items WHERE barcode = :barcode ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun getItemByBarcode(barcode: String): BarcodeItem?

    @Query("SELECT * FROM barcode_items WHERE barcode = :barcode ORDER BY createdAt DESC, id DESC")
    suspend fun getItemsByBarcode(barcode: String): List<BarcodeItem>

    @Query("SELECT * FROM barcode_items WHERE barcode IN (:barcodes) ORDER BY createdAt DESC, id DESC")
    suspend fun getItemsByBarcodes(barcodes: List<String>): List<BarcodeItem>

    @Query("SELECT * FROM barcode_items WHERE id IN (:ids)")
    suspend fun getItemsByIds(ids: List<Long>): List<BarcodeItem>

    @Query("SELECT DISTINCT barcode FROM barcode_items WHERE barcode IN (:barcodes)")
    suspend fun getExistingBarcodesIn(barcodes: List<String>): List<String>

    @Query("SELECT barcode FROM barcode_items WHERE barcode != '' GROUP BY barcode HAVING COUNT(*) > 1")
    suspend fun getDuplicateBarcodes(): List<String>

    @Query(
        "SELECT * FROM barcode_items WHERE barcode IN (" +
            "SELECT barcode FROM barcode_items WHERE barcode != '' GROUP BY barcode HAVING COUNT(*) > 1" +
            ") ORDER BY barcode ASC, createdAt DESC, id DESC"
    )
    suspend fun getDuplicateBarcodeItems(): List<BarcodeItem>

    @Query("SELECT COUNT(*) FROM barcode_items WHERE barcode = :barcode AND id != :excludeId")
    suspend fun countOtherItemsWithBarcode(barcode: String, excludeId: Long): Int

    @Query("SELECT DISTINCT imagePath FROM barcode_items WHERE imagePath IN (:paths)")
    suspend fun getReferencedImagePaths(paths: List<String>): List<String>

    @Query("SELECT imagePath FROM barcode_items WHERE imagePath != ''")
    suspend fun getAllImagePaths(): List<String>

    @Query("SELECT * FROM barcode_items WHERE imagePath != ''")
    suspend fun getItemsWithImages(): List<BarcodeItem>

    @Query("SELECT * FROM barcode_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): BarcodeItem?

    @Update
    suspend fun updateItemRaw(item: BarcodeItem)

    suspend fun updateItem(item: BarcodeItem) =
        updateItemRaw(item.copy(barcode = item.barcode.trim()))

    @Query("UPDATE barcode_items SET usageCount = usageCount + 1, lastUsedAt = MAX(lastUsedAt, :timestamp) WHERE id = :id")
    suspend fun incrementUsage(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM scan_events WHERE hasBarcode = 1 AND TRIM(barcode) = TRIM(:barcode)")
    suspend fun getScanEventCountForBarcode(barcode: String): Int

    @Query("SELECT COALESCE(MAX(timestamp), 0) FROM scan_events WHERE hasBarcode = 1 AND TRIM(barcode) = TRIM(:barcode)")
    suspend fun getLatestScanTimestampForBarcode(barcode: String): Long

    @Query(
        "UPDATE scan_events SET itemId = :itemId, " +
            "itemName = CASE WHEN :itemName != '' THEN :itemName ELSE itemName END, " +
            "category = CASE WHEN :category != '' THEN :category ELSE category END " +
            "WHERE hasBarcode = 1 AND TRIM(barcode) = TRIM(:barcode)"
    )
    suspend fun linkUncatalogedScanEventsToItem(
        barcode: String,
        itemId: Long,
        itemName: String,
        category: String
    ): Int

    @Query("UPDATE scan_events SET barcode = TRIM(:newBarcode), hasBarcode = 1 WHERE TRIM(barcode) = TRIM(:oldBarcode)")
    suspend fun migrateScanEventsBarcode(oldBarcode: String, newBarcode: String): Int

    @Query("UPDATE scan_events SET barcode = TRIM(:newBarcode), itemName = :newItemName, hasBarcode = 1 WHERE TRIM(barcode) = TRIM(:oldBarcode)")
    suspend fun migrateScanEventsBarcodeAndName(oldBarcode: String, newBarcode: String, newItemName: String): Int

    @Query("UPDATE scan_events SET itemName = :newItemName WHERE TRIM(barcode) = TRIM(:barcode)")
    suspend fun updateScanEventsItemName(barcode: String, newItemName: String): Int

    @Query("UPDATE scan_events SET category = :newCategory WHERE LOWER(TRIM(category)) = LOWER(TRIM(:oldCategory))")
    suspend fun renameCategoryOnScanEvents(oldCategory: String, newCategory: String): Int

    @Query("UPDATE scan_events SET category = '' WHERE LOWER(TRIM(category)) = LOWER(TRIM(:categoryName))")
    suspend fun clearCategoryFromScanEvents(categoryName: String): Int

    @Query("UPDATE barcode_items SET category = :categoryName WHERE id IN (:ids)")
    suspend fun assignCategoryToItems(ids: List<Long>, categoryName: String)

    @Query("UPDATE barcode_items SET category = '' WHERE category = :categoryName")
    suspend fun clearCategoryFromItems(categoryName: String)

    @Query("DELETE FROM barcode_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM barcode_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM barcode_items WHERE barcode = :barcode")
    suspend fun deleteByBarcode(barcode: String): Int

    @Query("DELETE FROM barcode_items")
    suspend fun deleteAll()

    // Categories
    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    suspend fun getAllCategoriesList(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getCategoryByNameIgnoreCase(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("UPDATE barcode_items SET category = :newName WHERE LOWER(category) = LOWER(:oldName)")
    suspend fun renameCategoryOnItems(oldName: String, newName: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    // Analytics & Scan Volume
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertScanEvent(event: ScanEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertScanEvents(events: List<ScanEventEntity>): List<Long>

    @Query("SELECT * FROM scan_events ORDER BY timestamp ASC")
    suspend fun getAllScanEventsList(): List<ScanEventEntity>

    @Query("DELETE FROM scan_events")
    suspend fun deleteAllScanEvents()

    @Query("SELECT MAX(localSeq) FROM scan_events WHERE originDeviceId = :deviceId")
    suspend fun getMaxLocalSeqForDevice(deviceId: String): Long?

    @Query("SELECT * FROM scan_events WHERE originDeviceId = :deviceId AND localSeq > :afterSeq ORDER BY localSeq ASC")
    suspend fun getScanEventsSinceSeq(deviceId: String, afterSeq: Long): List<ScanEventEntity>

    @Query("SELECT dateStr, COUNT(*) as count FROM scan_events WHERE dateStr >= :startDate AND dateStr <= :endDate AND hasBarcode = 1 AND TRIM(barcode) != '' GROUP BY dateStr ORDER BY dateStr ASC")
    suspend fun getDailyScanCountsBetweenDates(startDate: String, endDate: String): List<DailyDateCount>

    @Query("SELECT * FROM scan_events WHERE dateStr = :dateStr ORDER BY timestamp DESC")
    fun getScanEventsForDate(dateStr: String): Flow<List<ScanEventEntity>>

    @Query("SELECT COUNT(*) FROM scan_events WHERE dateStr = :dateStr AND hasBarcode = 1 AND TRIM(barcode) != ''")
    suspend fun getTotalScansForDate(dateStr: String): Int

    @Query("SELECT COUNT(*) FROM scan_events WHERE dateStr = :dateStr AND hasBarcode = 1 AND TRIM(barcode) != ''")
    suspend fun getBarcodedScansForDate(dateStr: String): Int

    @Query("SELECT COUNT(*) FROM scan_events WHERE dateStr = :dateStr AND hasBarcode = 0")
    suspend fun getNonBarcodedScansForDate(dateStr: String): Int

    @Query("SELECT MAX(itemId) as itemId, TRIM(barcode) as barcode, MAX(itemName) as itemName, MAX(category) as category, hasBarcode, COUNT(*) as scanCount FROM scan_events WHERE dateStr = :dateStr AND hasBarcode = 1 AND TRIM(barcode) != '' GROUP BY TRIM(barcode), hasBarcode ORDER BY scanCount DESC")
    suspend fun getItemScanSummariesForDate(dateStr: String): List<ItemScanSummary>

    @Query("SELECT MAX(itemId) as itemId, TRIM(barcode) as barcode, MAX(itemName) as itemName, MAX(category) as category, hasBarcode, COUNT(*) as scanCount FROM scan_events WHERE dateStr >= :startDate AND dateStr <= :endDate AND hasBarcode = 1 AND TRIM(barcode) != '' GROUP BY TRIM(barcode), hasBarcode ORDER BY scanCount DESC")
    suspend fun getItemScanSummariesBetweenDates(startDate: String, endDate: String): List<ItemScanSummary>

    @Query("SELECT MAX(itemId) as itemId, TRIM(barcode) as barcode, MAX(itemName) as itemName, MAX(category) as category, hasBarcode, COUNT(*) as scanCount FROM scan_events WHERE hasBarcode = 1 AND TRIM(barcode) != '' GROUP BY TRIM(barcode), hasBarcode ORDER BY scanCount DESC")
    fun getAllTimeItemScanSummariesFlow(): Flow<List<ItemScanSummary>>

    @Query("SELECT MAX(itemId) as itemId, TRIM(barcode) as barcode, MAX(itemName) as itemName, MAX(category) as category, hasBarcode, COUNT(*) as scanCount FROM scan_events WHERE hasBarcode = 1 AND TRIM(barcode) != '' GROUP BY TRIM(barcode), hasBarcode ORDER BY scanCount DESC")
    suspend fun getAllTimeItemScanSummaries(): List<ItemScanSummary>

    @Query("SELECT itemId, barcode, itemName, category, hasBarcode, COUNT(*) as scanCount FROM scan_events WHERE dateStr = :dateStr AND hasBarcode = 0 GROUP BY itemId, barcode, itemName, category, hasBarcode ORDER BY scanCount DESC")
    suspend fun getNonBarcodedItemScanSummariesForDate(dateStr: String): List<ItemScanSummary>

    @Query("SELECT * FROM barcode_items WHERE barcode != '' AND barcode IS NOT NULL ORDER BY usageCount DESC, name ASC LIMIT :limit")
    fun getTopUsedItems(limit: Int = 100): Flow<List<BarcodeItem>>

    @Query("SELECT * FROM barcode_items WHERE barcode != '' AND barcode IS NOT NULL ORDER BY usageCount DESC, name ASC")
    fun getAllTopUsedItems(): Flow<List<BarcodeItem>>

    // Peer Sync Checkpoints
    @Query("SELECT * FROM peer_sync_checkpoints WHERE peerId = :peerId LIMIT 1")
    suspend fun getPeerCheckpoint(peerId: String): PeerSyncCheckpointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPeerCheckpoint(checkpoint: PeerSyncCheckpointEntity)

    @Transaction
    suspend fun applyPeerDeltaTransaction(
        incomingEvents: List<ScanEventEntity>,
        peerId: String,
        remoteSeqAcknowledged: Long
    ): Int {
        val maxIncomingSeq = incomingEvents.maxOfOrNull { it.localSeq } ?: 0L
        val effectiveAckSeq = maxOf(remoteSeqAcknowledged, maxIncomingSeq)
        val resolvedPeerId = peerId.trim().ifEmpty {
            incomingEvents.firstOrNull { it.originDeviceId.isNotBlank() }?.originDeviceId?.trim().orEmpty()
        }

        if (incomingEvents.isEmpty()) {
            if (resolvedPeerId.isNotEmpty()) {
                val existing = getPeerCheckpoint(resolvedPeerId)
                val updated = (existing ?: PeerSyncCheckpointEntity(peerId = resolvedPeerId)).copy(
                    lastReceivedRemoteSeq = maxOf(existing?.lastReceivedRemoteSeq ?: 0L, effectiveAckSeq),
                    lastSyncedAt = System.currentTimeMillis()
                )
                upsertPeerCheckpoint(updated)
            }
            return 0
        }

        // Query only the barcodes present in incomingEvents using the barcode index
        val incomingBarcodes = incomingEvents
            .mapNotNull { ev -> ev.barcode.trim().takeIf { ev.hasBarcode && it.isNotEmpty() } }
            .distinct()

        val localItemsByBarcode = if (incomingBarcodes.isNotEmpty()) {
            incomingBarcodes
                .chunked(500)
                .flatMap { chunk -> getItemsByBarcodes(chunk) }
                .groupBy { it.barcode.trim() }
        } else {
            emptyMap()
        }

        var appliedCount = 0
        for (event in incomingEvents) {
            val cleanBarcode = event.barcode.trim()
            if (!event.hasBarcode || cleanBarcode.isEmpty()) {
                continue
            }

            val cleanOriginId = event.originDeviceId.trim().ifEmpty { resolvedPeerId }
            val matchingLocalItems = localItemsByBarcode[cleanBarcode]
            val primaryLocalItem = matchingLocalItems?.firstOrNull()

            // Always retain valid barcoded scan events even when uncataloged locally (use itemId = 0L)
            val localizedEvent = event.copy(
                id = 0L,
                originDeviceId = cleanOriginId,
                itemId = primaryLocalItem?.id ?: 0L,
                barcode = cleanBarcode,
                itemName = primaryLocalItem?.name?.trim()?.takeIf { it.isNotEmpty() }
                    ?: event.itemName.trim().ifEmpty { cleanBarcode },
                category = primaryLocalItem?.category?.trim()?.takeIf { it.isNotEmpty() }
                    ?: event.category.trim(),
                hasBarcode = true
            )

            val rowId = insertScanEvent(localizedEvent)
            if (rowId > 0L) {
                appliedCount++
                if (!matchingLocalItems.isNullOrEmpty()) {
                    for (localItem in matchingLocalItems) {
                        incrementUsage(localItem.id, event.timestamp)
                    }
                }
            }
        }

        if (resolvedPeerId.isNotEmpty()) {
            val existing = getPeerCheckpoint(resolvedPeerId)
            val updated = (existing ?: PeerSyncCheckpointEntity(peerId = resolvedPeerId)).copy(
                lastReceivedRemoteSeq = maxOf(existing?.lastReceivedRemoteSeq ?: 0L, effectiveAckSeq),
                lastSyncedAt = System.currentTimeMillis()
            )
            upsertPeerCheckpoint(updated)
        }
        return appliedCount
    }

    @Transaction
    suspend fun applyUnifiedSyncBatch(
        categoriesToInsert: List<CategoryEntity>,
        categoriesToUpdate: List<CategoryEntity>,
        itemsToUpdate: List<BarcodeItem>,
        itemsToInsert: List<BarcodeItem>
    ): List<Pair<BarcodeItem, Long>> {
        for (cat in categoriesToUpdate) {
            updateCategory(cat)
        }
        if (categoriesToInsert.isNotEmpty()) {
            insertAllCategories(categoriesToInsert)
        }
        for (item in itemsToUpdate) {
            updateItem(item)
        }
        val insertedPairs = ArrayList<Pair<BarcodeItem, Long>>(itemsToInsert.size)
        for (item in itemsToInsert) {
            val cleanBarcode = item.barcode.trim()
            if (cleanBarcode.isNotEmpty()) {
                val existing = getItemByBarcode(cleanBarcode)
                if (existing != null) {
                    // Safety net against any duplicate row racing into the batch
                    continue
                }
            }
            val newId = insertItem(item)
            if (newId > 0L) {
                insertedPairs.add(item to newId)
            }
        }
        return insertedPairs
    }
}
