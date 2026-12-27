package com.example

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import com.example.util.FuzzySearchEngine
import com.example.util.formatPrice
import com.example.util.normalizeToWesternDigits
import com.example.util.withContentOrRtlDirection
import com.example.util.withLtrDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun normalizeToWesternDigits_convertsArabicIndicAndPersianNumeralsWithIdenticalLength() {
        val mixedInput = "حليب Nido ٤٠٠ غرام - ۰۱۲۳۴۵۶۷۸۹"
        val normalized = normalizeToWesternDigits(mixedInput)
        assertEquals("حليب Nido 400 غرام - 0123456789", normalized)
        assertEquals(mixedInput.length, normalized.length)
    }

    @Test
    fun normalizeToWesternDigits_returnsSameInstanceWhenNoEasternDigitsPresent() {
        val pureWestern = "حليب Nido 400g"
        assertSame(pureWestern, normalizeToWesternDigits(pureWestern))
    }

    @Test
    fun formatPrice_normalizesArabicNumeralsToStandardLtrFormat() {
        assertEquals("2,500 IQD", formatPrice("٢٥٠٠", "IQD"))
        assertEquals("15,000 IQD", formatPrice("۱۵,۰۰۰ د.ع", "IQD"))
    }

    @Test
    fun bidiTextStyleHelpers_applyContentOrRtlAndLtrDirections() {
        val base = TextStyle.Default
        assertEquals(TextDirection.ContentOrRtl, base.withContentOrRtlDirection().textDirection)
        assertEquals(TextDirection.Ltr, base.withLtrDirection().textDirection)
    }

    @Test
    fun fuzzySearchEngine_matchesArabicAndPersianDigitsAgainstWesternDigits() {
        val normArabicIndic = FuzzySearchEngine.normalizeText("حليب ٤٠٠ غرام")
        val normPersian = FuzzySearchEngine.normalizeText("حليب ۴۰۰ غرام")
        assertEquals("حليب 400 غرام", normArabicIndic)
        assertEquals("حليب 400 غرام", normPersian)
    }

    @Test
    fun visualFeatureExtractor_managesRelativeImagePathsInItemImagesDir() {
        val imagesDir = com.example.util.VisualFeatureExtractor.getItemImagesDir()
        val sampleFile = java.io.File(imagesDir, "img_unit_test_sample.jpg")
        sampleFile.writeBytes(byteArrayOf(1, 2, 3, 4))
        val relativePath = "item_images/${sampleFile.name}"

        val item = com.example.data.BarcodeItem(
            id = 42L,
            barcode = "6291000000999",
            name = "Unit Test Juice",
            imagePath = relativePath,
            featureVectorCsv = ""
        )
        assertEquals(relativePath, item.imagePath)

        val resolved = com.example.util.VisualFeatureExtractor.resolveImageFile(item.imagePath)
        org.junit.Assert.assertNotNull(resolved)
        assertEquals(sampleFile.absolutePath, resolved?.absolutePath)

        val deleted = com.example.util.VisualFeatureExtractor.deleteImageFile(item.imagePath)
        org.junit.Assert.assertTrue(deleted)
        org.junit.Assert.assertFalse(sampleFile.exists())
    }

    @Test
    fun passwordSecurityUtil_hashesAndVerifiesLocalPinWithRandomSalt() {
        org.junit.Assert.assertTrue(com.example.util.PasswordSecurityUtil.validateLocalPin("4829"))
        org.junit.Assert.assertTrue(com.example.util.PasswordSecurityUtil.validateLocalPin("٤٨٢٩"))
        org.junit.Assert.assertFalse(com.example.util.PasswordSecurityUtil.validateLocalPin("123"))
        org.junit.Assert.assertFalse(com.example.util.PasswordSecurityUtil.validateLocalPin("123456789"))
        org.junit.Assert.assertFalse(com.example.util.PasswordSecurityUtil.validateLocalPin("12ab"))

        val record1 = com.example.util.PasswordSecurityUtil.hashLocalPin("4829", iterations = 1_000)
        val record2 = com.example.util.PasswordSecurityUtil.hashLocalPin("4829", iterations = 1_000)
        org.junit.Assert.assertNotEquals(record1, record2)
        org.junit.Assert.assertTrue(com.example.util.PasswordSecurityUtil.verifyLocalPin("4829", record1))
        org.junit.Assert.assertTrue(com.example.util.PasswordSecurityUtil.verifyLocalPin("٤٨٢٩", record1))
        org.junit.Assert.assertFalse(com.example.util.PasswordSecurityUtil.verifyLocalPin("9999", record1))
        org.junit.Assert.assertFalse(com.example.util.PasswordSecurityUtil.verifyLocalPin("", record1))
    }

    @Test
    fun meshRoomSecurity_codesServiceIdEcdsaAndQrPayloadsRoundTrip() {
        val codeA = com.example.mesh.MeshRoomSecurity.generateRoomCode()
        val codeB = com.example.mesh.MeshRoomSecurity.generateRoomCode()
        org.junit.Assert.assertTrue(com.example.mesh.MeshRoomSecurity.isValidRoomCode(codeA))
        org.junit.Assert.assertEquals(14, codeA.length)
        org.junit.Assert.assertNotEquals(codeA, codeB)
        org.junit.Assert.assertFalse(com.example.mesh.MeshRoomSecurity.isValidRoomCode("0000-1111-OOOO"))

        val serviceA1 = com.example.mesh.MeshRoomSecurity.deriveServiceId(codeA)
        val serviceA2 = com.example.mesh.MeshRoomSecurity.deriveServiceId(codeA.lowercase().replace("-", ""))
        val serviceB = com.example.mesh.MeshRoomSecurity.deriveServiceId(codeB)
        assertEquals(serviceA1, serviceA2)
        org.junit.Assert.assertNotEquals(serviceA1, serviceB)

        val (privB64, pubB64) = com.example.mesh.MeshRoomSecurity.generateAdminKeyPair()
        val sig = com.example.mesh.MeshRoomSecurity.signWithAdminKey(privB64, "TEST_CMD|DELETE|123")
        org.junit.Assert.assertTrue(com.example.mesh.MeshRoomSecurity.verifyWithAdminKey(pubB64, "TEST_CMD|DELETE|123", sig))
        org.junit.Assert.assertFalse(com.example.mesh.MeshRoomSecurity.verifyWithAdminKey(pubB64, "TEST_CMD|DELETE|999", sig))

        val peerQr = com.example.mesh.MeshRoomSecurity.encodePeerRoomQr(codeA)
        val parsedPeer = com.example.mesh.MeshRoomSecurity.parseQrPayload(peerQr)
        org.junit.Assert.assertTrue(parsedPeer is com.example.mesh.ParsedMeshQrPayload.PeerRoom)
        assertEquals(codeA, (parsedPeer as com.example.mesh.ParsedMeshQrPayload.PeerRoom).roomCode)

        val storeQr = com.example.mesh.MeshRoomSecurity.encodeStoreJoinQr(codeA, pubB64)
        val parsedStore = com.example.mesh.MeshRoomSecurity.parseQrPayload(storeQr)
        org.junit.Assert.assertTrue(parsedStore is com.example.mesh.ParsedMeshQrPayload.StoreJoin)
        assertEquals(pubB64, (parsedStore as com.example.mesh.ParsedMeshQrPayload.StoreJoin).adminPublicKeyB64)

        val cloneQr = com.example.mesh.MeshRoomSecurity.encodeAdminCloneQr(codeA, privB64, pubB64)
        val parsedClone = com.example.mesh.MeshRoomSecurity.parseQrPayload(cloneQr)
        org.junit.Assert.assertTrue(parsedClone is com.example.mesh.ParsedMeshQrPayload.AdminClone)
        assertEquals(privB64, (parsedClone as com.example.mesh.ParsedMeshQrPayload.AdminClone).adminPrivateKeyB64)
    }

    @Test
    fun nearbyMeshManager_validateDeviceNameEnforcesThreeToTwelveChars() {
        org.junit.Assert.assertNull(com.example.mesh.NearbyMeshManager.validateDeviceName(""))
        org.junit.Assert.assertNull(com.example.mesh.NearbyMeshManager.validateDeviceName("  ab  "))
        org.junit.Assert.assertNull(com.example.mesh.NearbyMeshManager.validateDeviceName("1234567890123"))
        assertEquals("Reg", com.example.mesh.NearbyMeshManager.validateDeviceName("  Reg "))
        assertEquals("Counter 1234", com.example.mesh.NearbyMeshManager.validateDeviceName("Counter 1234"))
    }

    @Test
    fun githubAppUpdater_comparesSemanticVersionsAccurately() {
        org.junit.Assert.assertTrue(com.example.util.GitHubAppUpdater.isNewerVersion("v2.8.0", "2.7.3"))
        org.junit.Assert.assertTrue(com.example.util.GitHubAppUpdater.isNewerVersion("2.7.10", "2.7.3"))
        org.junit.Assert.assertFalse(com.example.util.GitHubAppUpdater.isNewerVersion("v2.7.3", "2.7.3"))
        org.junit.Assert.assertFalse(com.example.util.GitHubAppUpdater.isNewerVersion("2.6.9", "2.7.3"))
        assertEquals(12L * 60L * 60L * 1000L, com.example.util.GitHubAppUpdater.AUTO_CHECK_INTERVAL_MS)
    }

    @Test
    fun barcodeRepository_usesTargetedLookupsAndTrimsBarcodesWithoutFullTableScan() = kotlinx.coroutines.runBlocking {
        val fakeDao = object : com.example.data.BarcodeDao {
            private val items = mutableListOf<com.example.data.BarcodeItem>()
            private val categories = mutableListOf<com.example.data.CategoryEntity>()
            private val scanEvents = mutableListOf<com.example.data.ScanEventEntity>()
            private val checkpoints = mutableMapOf<String, com.example.data.PeerSyncCheckpointEntity>()
            private var nextId = 1L

            override fun getAllItems(): kotlinx.coroutines.flow.Flow<List<com.example.data.BarcodeItem>> =
                kotlinx.coroutines.flow.flowOf(emptyList())

            override suspend fun getAllItemsList(): List<com.example.data.BarcodeItem> {
                throw AssertionError("getAllItemsList() should not be called by targeted repository operations")
            }

            override suspend fun insertItemRaw(item: com.example.data.BarcodeItem): Long {
                val id = if (item.id > 0L) item.id else nextId++
                items.removeAll { it.id == id }
                items.add(item.copy(id = id))
                return id
            }

            override suspend fun insertAllRaw(items: List<com.example.data.BarcodeItem>) {
                for (it in items) insertItemRaw(it)
            }

            override suspend fun getItemByBarcode(barcode: String): com.example.data.BarcodeItem? =
                items.filter { it.barcode == barcode }
                    .sortedWith(compareByDescending<com.example.data.BarcodeItem> { it.createdAt }.thenByDescending { it.id })
                    .firstOrNull()

            override suspend fun getItemsByBarcode(barcode: String): List<com.example.data.BarcodeItem> =
                items.filter { it.barcode == barcode }
                    .sortedWith(compareByDescending<com.example.data.BarcodeItem> { it.createdAt }.thenByDescending { it.id })

            override suspend fun getItemsByBarcodes(barcodes: List<String>): List<com.example.data.BarcodeItem> {
                val set = barcodes.toSet()
                return items.filter { it.barcode in set }
                    .sortedWith(compareByDescending<com.example.data.BarcodeItem> { it.createdAt }.thenByDescending { it.id })
            }

            override suspend fun getItemsByIds(ids: List<Long>): List<com.example.data.BarcodeItem> {
                val set = ids.toSet()
                return items.filter { it.id in set }
            }

            override suspend fun getExistingBarcodesIn(barcodes: List<String>): List<String> {
                val set = barcodes.toSet()
                return items.map { it.barcode }.filter { it in set }.distinct()
            }

            override suspend fun getDuplicateBarcodes(): List<String> =
                items.filter { it.barcode.isNotEmpty() }
                    .groupBy { it.barcode }
                    .filter { it.value.size > 1 }
                    .keys
                    .toList()

            override suspend fun getDuplicateBarcodeItems(): List<com.example.data.BarcodeItem> {
                val dupSet = getDuplicateBarcodes().toSet()
                return items.filter { it.barcode in dupSet }
                    .sortedWith(
                        compareBy<com.example.data.BarcodeItem> { it.barcode }
                            .thenByDescending { it.createdAt }
                            .thenByDescending { it.id }
                    )
            }

            override suspend fun countOtherItemsWithBarcode(barcode: String, excludeId: Long): Int =
                items.count { it.barcode == barcode && it.id != excludeId }

            override suspend fun getReferencedImagePaths(paths: List<String>): List<String> {
                val set = paths.toSet()
                return items.map { it.imagePath }.filter { it in set }.distinct()
            }

            override suspend fun getAllImagePaths(): List<String> =
                items.map { it.imagePath }.filter { it.isNotEmpty() }

            override suspend fun getItemsWithImages(): List<com.example.data.BarcodeItem> =
                items.filter { it.imagePath.isNotEmpty() }

            override suspend fun getItemById(id: Long): com.example.data.BarcodeItem? =
                items.firstOrNull { it.id == id }

            override suspend fun updateItemRaw(item: com.example.data.BarcodeItem) {
                val idx = items.indexOfFirst { it.id == item.id }
                if (idx >= 0) items[idx] = item
            }

            override suspend fun incrementUsage(id: Long, timestamp: Long) {
                val idx = items.indexOfFirst { it.id == id }
                if (idx >= 0) {
                    val cur = items[idx]
                    items[idx] = cur.copy(
                        usageCount = cur.usageCount + 1,
                        lastUsedAt = maxOf(cur.lastUsedAt, timestamp)
                    )
                }
            }

            override suspend fun getScanEventCountForBarcode(barcode: String): Int {
                val clean = barcode.trim()
                return scanEvents.count { it.hasBarcode && it.barcode.trim() == clean }
            }

            override suspend fun getLatestScanTimestampForBarcode(barcode: String): Long {
                val clean = barcode.trim()
                return scanEvents.filter { it.hasBarcode && it.barcode.trim() == clean }
                    .maxOfOrNull { it.timestamp } ?: 0L
            }

            override suspend fun linkUncatalogedScanEventsToItem(
                barcode: String,
                itemId: Long,
                itemName: String,
                category: String
            ): Int {
                val clean = barcode.trim()
                var updated = 0
                for (i in scanEvents.indices) {
                    val ev = scanEvents[i]
                    if (ev.hasBarcode && ev.barcode.trim() == clean) {
                        scanEvents[i] = ev.copy(
                            itemId = itemId,
                            itemName = itemName.ifEmpty { ev.itemName },
                            category = category.ifEmpty { ev.category }
                        )
                        updated++
                    }
                }
                return updated
            }

            override suspend fun migrateScanEventsBarcode(oldBarcode: String, newBarcode: String): Int = 0
            override suspend fun migrateScanEventsBarcodeAndName(oldBarcode: String, newBarcode: String, newItemName: String): Int = 0
            override suspend fun updateScanEventsItemName(barcode: String, newItemName: String): Int = 0
            override suspend fun renameCategoryOnScanEvents(oldCategory: String, newCategory: String): Int = 0
            override suspend fun clearCategoryFromScanEvents(categoryName: String): Int = 0
            override suspend fun assignCategoryToItems(ids: List<Long>, categoryName: String) {}
            override suspend fun clearCategoryFromItems(categoryName: String) {}
            override suspend fun deleteById(id: Long) { items.removeAll { it.id == id } }
            override suspend fun deleteByIds(ids: List<Long>) {
                val set = ids.toSet()
                items.removeAll { it.id in set }
            }
            override suspend fun deleteByBarcode(barcode: String): Int {
                val before = items.size
                items.removeAll { it.barcode == barcode }
                return before - items.size
            }
            override suspend fun deleteAll() { items.clear() }
            override fun getAllCategories(): kotlinx.coroutines.flow.Flow<List<com.example.data.CategoryEntity>> =
                kotlinx.coroutines.flow.flowOf(categories)
            override suspend fun getAllCategoriesList(): List<com.example.data.CategoryEntity> = categories.toList()
            override suspend fun getCategoryByNameIgnoreCase(name: String): com.example.data.CategoryEntity? =
                categories.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }
            override suspend fun insertCategory(category: com.example.data.CategoryEntity): Long {
                categories.add(category)
                return 1L
            }
            override suspend fun insertAllCategories(categories: List<com.example.data.CategoryEntity>) {
                this.categories.addAll(categories)
            }
            override suspend fun updateCategory(category: com.example.data.CategoryEntity) {}
            override suspend fun renameCategoryOnItems(oldName: String, newName: String) {}
            override suspend fun deleteCategoryById(id: Long) {}
            override suspend fun deleteAllCategories() { categories.clear() }
            override suspend fun insertScanEvent(event: com.example.data.ScanEventEntity): Long {
                val duplicate = scanEvents.any {
                    it.originDeviceId == event.originDeviceId && it.localSeq == event.localSeq
                }
                if (duplicate) return -1L
                scanEvents.add(event)
                return scanEvents.size.toLong()
            }
            override suspend fun insertScanEvents(events: List<com.example.data.ScanEventEntity>): List<Long> =
                events.map { insertScanEvent(it) }
            override suspend fun getAllScanEventsList(): List<com.example.data.ScanEventEntity> =
                scanEvents.sortedBy { it.timestamp }
            override suspend fun deleteAllScanEvents() {
                scanEvents.clear()
            }
            override suspend fun getMaxLocalSeqForDevice(deviceId: String): Long? =
                scanEvents.filter { it.originDeviceId == deviceId }.maxOfOrNull { it.localSeq }
            override suspend fun getScanEventsSinceSeq(deviceId: String, afterSeq: Long): List<com.example.data.ScanEventEntity> =
                scanEvents.filter { it.originDeviceId == deviceId && it.localSeq > afterSeq }
            override suspend fun getDailyScanCountsBetweenDates(startDate: String, endDate: String): List<com.example.data.DailyDateCount> = emptyList()
            override fun getScanEventsForDate(dateStr: String): kotlinx.coroutines.flow.Flow<List<com.example.data.ScanEventEntity>> =
                kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getTotalScansForDate(dateStr: String): Int = 0
            override suspend fun getBarcodedScansForDate(dateStr: String): Int = 0
            override suspend fun getNonBarcodedScansForDate(dateStr: String): Int = 0
            override suspend fun getItemScanSummariesForDate(dateStr: String): List<com.example.data.ItemScanSummary> = emptyList()
            override suspend fun getItemScanSummariesBetweenDates(startDate: String, endDate: String): List<com.example.data.ItemScanSummary> = emptyList()
            override fun getAllTimeItemScanSummariesFlow(): kotlinx.coroutines.flow.Flow<List<com.example.data.ItemScanSummary>> =
                kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getAllTimeItemScanSummaries(): List<com.example.data.ItemScanSummary> = emptyList()
            override suspend fun getNonBarcodedItemScanSummariesForDate(dateStr: String): List<com.example.data.ItemScanSummary> = emptyList()
            override fun getTopUsedItems(limit: Int): kotlinx.coroutines.flow.Flow<List<com.example.data.BarcodeItem>> =
                kotlinx.coroutines.flow.flowOf(emptyList())
            override fun getAllTopUsedItems(): kotlinx.coroutines.flow.Flow<List<com.example.data.BarcodeItem>> =
                kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getPeerCheckpoint(peerId: String): com.example.data.PeerSyncCheckpointEntity? = checkpoints[peerId]
            override suspend fun upsertPeerCheckpoint(checkpoint: com.example.data.PeerSyncCheckpointEntity) {
                checkpoints[checkpoint.peerId] = checkpoint
            }
        }

        val repo = com.example.data.BarcodeRepository(fakeDao)

        // 1. Insert items with whitespace; verify barcode is trimmed on save
        repo.insertItem(
            com.example.data.BarcodeItem(
                barcode = "  6291001  ",
                name = "Older Milk",
                createdAt = 1000L,
                usageCount = 3
            )
        )
        repo.insertItem(
            com.example.data.BarcodeItem(
                barcode = "6291001",
                name = "Newest Milk",
                createdAt = 2000L,
                usageCount = 5
            )
        )
        repo.insertItem(
            com.example.data.BarcodeItem(
                barcode = " 6291002 ",
                name = "Bread",
                createdAt = 1500L,
                usageCount = 2
            )
        )

        // 2. deleteDuplicateBarcodes uses getDuplicateBarcodeItems() (not getAllItemsList())
        val removedDups = repo.deleteDuplicateBarcodes()
        assertEquals(1, removedDups)
        val milkAfterDedup = repo.getItemByBarcode(" 6291001 ")
        org.junit.Assert.assertNotNull(milkAfterDedup)
        assertEquals("Newest Milk", milkAfterDedup?.name)
        assertEquals(8, milkAfterDedup?.usageCount)

        // 3. overwriteBarcode merges usageCount without calling getAllItemsList()
        val overwritten = repo.overwriteBarcode("6291001", "6291002")
        org.junit.Assert.assertTrue(overwritten)
        org.junit.Assert.assertNull(repo.getItemByBarcode("6291001"))
        val mergedItem = repo.getItemByBarcode("6291002")
        org.junit.Assert.assertNotNull(mergedItem)
        assertEquals(10, mergedItem?.usageCount)

        // 4. applyIncomingPeerDelta retains both cataloged and uncataloged events, and ignores duplicate replay
        val peerUuid = "550e8400-e29b-41d4-a716-446655440000"
        val incomingDelta = listOf(
            com.example.data.ScanEventEntity(
                originDeviceId = peerUuid,
                localSeq = 1L,
                itemId = 99L,
                barcode = " 6291002 ",
                itemName = "Bread",
                category = "",
                hasBarcode = true,
                dateStr = "2026-11-05"
            ),
            com.example.data.ScanEventEntity(
                originDeviceId = peerUuid,
                localSeq = 2L,
                itemId = 105L,
                barcode = "6291999",
                itemName = "Uncataloged Honey",
                category = "Pantry",
                hasBarcode = true,
                dateStr = "2026-11-05"
            )
        )
        val appliedEvents = repo.applyIncomingPeerDelta(
            incomingEvents = incomingDelta,
            peerOriginDeviceId = peerUuid,
            remoteSeqAcknowledged = 2L
        )
        assertEquals(2, appliedEvents)
        assertEquals(11, repo.getItemByBarcode("6291002")?.usageCount)

        // Replaying the exact same delta must NOT double-increment usageCount
        val replayedCount = repo.applyIncomingPeerDelta(
            incomingEvents = incomingDelta,
            peerOriginDeviceId = peerUuid,
            remoteSeqAcknowledged = 2L
        )
        assertEquals(0, replayedCount)
        assertEquals(11, repo.getItemByBarcode("6291002")?.usageCount)

        // Cataloging "6291999" later reconciles its usageCount with the 1 retained scan event
        repo.insertItem(
            com.example.data.BarcodeItem(
                barcode = "6291999",
                name = "Cataloged Honey",
                category = "Pantry"
            )
        )
        assertEquals(1, repo.getItemByBarcode("6291999")?.usageCount)

        // 5. deleteItemByBarcode uses targeted query without calling getAllItemsList()
        org.junit.Assert.assertTrue(repo.deleteItemByBarcode(" 6291002 "))
        org.junit.Assert.assertNull(repo.getItemByBarcode("6291002"))
    }

    @Test
    fun domainManagers_handleBackupKeywordMergingAndAnalyticsCalculations() {
        assertEquals(50, com.example.ui.PosViewModel.STATS_DELTA_BATCH_SIZE)
        assertEquals(80L, com.example.ui.PosViewModel.STATS_DELTA_INTER_BATCH_DELAY_MS)

        val normalizedWords = com.example.ui.managers.PosBackupManager.normalizeKeywordInputWords(
            listOf("pepsi, cola", "بيبسي؛ كولا", "PEPSI")
        )
        assertEquals(listOf("pepsi", "cola", "بيبسي", "كولا"), normalizedWords)

        val existingGroups = listOf(
            com.example.util.KeywordGroup(id = "kw1", words = listOf("coffee", "قهوة"))
        )
        val importedGroups = listOf(
            com.example.util.KeywordGroup(id = "kw2", words = listOf("COFFEE", "espresso")),
            com.example.util.KeywordGroup(id = "kw3", words = listOf("tea", "شاي"))
        )
        val mergedBackupGroups = com.example.ui.managers.PosBackupManager.mergeKeywordGroupsOnBackupImport(
            existingGroups = existingGroups,
            importedGroups = importedGroups,
            overrideExisting = false
        )
        assertEquals(2, mergedBackupGroups.size)
        assertEquals(listOf("coffee", "قهوة", "espresso"), mergedBackupGroups[0].words)
        assertEquals(listOf("tea", "شاي"), mergedBackupGroups[1].words)

        val (syncMerged, syncCount) = com.example.ui.managers.PosBackupManager.mergeIncomingSyncKeywordGroups(
            existingGroups = existingGroups,
            incomingGroups = listOf(
                com.example.mesh.CatalogSyncKeywordGroupPayload(id = "kw1", words = listOf("coffee", "latte"))
            ),
            forceOverwrite = false
        )
        assertEquals(1, syncCount)
        assertEquals(listOf("coffee", "قهوة", "latte"), syncMerged.first().words)

        // Verify schedule window calculation via PosAnalyticsManager and PosViewModel companion
        org.junit.Assert.assertTrue(
            com.example.ui.PosViewModel.isTimeWithinScheduleWindow(
                currentMinutes = 18 * 60,
                startMinutes = com.example.ui.PosViewModel.DEFAULT_SCAN_SCHEDULE_START_MINUTES,
                endMinutes = com.example.ui.PosViewModel.DEFAULT_SCAN_SCHEDULE_END_MINUTES
            )
        )
        org.junit.Assert.assertFalse(
            com.example.ui.PosViewModel.isTimeWithinScheduleWindow(
                currentMinutes = 10 * 60,
                startMinutes = com.example.ui.PosViewModel.DEFAULT_SCAN_SCHEDULE_START_MINUTES,
                endMinutes = com.example.ui.PosViewModel.DEFAULT_SCAN_SCHEDULE_END_MINUTES
            )
        )

        val weekRange = com.example.ui.managers.PosAnalyticsManager.computeWeekDateRange(0)
        org.junit.Assert.assertTrue(weekRange.startDate.isNotBlank())
        org.junit.Assert.assertTrue(weekRange.endDate.isNotBlank())
        org.junit.Assert.assertTrue(weekRange.rangeLabel.contains(" - "))
    }

    @Test
    fun barcodeRepository_supportsBatchRestoreAndPermanentDeleteWithoutDuplicates() = kotlinx.coroutines.runBlocking {
        val itemsStore = mutableListOf<com.example.data.BarcodeItem>()
        val categoriesStore = mutableListOf<com.example.data.CategoryEntity>()
        var nextItemId = 1L
        var nextCatId = 1L

        val fakeDao = object : com.example.data.BarcodeDao {
            override fun getAllItems(): kotlinx.coroutines.flow.Flow<List<com.example.data.BarcodeItem>> =
                kotlinx.coroutines.flow.flowOf(itemsStore.toList())
            override suspend fun getAllItemsList() = itemsStore.toList()
            override suspend fun insertItemRaw(item: com.example.data.BarcodeItem): Long {
                val id = nextItemId++
                itemsStore.add(item.copy(id = id))
                return id
            }
            override suspend fun insertAllRaw(items: List<com.example.data.BarcodeItem>) {
                items.forEach { insertItemRaw(it) }
            }
            override suspend fun getItemByBarcode(barcode: String) =
                itemsStore.firstOrNull { it.barcode == barcode }
            override suspend fun getItemsByBarcode(barcode: String) =
                itemsStore.filter { it.barcode == barcode }
            override suspend fun getItemsByBarcodes(barcodes: List<String>) =
                itemsStore.filter { it.barcode in barcodes }
            override suspend fun getItemsByIds(ids: List<Long>) =
                itemsStore.filter { it.id in ids }
            override suspend fun getExistingBarcodesIn(barcodes: List<String>) =
                itemsStore.map { it.barcode }.filter { it in barcodes }.distinct()
            override suspend fun getDuplicateBarcodes() = emptyList<String>()
            override suspend fun getDuplicateBarcodeItems() = emptyList<com.example.data.BarcodeItem>()
            override suspend fun countOtherItemsWithBarcode(barcode: String, excludeId: Long) = 0
            override suspend fun getReferencedImagePaths(paths: List<String>) = emptyList<String>()
            override suspend fun getAllImagePaths() = emptyList<String>()
            override suspend fun getItemsWithImages() = emptyList<com.example.data.BarcodeItem>()
            override suspend fun getItemById(id: Long) = itemsStore.firstOrNull { it.id == id }
            override suspend fun updateItemRaw(item: com.example.data.BarcodeItem) {
                val idx = itemsStore.indexOfFirst { it.id == item.id }
                if (idx >= 0) itemsStore[idx] = item
            }
            override suspend fun incrementUsage(id: Long, timestamp: Long) {}
            override suspend fun getScanEventCountForBarcode(barcode: String) = 0
            override suspend fun getLatestScanTimestampForBarcode(barcode: String) = 0L
            override suspend fun linkUncatalogedScanEventsToItem(barcode: String, itemId: Long, itemName: String, category: String) = 0
            override suspend fun migrateScanEventsBarcode(oldBarcode: String, newBarcode: String) = 0
            override suspend fun migrateScanEventsBarcodeAndName(oldBarcode: String, newBarcode: String, newItemName: String) = 0
            override suspend fun updateScanEventsItemName(barcode: String, newItemName: String) = 0
            override suspend fun renameCategoryOnScanEvents(oldCategory: String, newCategory: String) = 0
            override suspend fun clearCategoryFromScanEvents(categoryName: String) = 0
            override suspend fun assignCategoryToItems(ids: List<Long>, categoryName: String) {}
            override suspend fun clearCategoryFromItems(categoryName: String) {}
            override suspend fun deleteById(id: Long) { itemsStore.removeAll { it.id == id } }
            override suspend fun deleteByIds(ids: List<Long>) { itemsStore.removeAll { it.id in ids } }
            override suspend fun deleteByBarcode(barcode: String) = itemsStore.count { it.barcode == barcode }.also {
                itemsStore.removeAll { item -> item.barcode == barcode }
            }
            override suspend fun deleteAll() { itemsStore.clear() }
            override fun getAllCategories() = kotlinx.coroutines.flow.flowOf(categoriesStore.toList())
            override suspend fun getAllCategoriesList() = categoriesStore.toList()
            override suspend fun getCategoryByNameIgnoreCase(name: String) =
                categoriesStore.firstOrNull { it.name.equals(name, ignoreCase = true) }
            override suspend fun insertCategory(category: com.example.data.CategoryEntity): Long {
                val id = nextCatId++
                categoriesStore.add(category.copy(id = id))
                return id
            }
            override suspend fun insertAllCategories(categories: List<com.example.data.CategoryEntity>) {
                categories.forEach { insertCategory(it) }
            }
            override suspend fun updateCategory(category: com.example.data.CategoryEntity) {}
            override suspend fun renameCategoryOnItems(oldName: String, newName: String) {}
            override suspend fun deleteCategoryById(id: Long) {}
            override suspend fun deleteAllCategories() { categoriesStore.clear() }
            override suspend fun insertScanEvent(event: com.example.data.ScanEventEntity) = 1L
            override suspend fun insertScanEvents(events: List<com.example.data.ScanEventEntity>) = events.map { 1L }
            override suspend fun getAllScanEventsList() = emptyList<com.example.data.ScanEventEntity>()
            override suspend fun deleteAllScanEvents() {}
            override suspend fun getMaxLocalSeqForDevice(deviceId: String) = 0L
            override suspend fun getScanEventsSinceSeq(deviceId: String, afterSeq: Long) = emptyList<com.example.data.ScanEventEntity>()
            override suspend fun getDailyScanCountsBetweenDates(startDate: String, endDate: String) = emptyList<com.example.data.DailyDateCount>()
            override fun getScanEventsForDate(dateStr: String) = kotlinx.coroutines.flow.flowOf(emptyList<com.example.data.ScanEventEntity>())
            override suspend fun getTotalScansForDate(dateStr: String) = 0
            override suspend fun getBarcodedScansForDate(dateStr: String) = 0
            override suspend fun getNonBarcodedScansForDate(dateStr: String) = 0
            override suspend fun getItemScanSummariesForDate(dateStr: String) = emptyList<com.example.data.ItemScanSummary>()
            override suspend fun getItemScanSummariesBetweenDates(startDate: String, endDate: String) = emptyList<com.example.data.ItemScanSummary>()
            override fun getAllTimeItemScanSummariesFlow() = kotlinx.coroutines.flow.flowOf(emptyList<com.example.data.ItemScanSummary>())
            override suspend fun getAllTimeItemScanSummaries() = emptyList<com.example.data.ItemScanSummary>()
            override suspend fun getNonBarcodedItemScanSummariesForDate(dateStr: String) = emptyList<com.example.data.ItemScanSummary>()
            override fun getTopUsedItems(limit: Int) = kotlinx.coroutines.flow.flowOf(emptyList<com.example.data.BarcodeItem>())
            override fun getAllTopUsedItems() = kotlinx.coroutines.flow.flowOf(emptyList<com.example.data.BarcodeItem>())
            override suspend fun getPeerCheckpoint(peerId: String) = null
            override suspend fun upsertPeerCheckpoint(checkpoint: com.example.data.PeerSyncCheckpointEntity) {}
        }

        val repo = com.example.data.BarcodeRepository(fakeDao, context = null)
        val id1 = repo.insertItem(com.example.data.BarcodeItem(barcode = "111", name = "A", category = "Drinks"))
        val id2 = repo.insertItem(com.example.data.BarcodeItem(barcode = "222", name = "B", category = "Drinks"))
        val id3 = repo.insertItem(com.example.data.BarcodeItem(barcode = "333", name = "C"))
        repo.softDeleteByIds(listOf(id1, id2, id3))

        assertEquals(3, repo.recentlyDeletedItems.value.size)
        val deletedIds = repo.recentlyDeletedItems.value.associateBy { it.barcode }

        // Batch restore 2 items
        val restored = repo.restoreRecentlyDeletedItems(setOf(deletedIds["111"]!!.entryId, deletedIds["222"]!!.entryId))
        assertEquals(2, restored)
        assertEquals(1, repo.recentlyDeletedItems.value.size)
        assertEquals(2, itemsStore.size)

        // Batch permanent delete remaining item
        val removed = repo.permanentlyDeleteRecentlyDeletedItems(setOf(deletedIds["333"]!!.entryId))
        assertEquals(1, removed)
        assertEquals(0, repo.recentlyDeletedItems.value.size)
        assertEquals(2, itemsStore.size)
    }

    @Test
    fun `shouldAutoTurnOffMesh defers shutdown while background sync is active`() {
        val tenMinutesMs = 10 * 60 * 1000L

        // Screen OFF past timeout, but background sync is active -> stay ON
        org.junit.Assert.assertFalse(
            com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
                isMeshEnabled = true,
                timeoutMinutes = 5,
                isScreenOn = false,
                screenOffElapsedMs = tenMinutesMs,
                idleElapsedMs = tenMinutesMs,
                connectedPeersCount = 2,
                isBackgroundSyncActive = true
            )
        )

        // Screen ON, 0 peers, idle past timeout, but background sync is active -> stay ON
        org.junit.Assert.assertFalse(
            com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
                isMeshEnabled = true,
                timeoutMinutes = 5,
                isScreenOn = true,
                screenOffElapsedMs = 0L,
                idleElapsedMs = tenMinutesMs,
                connectedPeersCount = 0,
                isBackgroundSyncActive = true
            )
        )

        // Same screen OFF & idle scenarios with no active sync -> turn OFF
        org.junit.Assert.assertTrue(
            com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
                isMeshEnabled = true,
                timeoutMinutes = 5,
                isScreenOn = false,
                screenOffElapsedMs = tenMinutesMs,
                idleElapsedMs = tenMinutesMs,
                connectedPeersCount = 2,
                isBackgroundSyncActive = false
            )
        )
        org.junit.Assert.assertTrue(
            com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
                isMeshEnabled = true,
                timeoutMinutes = 5,
                isScreenOn = true,
                screenOffElapsedMs = 0L,
                idleElapsedMs = tenMinutesMs,
                connectedPeersCount = 0,
                isBackgroundSyncActive = false
            )
        )
    }

    @Test
    fun `Smart P2P_STAR radio policy keeps connected spokes quiet and respects admin hunt and bulk transfers`() {
        val roleIdle = com.example.mesh.NearbyMeshManager.LocalStarRole.IDLE
        val roleSpoke = com.example.mesh.NearbyMeshManager.LocalStarRole.CONNECTED_SPOKE
        val roleHunt = com.example.mesh.NearbyMeshManager.LocalStarRole.SPOKE_HUNTING_ADMIN
        val roleDual = com.example.mesh.NearbyMeshManager.LocalStarRole.PEER_DUAL_ELECTION
        val roleAdmin = com.example.mesh.NearbyMeshManager.LocalStarRole.ADMIN_HUB
        val roleTempHub = com.example.mesh.NearbyMeshManager.LocalStarRole.TEMP_PEER_HUB

        // IDLE
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(false, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleIdle, 0, isAppForeground = true)
        )

        // CONNECTED_SPOKE stays completely quiet in fg and bg
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(false, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleSpoke, 1, isAppForeground = true)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(false, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleSpoke, 1, isAppForeground = false)
        )

        // SPOKE_HUNTING_ADMIN discovers only in foreground, never advertises
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(false, true),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleHunt, 0, isAppForeground = true)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(false, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleHunt, 0, isAppForeground = false)
        )

        // PEER_DUAL_ELECTION advertises always, discovers only in foreground & not bulk-busy
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, true),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleDual, 0, isAppForeground = true)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleDual, 0, isAppForeground = false)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(
                roleDual,
                0,
                isAppForeground = true,
                isBulkTransferActive = true
            )
        )

        // ADMIN_HUB advertises always, discovers only with 0 peers in foreground & not bulk-busy
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, true),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleAdmin, 0, isAppForeground = true)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleAdmin, 0, isAppForeground = false)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleAdmin, 1, isAppForeground = true)
        )
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(
                roleAdmin,
                0,
                isAppForeground = true,
                isBulkTransferActive = true
            )
        )

        // TEMP_PEER_HUB with a connected peer keeps advertising, stops discovery
        assertEquals(
            com.example.mesh.NearbyMeshManager.Companion.StarRadioTarget(true, false),
            com.example.mesh.NearbyMeshManager.computeStarRadioTarget(roleTempHub, 1, isAppForeground = true)
        )
    }

    @Test
    fun `shouldInitiateStarConnection obeys Star role and never flips on random tokens`() {
        val roleIdle = com.example.mesh.NearbyMeshManager.LocalStarRole.IDLE
        val roleHunt = com.example.mesh.NearbyMeshManager.LocalStarRole.SPOKE_HUNTING_ADMIN
        val roleDual = com.example.mesh.NearbyMeshManager.LocalStarRole.PEER_DUAL_ELECTION
        val roleSpoke = com.example.mesh.NearbyMeshManager.LocalStarRole.CONNECTED_SPOKE
        val roleAdmin = com.example.mesh.NearbyMeshManager.LocalStarRole.ADMIN_HUB
        val roleTempHub = com.example.mesh.NearbyMeshManager.LocalStarRole.TEMP_PEER_HUB

        // IDLE never initiates
        org.junit.Assert.assertFalse(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleIdle,
                localIsAdmin = false,
                localNodeToken = "0000aaaa",
                remoteRole = com.example.mesh.PeerNodeRole.ADMIN,
                remoteToken = "ffff9999",
                activeDirectPeersCount = 0
            )
        )

        // Admin vs Peer: Admin NEVER initiates regardless of token ordering; Peer ALWAYS initiates
        org.junit.Assert.assertFalse(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleAdmin,
                localIsAdmin = true,
                localNodeToken = "zzzz9999",
                remoteRole = com.example.mesh.PeerNodeRole.PEER,
                remoteToken = "0000aaaa",
                activeDirectPeersCount = 0
            )
        )
        org.junit.Assert.assertFalse(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleAdmin,
                localIsAdmin = true,
                localNodeToken = "0000aaaa",
                remoteRole = com.example.mesh.PeerNodeRole.PEER,
                remoteToken = "zzzz9999",
                activeDirectPeersCount = 0
            )
        )
        org.junit.Assert.assertTrue(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleHunt,
                localIsAdmin = false,
                localNodeToken = "zzzz9999",
                remoteRole = com.example.mesh.PeerNodeRole.ADMIN,
                remoteToken = "0000aaaa",
                activeDirectPeersCount = 0
            )
        )
        org.junit.Assert.assertTrue(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleHunt,
                localIsAdmin = false,
                localNodeToken = "0000aaaa",
                remoteRole = com.example.mesh.PeerNodeRole.ADMIN,
                remoteToken = "zzzz9999",
                activeDirectPeersCount = 0
            )
        )

        // Peer vs Peer: exact inverse of shouldBecomeStarHub (higher token = Hub/false, lower token = Spoke/true)
        val highHub = com.example.mesh.NearbyMeshManager.shouldBecomeStarHub(
            localIsAdmin = false,
            localNodeToken = "bbbb2222",
            remoteRole = com.example.mesh.PeerNodeRole.PEER,
            remoteToken = "aaaa1111"
        )
        val highInitiates = com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
            localRole = roleDual,
            localIsAdmin = false,
            localNodeToken = "bbbb2222",
            remoteRole = com.example.mesh.PeerNodeRole.PEER,
            remoteToken = "aaaa1111",
            activeDirectPeersCount = 0
        )
        val lowHub = com.example.mesh.NearbyMeshManager.shouldBecomeStarHub(
            localIsAdmin = false,
            localNodeToken = "aaaa1111",
            remoteRole = com.example.mesh.PeerNodeRole.PEER,
            remoteToken = "bbbb2222"
        )
        val lowInitiates = com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
            localRole = roleDual,
            localIsAdmin = false,
            localNodeToken = "aaaa1111",
            remoteRole = com.example.mesh.PeerNodeRole.PEER,
            remoteToken = "bbbb2222",
            activeDirectPeersCount = 0
        )
        assertEquals(!highHub, highInitiates)
        assertEquals(!lowHub, lowInitiates)
        org.junit.Assert.assertFalse(highInitiates)
        org.junit.Assert.assertTrue(lowInitiates)

        // Active CONNECTED_SPOKE, ADMIN_HUB, or TEMP_PEER_HUB with connected peers NEVER initiates
        org.junit.Assert.assertFalse(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleSpoke,
                localIsAdmin = false,
                localNodeToken = "0000aaaa",
                remoteRole = com.example.mesh.PeerNodeRole.ADMIN,
                remoteToken = "zzzz9999",
                activeDirectPeersCount = 1
            )
        )
        org.junit.Assert.assertFalse(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleAdmin,
                localIsAdmin = true,
                localNodeToken = "0000aaaa",
                remoteRole = com.example.mesh.PeerNodeRole.ADMIN,
                remoteToken = "zzzz9999",
                activeDirectPeersCount = 1
            )
        )
        org.junit.Assert.assertFalse(
            com.example.mesh.NearbyMeshManager.shouldInitiateStarConnection(
                localRole = roleTempHub,
                localIsAdmin = false,
                localNodeToken = "0000aaaa",
                remoteRole = com.example.mesh.PeerNodeRole.PEER,
                remoteToken = "zzzz9999",
                activeDirectPeersCount = 1
            )
        )
    }

    @Test
    fun arabicGuideNavArrow_keepsEnglishMenuPathFlowingRightToLeft() {
        val text = "من Advanced Settings \u200F←\u200F Keywords يمكنك"
        val bidi = java.text.Bidi(text, java.text.Bidi.DIRECTION_RIGHT_TO_LEFT)
        val runCount = bidi.runCount
        val logicalRuns = Array(runCount) { i ->
            text.substring(bidi.getRunStart(i), bidi.getRunLimit(i))
        }
        val levels = ByteArray(runCount) { i -> bidi.getRunLevel(i).toByte() }
        java.text.Bidi.reorderVisually(levels, 0, logicalRuns, 0, runCount)

        assertEquals(
            listOf(" يمكنك", "Keywords", " \u200F←\u200F ", "Advanced Settings", "من "),
            logicalRuns.toList()
        )
    }

    @Test
    fun githubAppUpdater_splitsBilingualReleaseNotesAndCategorizesSections() {
        // 1. Explicit ---ar--- marker
        val explicit = """
            ## English
            ### New Features
            - Added **bilingual** update sheet
            ### Bug Fixes
            - Fixed `P2P_STAR` retry loop
            ---ar---
            ## العربية
            ### ميزات جديدة
            - إضافة نافذة تحديث ثنائية اللغة
            ### إصلاحات
            - إصلاح مشكلة إعادة الاتصال
        """.trimIndent()
        val splitExplicit = com.example.util.GitHubAppUpdater.splitBilingualReleaseNotes(explicit)
        org.junit.Assert.assertTrue(splitExplicit.hasArabicSection)
        org.junit.Assert.assertTrue(splitExplicit.english.contains("Added **bilingual** update sheet"))
        org.junit.Assert.assertFalse(splitExplicit.english.contains("## English"))
        org.junit.Assert.assertTrue(splitExplicit.arabic.contains("إضافة نافذة تحديث ثنائية اللغة"))
        org.junit.Assert.assertFalse(splitExplicit.arabic.contains("## العربية"))

        val enSections = com.example.util.GitHubAppUpdater.parseReleaseNoteSections(splitExplicit.english)
        assertEquals(2, enSections.size)
        assertEquals(com.example.util.ReleaseNoteCategory.NEW_FEATURES, enSections[0].category)
        assertEquals(listOf("Added **bilingual** update sheet"), enSections[0].items)
        assertEquals(com.example.util.ReleaseNoteCategory.BUG_FIXES, enSections[1].category)
        assertEquals(listOf("Fixed `P2P_STAR` retry loop"), enSections[1].items)

        val arSections = com.example.util.GitHubAppUpdater.parseReleaseNoteSections(splitExplicit.arabic)
        assertEquals(2, arSections.size)
        assertEquals(com.example.util.ReleaseNoteCategory.NEW_FEATURES, arSections[0].category)
        assertEquals(com.example.util.ReleaseNoteCategory.BUG_FIXES, arSections[1].category)

        // 2. ## العربية heading split without explicit marker
        val headingSplit = com.example.util.GitHubAppUpdater.splitBilingualReleaseNotes(
            """
            ### Improvements
            - Faster startup
            ## العربية
            ### تحسينات
            - بدء تشغيل أسرع
            """.trimIndent()
        )
        org.junit.Assert.assertTrue(headingSplit.hasArabicSection)
        assertEquals(
            com.example.util.ReleaseNoteCategory.IMPROVEMENTS,
            com.example.util.GitHubAppUpdater.parseReleaseNoteSections(headingSplit.arabic).first().category
        )

        // 3. Horizontal rule separating English from Arabic
        val ruleSplit = com.example.util.GitHubAppUpdater.splitBilingualReleaseNotes(
            """
            ### Security
            - Better PIN check
            ---
            ### الحماية
            - تحسين التحقق من الرمز
            """.trimIndent()
        )
        org.junit.Assert.assertTrue(ruleSplit.hasArabicSection)
        assertEquals(
            com.example.util.ReleaseNoteCategory.SECURITY,
            com.example.util.GitHubAppUpdater.parseReleaseNoteSections(ruleSplit.english).first().category
        )
        assertEquals(
            com.example.util.ReleaseNoteCategory.SECURITY,
            com.example.util.GitHubAppUpdater.parseReleaseNoteSections(ruleSplit.arabic).first().category
        )

        // 4. English-only notes fallback
        val englishOnly = com.example.util.GitHubAppUpdater.splitBilingualReleaseNotes(
            "- Minor UI polish\n- Faster sync"
        )
        org.junit.Assert.assertFalse(englishOnly.hasArabicSection)
        val untitledSections = com.example.util.GitHubAppUpdater.parseReleaseNoteSections(englishOnly.english)
        assertEquals(1, untitledSections.size)
        assertEquals("", untitledSections[0].title)
        assertEquals(listOf("Minor UI polish", "Faster sync"), untitledSections[0].items)
    }
}
