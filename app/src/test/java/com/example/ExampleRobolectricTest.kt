package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    val expected = if (BuildConfig.DEBUG) "Cashier POS Debug" else "Cashier POS"
    assertEquals(expected, appName)
  }

  @Test
  fun `shared barcode payload serialization round-trip`() {
    val payload = com.example.mesh.SharedBarcodePayload(
      barcode = "1234567890128",
      name = "Test Milk 1L",
      price = "1500",
      notes = "Fresh dairy",
      categoryName = "Dairy",
      senderDeviceName = "Register 1",
      timestamp = 1700000000000L
    )

    val jsonStr = payload.toJson()
    org.junit.Assert.assertTrue(jsonStr.contains("1234567890128"))
    org.junit.Assert.assertTrue(jsonStr.contains("Test Milk 1L"))

    val parsed = com.example.mesh.SharedBarcodePayload.fromJson(jsonStr)
    org.junit.Assert.assertNotNull(parsed)
    assertEquals("1234567890128", parsed?.barcode)
    assertEquals("Test Milk 1L", parsed?.name)
    assertEquals("1500", parsed?.price)
    assertEquals("Fresh dairy", parsed?.notes)
    assertEquals("Dairy", parsed?.categoryName)
    assertEquals("Register 1", parsed?.senderDeviceName)
    assertEquals(1700000000000L, parsed?.timestamp)
  }

  @Test
  fun `nearby mesh manager default device name is valid length`() {
    val defaultName = com.example.mesh.NearbyMeshManager.getDefaultDeviceName()
    org.junit.Assert.assertTrue(defaultName.isNotBlank())
    org.junit.Assert.assertNotNull(com.example.mesh.NearbyMeshManager.validateDeviceName(defaultName))
  }

  @Test
  fun `github app updater parses release json and ignores drafts and prereleases`() {
    val validJson = """
      {
        "tag_name": "v2.8.0",
        "draft": false,
        "prerelease": false,
        "body": "Bug fixes",
        "html_url": "https://github.com/Mohaimen00/CashierPos/releases/tag/v2.8.0",
        "assets": [
          {
            "name": "CashierPos-v2.8.0.apk",
            "size": 1234567,
            "browser_download_url": "https://github.com/Mohaimen00/CashierPos/releases/download/v2.8.0/CashierPos-v2.8.0.apk"
          }
        ]
      }
    """.trimIndent()
    val parsed = com.example.util.GitHubAppUpdater.parseLatestReleaseJson(validJson)
    org.junit.Assert.assertNotNull(parsed)
    assertEquals("v2.8.0", parsed?.tagName)
    assertEquals("2.8.0", parsed?.versionName)
    assertEquals("CashierPos-v2.8.0.apk", parsed?.apkFileName)
    assertEquals(1234567L, parsed?.apkSizeBytes)

    val draftJson = validJson.replace("\"draft\": false", "\"draft\": true")
    org.junit.Assert.assertNull(com.example.util.GitHubAppUpdater.parseLatestReleaseJson(draftJson))
    val preJson = validJson.replace("\"prerelease\": false", "\"prerelease\": true")
    org.junit.Assert.assertNull(com.example.util.GitHubAppUpdater.parseLatestReleaseJson(preJson))
  }

  @Test
  fun `github app updater release info round trip serialization handles invalid input`() {
    val original = com.example.util.GitHubReleaseInfo(
      tagName = "v2.8.0",
      versionName = "2.8.0",
      releaseNotes = "Bug fixes & improvements",
      apkDownloadUrl = "https://github.com/Mohaimen00/CashierPos/releases/download/v2.8.0/app.apk",
      apkFileName = "app.apk",
      apkSizeBytes = 12345678L,
      htmlUrl = "https://github.com/Mohaimen00/CashierPos/releases/tag/v2.8.0"
    )
    val json = com.example.util.GitHubAppUpdater.serializeReleaseInfo(original)
    val decoded = com.example.util.GitHubAppUpdater.deserializeReleaseInfo(json)
    assertEquals(original, decoded)

    val noApk = original.copy(apkDownloadUrl = null)
    val decodedNoApk = com.example.util.GitHubAppUpdater.deserializeReleaseInfo(
      com.example.util.GitHubAppUpdater.serializeReleaseInfo(noApk)
    )
    assertEquals(noApk, decodedNoApk)

    org.junit.Assert.assertNull(com.example.util.GitHubAppUpdater.deserializeReleaseInfo(null))
    org.junit.Assert.assertNull(com.example.util.GitHubAppUpdater.deserializeReleaseInfo("   "))
    org.junit.Assert.assertNull(com.example.util.GitHubAppUpdater.deserializeReleaseInfo("{not json"))
    org.junit.Assert.assertNull(com.example.util.GitHubAppUpdater.deserializeReleaseInfo("""{"tagName":""}"""))
  }

  @Test
  fun `restricted shared barcode payload serialization preserves no-save and screenshot restriction`() {
    val restrictedPayload = com.example.mesh.SharedBarcodePayload(
      barcode = "9876543210987",
      name = "Restricted Admin Item",
      senderDeviceName = "Admin Register",
      restrictSavingAndScreenshots = true
    )

    val jsonStr = restrictedPayload.toJson()
    val parsed = com.example.mesh.SharedBarcodePayload.fromJson(jsonStr)
    org.junit.Assert.assertNotNull(parsed)
    assertEquals("9876543210987", parsed?.barcode)
    assertEquals(true, parsed?.restrictSavingAndScreenshots)
  }

  @Test
  fun `differential catalog sync compares strictly by barcode number and keeps receiver extras`() {
    val senderBarcodes = listOf(" 111111 ", "222222", "333333", "222222")
    val receiverBarcodes = listOf("111111", "999999_receiver_only")

    val missing = com.example.mesh.NearbyMeshManager.computeMissingBarcodes(
      senderBarcodes = senderBarcodes,
      receiverBarcodes = receiverBarcodes
    )

    assertEquals(listOf("222222", "333333"), missing)
  }

  @Test
  fun `unified sync staging discards incomplete session on connection drop and promotes complete session`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager.getInstance(context)
    val prefix = com.example.mesh.NearbyMeshManager.SYNC_PAYLOAD_PREFIX

    manager.setLocalCatalogItemsProvider { emptyList() }
    manager.setLocalCategoriesProvider { emptyList() }
    manager.setLocalKeywordGroupsProvider { emptyList() }

    // 1. Start a 2-item session and drop connection after only 1 chunk -> must not create an offer
    val beginInterrupted = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_BEGIN_STAGING")
      put("sessionId", "session_interrupted")
      put("senderDeviceName", "Register A")
      put("totalItems", 2)
      put("fieldSelection", com.example.mesh.UnifiedSyncFieldSelection().toJson())
      put("categories", org.json.JSONArray())
      put("keywordGroups", org.json.JSONArray())
    }
    manager.handleIncomingCatalogSyncMessage("ep1", "$prefix$beginInterrupted")

    val item0 = com.example.mesh.CatalogSyncItemPayload(
      barcode = "50001",
      name = "Tea",
      category = "Drinks",
      price = "1000"
    )
    val chunk0 = manager.buildSafeSyncChunkJson("session_interrupted", 0, 2, item0)
    manager.handleIncomingCatalogSyncMessage("ep1", "$prefix$chunk0")

    // Simulate connection failure before chunk 1 arrives
    manager.handlePeerDisconnectedForCatalogSync("ep1", "Register A")

    // Even if a stray commit arrives, staging was safely discarded
    val commitInterrupted = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_COMMIT_OFFER")
      put("sessionId", "session_interrupted")
      put("senderDeviceName", "Register A")
      put("totalItems", 2)
    }
    manager.handleIncomingCatalogSyncMessage("ep1", "$prefix$commitInterrupted")
    org.junit.Assert.assertTrue(
      manager.pendingUnifiedSyncOffers.value.none { it.sessionId == "session_interrupted" }
    )

    // 2. Complete a 1-item session -> must promote to pendingUnifiedSyncOffers
    val beginComplete = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_BEGIN_STAGING")
      put("sessionId", "session_complete")
      put("senderDeviceName", "Register B")
      put("totalItems", 1)
      put("fieldSelection", com.example.mesh.UnifiedSyncFieldSelection().toJson())
      put("categories", org.json.JSONArray())
      put("keywordGroups", org.json.JSONArray())
    }
    manager.handleIncomingCatalogSyncMessage("ep2", "$prefix$beginComplete")
    val chunkComplete = manager.buildSafeSyncChunkJson("session_complete", 0, 1, item0)
    manager.handleIncomingCatalogSyncMessage("ep2", "$prefix$chunkComplete")
    val commitComplete = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_COMMIT_OFFER")
      put("sessionId", "session_complete")
      put("senderDeviceName", "Register B")
      put("totalItems", 1)
    }
    manager.handleIncomingCatalogSyncMessage("ep2", "$prefix$commitComplete")

    val offer = manager.pendingUnifiedSyncOffers.value.firstOrNull { it.sessionId == "session_complete" }
    org.junit.Assert.assertNotNull(offer)
    assertEquals(1, offer?.itemCandidates?.size)
    assertEquals("50001", offer?.itemCandidates?.first()?.barcode)
    manager.dismissUnifiedSyncOffer("session_complete")
  }

  @Test
  fun `peer endpoint identity parses clean display name and node token`() {
    val (cleanName, token) = com.example.mesh.NearbyMeshManager.parsePeerEndpointIdentity("Register Counter 1::a1b2c3d4")
    assertEquals("Register Counter 1", cleanName)
    assertEquals("a1b2c3d4", token)

    val (cleanLegacy, legacyToken) = com.example.mesh.NearbyMeshManager.parsePeerEndpointIdentity("Legacy Register")
    assertEquals("Legacy Register", cleanLegacy)
    org.junit.Assert.assertNull(legacyToken)
  }

  @Test
  fun `isSelfEndpointIdentity accurately identifies self advertisements and rejects self loopback`() {
    val isSelfWithMatchingToken = com.example.mesh.NearbyMeshManager.isSelfEndpointIdentity(
      localDisplayName = "Register 1",
      localNodeToken = "token_xyz",
      rawEndpointName = "Any Name::token_xyz"
    )
    org.junit.Assert.assertTrue(isSelfWithMatchingToken)

    val isOtherWithDifferentToken = com.example.mesh.NearbyMeshManager.isSelfEndpointIdentity(
      localDisplayName = "Register 1",
      localNodeToken = "token_xyz",
      rawEndpointName = "Register 1::token_abc"
    )
    org.junit.Assert.assertFalse(isOtherWithDifferentToken)

    val isSelfMatchingLegacyName = com.example.mesh.NearbyMeshManager.isSelfEndpointIdentity(
      localDisplayName = "Register 1",
      localNodeToken = "token_xyz",
      rawEndpointName = "Register 1"
    )
    org.junit.Assert.assertTrue(isSelfMatchingLegacyName)
  }

  @Test
  fun `received beam history caps at 15 items and drops oldest items`() {
    val manager = com.example.mesh.NearbyMeshManager.getInstance(ApplicationProvider.getApplicationContext())
    manager.clearReceivedBeamHistory()
    assertEquals(0, manager.receivedBeamHistory.value.size)

    for (i in 1..20) {
      val payload = com.example.mesh.SharedBarcodePayload(
        barcode = "BARCODE_$i",
        name = "Item $i",
        price = "1000",
        notes = "Note $i",
        categoryName = "General",
        senderDeviceName = "Sender Register",
        timestamp = 10000L + i,
        payloadId = "id_$i"
      )
      manager.handleIncomingBarcodePayloadForTesting(payload)
    }

    val history = manager.receivedBeamHistory.value
    assertEquals(15, history.size)
    // Newest item must be BARCODE_20 at index 0
    assertEquals("BARCODE_20", history.first().barcode)
    // Oldest item remaining must be BARCODE_6
    assertEquals("BARCODE_6", history.last().barcode)
    // Older items 1 to 5 must have been deleted
    org.junit.Assert.assertTrue(history.none { it.barcode == "BARCODE_1" })
    org.junit.Assert.assertTrue(history.none { it.barcode == "BARCODE_5" })

    manager.clearReceivedBeamHistory()
  }

  @Test
  fun `setAppForegroundState correctly updates manager state without crashing`() {
    val manager = com.example.mesh.NearbyMeshManager.getInstance(ApplicationProvider.getApplicationContext())
    manager.setAppForegroundState(false)
    manager.setAppForegroundState(true)
    org.junit.Assert.assertNotNull(manager)
  }

  @Test
  fun `barcode stability verifier requires multi-frame match over 400ms and rejects transient misreads`() {
    val verifier = com.example.util.BarcodeDecoderUtil.BarcodeStabilityVerifier(
      requiredDurationMs = 400L,
      requiredMatches = 2,
      maxFrameGapMs = 450L
    )

    // Frame 1 at t=1000ms: transient blurry read "111999" -> must NOT confirm immediately
    val firstRead = verifier.onFrameDecoded("111999", nowMs = 1000L)
    assertEquals("111999", firstRead.candidateCode)
    assertEquals(1, firstRead.matchCount)
    org.junit.Assert.assertFalse(firstRead.isConfirmed)

    // Frame 2 at t=1100ms: camera focuses on real barcode "6291000000123" -> resets lock to new code
    val switchedRead = verifier.onFrameDecoded("6291000000123", nowMs = 1100L)
    assertEquals("6291000000123", switchedRead.candidateCode)
    assertEquals(1, switchedRead.matchCount)
    org.junit.Assert.assertFalse(switchedRead.isConfirmed)

    // Frame 3 at t=1300ms (200ms elapsed on new code): matches, but 200ms < 400ms -> still verifying
    val midRead = verifier.onFrameDecoded("6291000000123", nowMs = 1300L)
    assertEquals("6291000000123", midRead.candidateCode)
    assertEquals(2, midRead.matchCount)
    org.junit.Assert.assertFalse(midRead.isConfirmed)
    org.junit.Assert.assertTrue(midRead.progress > 0.22f && midRead.progress < 1f)

    // Frame 4 at t=1510ms (410ms elapsed >= 400ms, 3 matches >= 2) -> confirmed!
    val confirmedRead = verifier.onFrameDecoded("6291000000123", nowMs = 1510L)
    assertEquals("6291000000123", confirmedRead.candidateCode)
    assertEquals(3, confirmedRead.matchCount)
    org.junit.Assert.assertTrue(confirmedRead.isConfirmed)
    assertEquals(1f, confirmedRead.progress, 0.001f)

    // Stale frame gap (>450ms) resets candidate cleanly
    org.junit.Assert.assertTrue(verifier.resetIfStale(nowMs = 2100L))
    org.junit.Assert.assertNull(verifier.candidateCode)
  }

  @Test
  fun `barcode encoder and fuzzy search highlight caches return consistent cached results`() {
    val runsFirst = com.example.util.BarcodeEncoder.encodeRuns("6291000000123")
    val runsSecond = com.example.util.BarcodeEncoder.encodeRuns("6291000000123")
    org.junit.Assert.assertSame(runsFirst, runsSecond)
    org.junit.Assert.assertTrue(runsFirst.totalModules > 0)

    val highlightsFirst = com.example.util.FuzzySearchEngine.findHighlightRanges("Fresh Milk 1L", "Milk", maxTypoChars = 2)
    val highlightsSecond = com.example.util.FuzzySearchEngine.findHighlightRanges("Fresh Milk 1L", "Milk", maxTypoChars = 2)
    org.junit.Assert.assertSame(highlightsFirst, highlightsSecond)
    org.junit.Assert.assertFalse(highlightsFirst.isEmpty())

    val manager = com.example.mesh.NearbyMeshManager.getInstance(ApplicationProvider.getApplicationContext())
    manager.wakeAndBoostConnections()
  }

  @Test
  fun `keyword groups match equivalent words bidirectionally with prefix and typo tolerance and highlight matched item words`() {
    val items = listOf(
      com.example.data.BarcodeItem(
        id = 1L,
        barcode = "111222333",
        name = "Pepsi 330ml Can",
        category = "Drinks",
        imagePath = "",
        featureVectorCsv = "",
        createdAt = 1000L
      ),
      com.example.data.BarcodeItem(
        id = 2L,
        barcode = "444555666",
        name = "Fresh Milk 1L",
        category = "Dairy",
        imagePath = "",
        featureVectorCsv = "",
        createdAt = 2000L
      )
    )

    val groups = listOf(
      com.example.util.KeywordGroup(id = "g1", words = listOf("pepsi", "cola", "بيبسي")),
      com.example.util.KeywordGroup(id = "g2", words = listOf("milk", "حليب", "لبن"))
    )

    // 1. Item labeled "Pepsi 330ml Can" (X) found when user types "cola" or "بيبسي" (Y)
    val colaResults = com.example.util.FuzzySearchEngine.search(
      items = items,
      rawQuery = "cola",
      maxTypoChars = 1,
      keywordGroups = groups
    )
    assertEquals(1, colaResults.size)
    assertEquals("Pepsi 330ml Can", colaResults.first().item.name)

    val arabicResults = com.example.util.FuzzySearchEngine.search(
      items = items,
      rawQuery = "بيبسي",
      maxTypoChars = 1,
      keywordGroups = groups
    )
    assertEquals(1, arabicResults.size)
    assertEquals("Pepsi 330ml Can", arabicResults.first().item.name)

    // 2. Typo & prefix tolerance on keyword group members ("col" prefix or "coka" 1-char typo for "cola")
    val typoResults = com.example.util.FuzzySearchEngine.search(
      items = items,
      rawQuery = "coka",
      maxTypoChars = 1,
      keywordGroups = groups
    )
    assertEquals(1, typoResults.size)
    assertEquals("Pepsi 330ml Can", typoResults.first().item.name)

    // 3. Highlighting highlights "Pepsi" (0 until 5) on "Pepsi 330ml Can" when user searched "cola"
    val highlightRanges = com.example.util.FuzzySearchEngine.findHighlightRanges(
      originalText = "Pepsi 330ml Can",
      rawQuery = "cola",
      maxTypoChars = 1,
      keywordGroups = groups
    )
    org.junit.Assert.assertFalse(highlightRanges.isEmpty())
    assertEquals(0 until 5, highlightRanges.first())
  }

  @Test
  fun `view model creates updates and deletes keyword groups and persists them`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.ui.PosViewModel(app)

    // Clear any existing groups first
    for (g in vm.keywordGroups.value) {
      vm.deleteKeywordGroup(g.id)
    }

    vm.createKeywordGroup(listOf("pepsi, cola", "بيبسي"))
    val createdGroups = vm.keywordGroups.value
    assertEquals(1, createdGroups.size)
    assertEquals(listOf("pepsi", "cola", "بيبسي"), createdGroups.first().words)

    val groupId = createdGroups.first().id
    vm.addWordsToKeywordGroup(groupId, listOf("soda"))
    assertEquals(listOf("pepsi", "cola", "بيبسي", "soda"), vm.keywordGroups.value.first().words)

    vm.removeWordFromKeywordGroup(groupId, "cola")
    assertEquals(listOf("pepsi", "بيبسي", "soda"), vm.keywordGroups.value.first().words)

    vm.deleteKeywordGroup(groupId)
    org.junit.Assert.assertTrue(vm.keywordGroups.value.isEmpty())
  }

  @Test
  fun `view model atomically updates keyword group ignoring empty list and bulk deletes selected groups`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.ui.PosViewModel(app)

    for (g in vm.keywordGroups.value) {
      vm.deleteKeywordGroup(g.id)
    }

    vm.createKeywordGroup(listOf("milk", "dairy"))
    vm.createKeywordGroup(listOf("water", "ماء"))
    vm.createKeywordGroup(listOf("tea", "شاي"))
    assertEquals(3, vm.keywordGroups.value.size)

    val waterGroup = vm.keywordGroups.value.first { it.words.contains("water") }
    val milkGroup = vm.keywordGroups.value.first { it.words.contains("milk") }
    val teaGroup = vm.keywordGroups.value.first { it.words.contains("tea") }

    // Atomic update replaces words and deduplicates (case-insensitive)
    vm.updateKeywordGroup(waterGroup.id, listOf("water", "WATER", "mineral, ماء", "مياه"))
    assertEquals(
      listOf("water", "mineral", "ماء", "مياه"),
      vm.keywordGroups.value.first { it.id == waterGroup.id }.words
    )

    // Empty update is ignored (Save is disabled when empty in UI)
    vm.updateKeywordGroup(waterGroup.id, listOf("  ", ","))
    assertEquals(
      listOf("water", "mineral", "ماء", "مياه"),
      vm.keywordGroups.value.first { it.id == waterGroup.id }.words
    )

    // Bulk delete removes only the selected IDs and preserves remaining groups
    vm.deleteKeywordGroups(setOf(milkGroup.id, teaGroup.id))
    assertEquals(listOf(waterGroup.id), vm.keywordGroups.value.map { it.id })

    // Cleanup
    vm.deleteKeywordGroups(setOf(waterGroup.id))
    org.junit.Assert.assertTrue(vm.keywordGroups.value.isEmpty())
  }

  @Test
  fun `multiple incoming beamed barcodes are ordered by sent timestamp and preserved when mesh stops`() {
    assertEquals("Warm Graphite", com.example.ui.theme.AppThemePreset.GRAPHITE.label)

    val manager = com.example.mesh.NearbyMeshManager.getInstance(ApplicationProvider.getApplicationContext())
    manager.clearPendingIncomingQueue()
    manager.clearReceivedBeamHistory()

    val secondSent = com.example.mesh.SharedBarcodePayload(
      barcode = "222000222",
      name = "Second Sent Item",
      senderDeviceName = "Register 2",
      timestamp = 2000L,
      payloadId = "beam_p2"
    )
    val firstSent = com.example.mesh.SharedBarcodePayload(
      barcode = "111000111",
      name = "First Sent Item",
      senderDeviceName = "Register 2",
      timestamp = 1000L,
      payloadId = "beam_p1"
    )
    val thirdSent = com.example.mesh.SharedBarcodePayload(
      barcode = "333000333",
      name = "Third Sent Item",
      senderDeviceName = "Register 2",
      timestamp = 3000L,
      payloadId = "beam_p3"
    )

    manager.enqueueAndRecordIncomingPayload(secondSent, requireMeshActive = false)
    manager.enqueueAndRecordIncomingPayload(firstSent, requireMeshActive = false)
    manager.enqueueAndRecordIncomingPayload(thirdSent, requireMeshActive = false)

    // Even if mesh stops while screen is off, pending incoming queue must be preserved in sent order
    manager.stopMesh()

    val queued = manager.pendingIncomingQueue.value
    assertEquals(3, queued.size)
    assertEquals(listOf("111000111", "222000222", "333000333"), queued.map { it.barcode })

    // Removing the middle item leaves 1st and 3rd in order
    manager.removePendingIncomingPayload(secondSent)
    assertEquals(listOf("111000111", "333000333"), manager.pendingIncomingQueue.value.map { it.barcode })

    manager.clearPendingIncomingQueue()
    org.junit.Assert.assertTrue(manager.pendingIncomingQueue.value.isEmpty())
    manager.clearReceivedBeamHistory()
  }

  @Test
  fun `many keyword groups remain accessible to the end and support adding words to tail groups`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.ui.PosViewModel(app)

    for (g in vm.keywordGroups.value) {
      vm.deleteKeywordGroup(g.id)
    }

    for (i in 1..15) {
      vm.createKeywordGroup(listOf("term_${i}_a", "term_${i}_b"))
    }

    val allGroups = vm.keywordGroups.value
    assertEquals(15, allGroups.size)

    // The very last group at the end of the list (created first) is reachable and supports adding words
    val tailGroup = allGroups.last()
    assertEquals(listOf("term_1_a", "term_1_b"), tailGroup.words)

    vm.addWordsToKeywordGroup(tailGroup.id, listOf("term_1_c"))
    val updatedTail = vm.keywordGroups.value.last()
    assertEquals(listOf("term_1_a", "term_1_b", "term_1_c"), updatedTail.words)

    for (g in vm.keywordGroups.value) {
      vm.deleteKeywordGroup(g.id)
    }
  }

  @Test
  fun `mesh rooms support peer room managed store pin verification code rotation ban sync and signed maintenance`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager.getInstance(context)
    manager.leaveCurrentRoom()

    // 1. Fresh install opens in NONE mode with no activation lock
    assertEquals(com.example.mesh.MeshRoomMode.NONE, manager.roomConfig.value.mode)
    org.junit.Assert.assertFalse(manager.isLocalAdminMode.value)

    // 2. Peer room creation generates valid 12-char code with no admin privileges
    val peerCfg = manager.createPeerRoom()
    assertEquals(com.example.mesh.MeshRoomMode.PEER_GROUP, peerCfg.mode)
    org.junit.Assert.assertTrue(com.example.mesh.MeshRoomSecurity.isValidRoomCode(peerCfg.roomCode))
    org.junit.Assert.assertFalse(manager.isLocalAdminMode.value)

    // 3. Managed store creation sets local Admin PIN, generates ECDSA keypair, and supports rotation
    val storeRes = manager.createManagedStore("5294")
    org.junit.Assert.assertTrue(storeRes.isSuccess)
    val initialStore = storeRes.getOrThrow()
    org.junit.Assert.assertTrue(manager.isLocalAdminMode.value)
    org.junit.Assert.assertTrue(manager.verifyLocalAdminPin("5294"))
    org.junit.Assert.assertFalse(manager.verifyLocalAdminPin("0000"))

    val originalCode = initialStore.roomCode
    val originalPub = initialStore.adminPublicKeyB64
    val originalPriv = initialStore.adminPrivateKeyB64
    org.junit.Assert.assertTrue(manager.rotateStoreCode())
    val rotatedStore = manager.roomConfig.value
    org.junit.Assert.assertNotEquals(originalCode, rotatedStore.roomCode)
    assertEquals(originalPub, rotatedStore.adminPublicKeyB64)
    assertEquals(2L, rotatedStore.keyVersion)

    // 4. First-time join tracking & Ban/Unban
    val (firstPeer, isFirstJoin) = manager.recordOrUpdateKnownMeshPeer(
      endpointId = "ep_reg_2",
      cleanPeerName = "Counter 2",
      peerNodeToken = "tok_reg2",
      isOnline = true
    )
    org.junit.Assert.assertTrue(isFirstJoin)
    val (_, isSecondJoin) = manager.recordOrUpdateKnownMeshPeer(
      endpointId = "ep_reg_2",
      cleanPeerName = "Counter 2",
      peerNodeToken = "tok_reg2",
      isOnline = true
    )
    org.junit.Assert.assertFalse(isSecondJoin)
    org.junit.Assert.assertFalse(firstPeer.isBanned)

    manager.setPeerBanned("tok_reg2", true)
    org.junit.Assert.assertTrue(manager.isPeerTokenOrNameBanned("Counter 2", "tok_reg2"))

    val banSyncWire = manager.buildSignedBanSyncPayload()
    org.junit.Assert.assertNotNull(banSyncWire)
    manager.setPeerBanned("tok_reg2", false)
    org.junit.Assert.assertFalse(manager.isPeerTokenOrNameBanned("Counter 2", "tok_reg2"))
    // Tampered ban sync rejected
    org.junit.Assert.assertFalse(manager.handleIncomingAdminBanSync(banSyncWire!!.replace("Counter 2", "Evil Reg")))

    // 5. Signed maintenance command execution & Last-Write-Wins conflict safety
    val executedBarcodes = mutableListOf<String>()
    manager.onExecuteMaintenanceCommand = { cmd ->
      executedBarcodes.add(cmd.targetBarcode)
      true
    }
    val unsignedCmd = com.example.mesh.AdminMaintenanceCommand(
      commandId = "cmd_unsigned",
      type = com.example.mesh.MaintenanceCommandType.DELETE,
      targetBarcode = "111222333",
      senderAdminName = "Admin",
      timestamp = 2000L
    )
    val newerBase = unsignedCmd.copy(commandId = "cmd_newer")
    val newerSig = com.example.mesh.MeshRoomSecurity.signWithAdminKey(
      originalPriv,
      newerBase.canonicalSigningPayload()
    )
    val newerSigned = newerBase.copy(signatureB64 = newerSig)

    // Unsigned command must be rejected
    manager.handleIncomingMaintenanceCommandForTesting(
      "ep_admin",
      "${com.example.mesh.NearbyMeshManager.MAINTENANCE_COMMAND_PREFIX}${unsignedCmd.toJson()}"
    )
    kotlinx.coroutines.delay(150L)
    org.junit.Assert.assertTrue(executedBarcodes.isEmpty())

    // Properly signed command executes
    manager.handleIncomingMaintenanceCommandForTesting(
      "ep_admin",
      "${com.example.mesh.NearbyMeshManager.MAINTENANCE_COMMAND_PREFIX}${newerSigned.toJson()}"
    )
    kotlinx.coroutines.delay(150L)
    assertEquals(listOf("111222333"), executedBarcodes)

    // Older signed command targeting same barcode is skipped (Last-Write-Wins)
    val olderBase = unsignedCmd.copy(commandId = "cmd_older", timestamp = 1000L)
    val olderSigned = olderBase.copy(
      signatureB64 = com.example.mesh.MeshRoomSecurity.signWithAdminKey(
        originalPriv,
        olderBase.canonicalSigningPayload()
      )
    )
    manager.handleIncomingMaintenanceCommandForTesting(
      "ep_admin",
      "${com.example.mesh.NearbyMeshManager.MAINTENANCE_COMMAND_PREFIX}${olderSigned.toJson()}"
    )
    kotlinx.coroutines.delay(150L)
    assertEquals(listOf("111222333"), executedBarcodes)

    manager.leaveCurrentRoom()
  }

  @Test
  fun `instant checksum confirmation for EAN13 UPCA and QR vs 2-frame fallback and colored barcode decoding`() {
    // 1. Valid EAN-13 ("4006381333931") confirms INSTANTLY on frame 1
    org.junit.Assert.assertTrue(com.example.util.BarcodeDecoderUtil.hasValidGs1Checksum("4006381333931"))
    val eanVerifier = com.example.util.BarcodeDecoderUtil.BarcodeStabilityVerifier()
    val eanFrame1 = eanVerifier.onFrameDecoded(
      rawCode = "4006381333931",
      nowMs = 1000L,
      format = com.google.zxing.BarcodeFormat.EAN_13
    )
    org.junit.Assert.assertTrue(eanFrame1.isConfirmed)
    assertEquals(1f, eanFrame1.progress, 0.001f)

    // 2. Valid UPC-A ("036000291452") confirms INSTANTLY on frame 1 even without explicit format
    org.junit.Assert.assertTrue(com.example.util.BarcodeDecoderUtil.hasValidGs1Checksum("036000291452"))
    val upcVerifier = com.example.util.BarcodeDecoderUtil.BarcodeStabilityVerifier()
    val upcFrame1 = upcVerifier.onFrameDecoded(
      rawCode = "036000291452",
      nowMs = 2000L,
      format = null
    )
    org.junit.Assert.assertTrue(upcFrame1.isConfirmed)

    // 3. 2D QR_CODE confirms INSTANTLY on frame 1 due to Reed-Solomon ECC
    val qrVerifier = com.example.util.BarcodeDecoderUtil.BarcodeStabilityVerifier()
    val qrFrame1 = qrVerifier.onFrameDecoded(
      rawCode = "CPOS_PEER_V1:K7P2-M9XQ-4V8N",
      nowMs = 3000L,
      format = com.google.zxing.BarcodeFormat.QR_CODE
    )
    org.junit.Assert.assertTrue(qrFrame1.isConfirmed)

    // 4. Non-checksummed 1D code (e.g. arbitrary Code-39 "SKU-991A") uses fast 2-frame confirmation
    val code39Verifier = com.example.util.BarcodeDecoderUtil.BarcodeStabilityVerifier()
    val c39Frame1 = code39Verifier.onFrameDecoded(
      rawCode = "SKU-991A",
      nowMs = 4000L,
      format = com.google.zxing.BarcodeFormat.CODE_39
    )
    org.junit.Assert.assertFalse(c39Frame1.isConfirmed)
    val c39Frame2 = code39Verifier.onFrameDecoded(
      rawCode = "SKU-991A",
      nowMs = 4050L,
      format = com.google.zxing.BarcodeFormat.CODE_39
    )
    org.junit.Assert.assertTrue(c39Frame2.isConfirmed)

    // 5. Colored barcode decoding: generate an EAN-13 barcode with isoluminant red/cyan colors
    val writer = com.google.zxing.oned.EAN13Writer()
    val bitMatrix = writer.encode("4006381333931", com.google.zxing.BarcodeFormat.EAN_13, 420, 160)
    val width = bitMatrix.width
    val height = bitMatrix.height
    val coloredBmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val barColor = android.graphics.Color.rgb(240, 20, 40)     // Bright Red bars
    val spaceColor = android.graphics.Color.rgb(20, 140, 220) // Cyan-Blue background (similar luma)
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      for (x in 0 until width) {
        pixels[y * width + x] = if (bitMatrix.get(x, y)) barColor else spaceColor
      }
    }
    coloredBmp.setPixels(pixels, 0, width, 0, 0, width, height)

    val decodedColored = com.example.util.BarcodeDecoderUtil.decodeWithZxingBitmapResult(coloredBmp)
    org.junit.Assert.assertNotNull(decodedColored)
    assertEquals("4006381333931", decodedColored?.text)
    assertEquals(com.google.zxing.BarcodeFormat.EAN_13, decodedColored?.format)
  }

  @Test
  fun `scan stats sync retains all barcoded events including uncataloged items and links when cataloged later`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()

    try {
      val dao = db.barcodeDao()
      val repo = com.example.data.BarcodeRepository(dao)

      // Receiver has local item with id=10, barcode="888000111", local name & category
      val localSharedId = dao.insertItem(
        com.example.data.BarcodeItem(
          id = 10L,
          barcode = "888000111",
          name = "Receiver Local Espresso",
          category = "Receiver Coffee",
          imagePath = "",
          featureVectorCsv = "",
          usageCount = 2,
          createdAt = 1000L
        )
      )
      // Receiver also has another unrelated item with id=99 (which matches sender's itemId for the shared barcode)
      dao.insertItem(
        com.example.data.BarcodeItem(
          id = 99L,
          barcode = "999999999",
          name = "Unrelated Local Item",
          category = "Misc",
          imagePath = "",
          featureVectorCsv = "",
          usageCount = 0,
          createdAt = 1000L
        )
      )

      val todayDate = "2026-10-23"
      val peerOriginUuid = "123e4567-e89b-12d3-a456-426614174000"
      val incomingEvents = listOf(
        // 1. Shared barcode ("888000111"), but sender had itemId=99 and different name/category
        com.example.data.ScanEventEntity(
          originDeviceId = peerOriginUuid,
          localSeq = 1L,
          itemId = 99L,
          barcode = " 888000111 ",
          itemName = "Sender Espresso Name",
          category = "Sender Category",
          hasBarcode = true,
          dateStr = todayDate,
          timestamp = 5000L
        ),
        // 2. Uncataloged barcode ("777666555") that receiver does NOT have in its catalog yet
        com.example.data.ScanEventEntity(
          originDeviceId = peerOriginUuid,
          localSeq = 2L,
          itemId = 10L,
          barcode = "777666555",
          itemName = "Sender Exclusive Pastry",
          category = "Bakery",
          hasBarcode = true,
          dateStr = todayDate,
          timestamp = 6000L
        )
      )

      val appliedCount = repo.applyIncomingPeerDelta(
        incomingEvents = incomingEvents,
        peerOriginDeviceId = peerOriginUuid,
        remoteSeqAcknowledged = 2L
      )

      // Both barcoded events are retained in scan_events, and checkpoint advances under peerOriginUuid
      assertEquals(2, appliedCount)
      val checkpoint = dao.getPeerCheckpoint(peerOriginUuid)
      assertEquals(2L, checkpoint?.lastReceivedRemoteSeq)

      // Receiver's shared item (id=10) usageCount increments by 1 (from 2 to 3)
      val allLocalItems = dao.getAllItemsList()
      val updatedSharedItem = allLocalItems.first { it.id == localSharedId }
      assertEquals(3, updatedSharedItem.usageCount)

      // Unrelated local item (id=99) must NOT have been incremented by sender's itemId=99
      val unrelatedItem = allLocalItems.first { it.id == 99L }
      assertEquals(0, unrelatedItem.usageCount)

      // Daily analytics breakdown includes BOTH recorded barcoded scan_events
      val breakdownBeforeCataloging = repo.getDailyAnalyticsBreakdown(todayDate)
      assertEquals(2, breakdownBeforeCataloging.totalScans)
      assertEquals(2, breakdownBeforeCataloging.barcodedScans)
      assertEquals(2, breakdownBeforeCataloging.topItems.size)

      val uncatalogedSummary = breakdownBeforeCataloging.topItems.first { it.barcode == "777666555" }
      assertEquals(0L, uncatalogedSummary.itemId)
      assertEquals("Sender Exclusive Pastry", uncatalogedSummary.itemName)

      // When "777666555" is cataloged later, historical scan_events link to the new item without double-counting
      val newlyCatalogedId = repo.insertItem(
        com.example.data.BarcodeItem(
          barcode = "777666555",
          name = "Receiver Croissant",
          category = "Receiver Bakery"
        )
      )
      val newlyCatalogedItem = repo.getItemById(newlyCatalogedId)
      assertEquals(1, newlyCatalogedItem?.usageCount)

      val breakdownAfterCataloging = repo.getDailyAnalyticsBreakdown(todayDate)
      val linkedSummary = breakdownAfterCataloging.topItems.first { it.barcode == "777666555" }
      assertEquals(newlyCatalogedId, linkedSummary.itemId)
      assertEquals("Receiver Croissant", linkedSummary.itemName)
      assertEquals("Receiver Bakery", linkedSummary.category)
    } finally {
      db.close()
    }
  }

  @Test
  fun `scan count schedule window accurately evaluates default 15_30 to 23_30 and overnight shifts`() {
    val defaultStart = 15 * 60 + 30 // 3:30 PM (930)
    val defaultEnd = 23 * 60 + 30   // 11:30 PM (1410)

    // Inside 3:30 PM - 11:30 PM window
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(15 * 60 + 30, defaultStart, defaultEnd)
    )
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(19 * 60, defaultStart, defaultEnd)
    )
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(23 * 60 + 30, defaultStart, defaultEnd)
    )

    // Outside 3:30 PM - 11:30 PM window
    org.junit.Assert.assertFalse(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(15 * 60 + 29, defaultStart, defaultEnd)
    )
    org.junit.Assert.assertFalse(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(23 * 60 + 31, defaultStart, defaultEnd)
    )
    org.junit.Assert.assertFalse(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(9 * 60, defaultStart, defaultEnd)
    )

    // Overnight shift window (e.g., 10:00 PM to 2:00 AM)
    val overnightStart = 22 * 60
    val overnightEnd = 2 * 60
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(23 * 60, overnightStart, overnightEnd)
    )
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(1 * 60 + 30, overnightStart, overnightEnd)
    )
    org.junit.Assert.assertFalse(
      com.example.ui.PosViewModel.isTimeWithinScheduleWindow(14 * 60, overnightStart, overnightEnd)
    )
  }

  @Test
  fun `deterministic primary initiator lock prevents simultaneous connection collisions and all-time stats match event history`() = kotlinx.coroutines.runBlocking {
    // 1. Verify anti-symmetry across tokens: between Register A (a1b2c3d4) and Register B (f9e8d7c6),
    //    exactly one must initiate and the other must listen.
    val aInitiatesToB = com.example.mesh.NearbyMeshManager.isDeterministicPrimaryInitiator(
      localDisplayName = "Register 1",
      localNodeToken = "a1b2c3d4",
      remoteEndpointId = "EP_B",
      rawRemoteEndpointName = "Register 2::f9e8d7c6"
    )
    val bInitiatesToA = com.example.mesh.NearbyMeshManager.isDeterministicPrimaryInitiator(
      localDisplayName = "Register 2",
      localNodeToken = "f9e8d7c6",
      remoteEndpointId = "EP_A",
      rawRemoteEndpointName = "Register 1::a1b2c3d4"
    )
    org.junit.Assert.assertNotEquals(aInitiatesToB, bInitiatesToA)
    org.junit.Assert.assertFalse(aInitiatesToB)
    org.junit.Assert.assertTrue(bInitiatesToA)

    // 2. Verify all-time scan counts strictly reflect scan_events history
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()

    try {
      val dao = db.barcodeDao()
      val repo = com.example.data.BarcodeRepository(dao)

      val itemId = dao.insertItem(
        com.example.data.BarcodeItem(
          id = 1L,
          barcode = "555666777",
          name = "Sparkling Water",
          category = "Beverages",
          imagePath = "",
          featureVectorCsv = "",
          usageCount = 99, // Legacy/imported counter out of sync with actual scan_events
          createdAt = 1000L
        )
      )
      val item = dao.getAllItemsList().first { it.id == itemId }

      // Record 3 actual scan events
      repo.recordScanEvent("dev_local", item)
      repo.recordScanEvent("dev_local", item)
      repo.recordScanEvent("dev_local", item)

      val allTimeItems = repo.getAllTimeTopItems()
      assertEquals(1, allTimeItems.size)
      assertEquals(3, allTimeItems.first().usageCount)
      assertEquals(3L, repo.getMaxLocalSeqForOrigin("dev_local"))
      assertEquals(2, repo.getBarcodedEventsSinceSeq("dev_local", 1L).size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `item images are stored on internal file storage and preserved across backup and p2p sync`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.util.VisualFeatureExtractor.initialize(context)
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()

    try {
      val dao = db.barcodeDao()
      val repo = com.example.data.BarcodeRepository(dao, context)

      val testBitmap = android.graphics.Bitmap.createBitmap(120, 120, android.graphics.Bitmap.Config.ARGB_8888)
      testBitmap.eraseColor(android.graphics.Color.rgb(30, 140, 220))

      val relativePath = com.example.util.VisualFeatureExtractor.saveBitmapToDisk(testBitmap, context)
      org.junit.Assert.assertTrue(relativePath.startsWith("item_images/"))
      val storedFile = java.io.File(context.filesDir, relativePath)
      org.junit.Assert.assertTrue(storedFile.exists())

      val insertedId = repo.insertItem(
        com.example.data.BarcodeItem(
          barcode = "777888999",
          name = "File Backed Juice",
          category = "Drinks",
          imagePath = relativePath,
          featureVectorCsv = com.example.util.VisualFeatureExtractor.vectorToCsv(
            com.example.util.VisualFeatureExtractor.extractFeatureVector(testBitmap)
          )
        )
      )

      val savedItem = repo.getItemById(insertedId)!!
      assertEquals(relativePath, savedItem.imagePath)

      // P2P sync payload converts relative imagePath to wire Base64 and back to file storage
      val syncPayload = com.example.mesh.CatalogSyncItemPayload.fromBarcodeItem(savedItem)
      org.junit.Assert.assertFalse(syncPayload.imageBase64.isNullOrBlank())
      val roundTripItem = syncPayload.toBarcodeItem()
      org.junit.Assert.assertTrue(roundTripItem.imagePath.startsWith("item_images/"))
      org.junit.Assert.assertTrue(java.io.File(context.filesDir, roundTripItem.imagePath).exists())
      com.example.util.VisualFeatureExtractor.deleteImageFile(roundTripItem.imagePath, context)

      // Backup export & import preserves image data
      val backupJson = repo.exportBackupJson()
      org.junit.Assert.assertTrue(backupJson.contains("imageBase64"))
      val parsedBackup = repo.parseBackupJson(backupJson)
      assertEquals(1, parsedBackup.items.size)
      val importedPath = parsedBackup.items.first().imagePath
      org.junit.Assert.assertTrue(importedPath.startsWith("item_images/"))
      org.junit.Assert.assertTrue(java.io.File(context.filesDir, importedPath).exists())
      com.example.util.VisualFeatureExtractor.deleteImageFile(importedPath, context)

      // Deleting item removes its image file from internal storage
      repo.deleteById(insertedId)
      org.junit.Assert.assertFalse(storedFile.exists())
    } finally {
      db.close()
    }
  }

  @Test
  fun `recently deleted 24h recycle bin isolates soft-deleted items supports restore auto-purge and remote admin delete bypass`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("pos_recently_deleted_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()

    try {
      val dao = db.barcodeDao()
      val repo = com.example.data.BarcodeRepository(dao, context)

      val item1Id = repo.insertItem(
        com.example.data.BarcodeItem(
          barcode = "100200300",
          name = "Soft Deleted Coffee",
          price = "2500",
          notes = "Arabica",
          category = "Drinks"
        )
      )
      val item2Id = repo.insertItem(
        com.example.data.BarcodeItem(
          barcode = "400500600",
          name = "Admin Deleted Tea",
          price = "1500",
          category = "Drinks"
        )
      )

      val item1 = repo.getItemById(item1Id)!!
      val nowMs = 1_700_000_000_000L

      // 1. Soft delete moves item1 to Recently Deleted bin and removes from active catalog & backup export
      repo.softDeleteItem(item1, deletedAtMs = nowMs)
      org.junit.Assert.assertNull(repo.getItemById(item1Id))
      assertEquals(1, repo.recentlyDeletedItems.value.size)
      assertEquals("100200300", repo.recentlyDeletedItems.value.first().barcode)

      val backupJsonWhileSoftDeleted = repo.exportBackupJson()
      org.junit.Assert.assertFalse(backupJsonWhileSoftDeleted.contains("100200300"))
      org.junit.Assert.assertTrue(backupJsonWhileSoftDeleted.contains("400500600"))

      // 2. Restore returns item1 to the active catalog and removes from Recently Deleted bin
      val entryToRestore = repo.recentlyDeletedItems.value.first()
      val restoredItem = repo.restoreRecentlyDeletedItem(entryToRestore.entryId)
      org.junit.Assert.assertNotNull(restoredItem)
      org.junit.Assert.assertTrue(repo.recentlyDeletedItems.value.isEmpty())
      val fetchedRestoredItem = repo.getItemById(restoredItem!!.id)
      assertEquals("100200300", fetchedRestoredItem?.barcode)
      assertEquals("Soft Deleted Coffee", fetchedRestoredItem?.name)

      // 3. Auto-purge after 24 hours removes expired items while keeping recent ones
      repo.softDeleteItem(fetchedRestoredItem!!, deletedAtMs = nowMs - (25L * 60L * 60L * 1000L)) // 25h ago (expired)
      val item2 = repo.getItemById(item2Id)!!
      repo.softDeleteItem(item2, deletedAtMs = nowMs - (2L * 60L * 60L * 1000L)) // 2h ago (still valid)
      assertEquals(2, repo.recentlyDeletedItems.value.size)

      val purgedCount = repo.purgeExpiredRecentlyDeletedItems(nowMs = nowMs)
      assertEquals(1, purgedCount)
      assertEquals(1, repo.recentlyDeletedItems.value.size)
      assertEquals("400500600", repo.recentlyDeletedItems.value.first().barcode)

      // 4. Remote Admin Delete (deleteItemByBarcode) bypasses Recently Deleted and purges matching bin items
      val item3Id = repo.insertItem(
        com.example.data.BarcodeItem(
          barcode = "900800700",
          name = "Active Item Targeted By Admin",
          category = "General"
        )
      )
      org.junit.Assert.assertNotNull(repo.getItemById(item3Id))
      repo.deleteItemByBarcode("900800700")
      org.junit.Assert.assertNull(repo.getItemById(item3Id))
      org.junit.Assert.assertTrue(repo.recentlyDeletedItems.value.none { it.barcode == "900800700" })

      // Admin delete also purges if item was already sitting in Recently Deleted
      repo.deleteItemByBarcode("400500600")
      org.junit.Assert.assertTrue(repo.recentlyDeletedItems.value.isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun `intelligent mesh auto-off watchdog defaults to 5 minutes and respects active peers and screen state`() {
    assertEquals(5, com.example.ui.PosViewModel.DEFAULT_MESH_AUTO_OFF_MINUTES)

    val timeoutMs = 5L * 60_000L

    // 1. Screen is ON and there is 1 connected peer -> NEVER auto-turn-off even if idle for 20 minutes
    org.junit.Assert.assertFalse(
      com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
        timeoutMinutes = 5,
        isMeshEnabled = true,
        isScreenOn = true,
        connectedPeersCount = 1,
        screenOffElapsedMs = 0L,
        idleElapsedMs = 20L * 60_000L
      )
    )

    // 2. Screen is ON, 0 connected peers, but user interacted 2 minutes ago (< 5 min) -> stay ON
    org.junit.Assert.assertFalse(
      com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
        timeoutMinutes = 5,
        isMeshEnabled = true,
        isScreenOn = true,
        connectedPeersCount = 0,
        screenOffElapsedMs = 0L,
        idleElapsedMs = 2L * 60_000L
      )
    )

    // 3. Screen is ON, 0 connected peers, and no user interaction for 5 minutes -> turn OFF
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
        timeoutMinutes = 5,
        isMeshEnabled = true,
        isScreenOn = true,
        connectedPeersCount = 0,
        screenOffElapsedMs = 0L,
        idleElapsedMs = timeoutMs
      )
    )

    // 4. Screen has been OFF for >= 5 minutes -> turn OFF even if peers were previously connected
    org.junit.Assert.assertTrue(
      com.example.ui.PosViewModel.shouldAutoTurnOffMesh(
        timeoutMinutes = 5,
        isMeshEnabled = true,
        isScreenOn = false,
        connectedPeersCount = 2,
        screenOffElapsedMs = timeoutMs,
        idleElapsedMs = 10_000L
      )
    )
  }

  @Test
  fun `applyUnifiedSyncChanges enforces Fill-the-Blanks, Explicit Overwrite, Empty Sender Shield, and preserves local usage stats`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    val dao = db.barcodeDao()
    val repo = com.example.data.BarcodeRepository(dao, context)

    try {
      // Seed existing item on Receiver with non-empty Name ("Receiver Cola") and Price ("1500"),
      // empty Notes (""), default Category ("GENERAL"), and existing usage stats (usageCount = 14)
      val existingId = dao.insertItem(
        com.example.data.BarcodeItem(
          barcode = "777000111",
          name = "Receiver Cola",
          price = "1500",
          notes = "",
          category = "GENERAL",
          usageCount = 14,
          lastUsedAt = 888_000L
        )
      )
      val localExisting = repo.getItemById(existingId)!!

      // 1. Overwrite OFF (Fill-the-Blanks):
      // Sender has different Name ("Sender Cola"), different Price ("2000"), non-empty Notes ("Aisle 4"),
      // and non-empty Category ("DRINKS").
      // Since Overwrite is OFF, ONLY empty fields on Receiver (Notes, Category) should be filled;
      // existing Name ("Receiver Cola") and Price ("1500") must NOT be overwritten!
      val fillBlanksSelection = com.example.mesh.UnifiedSyncFieldSelection(
        syncNames = true, forceNames = false,
        syncPrices = true, forcePrices = false,
        syncCategories = true, forceCategories = false,
        syncNotes = true, forceNotes = false
      )
      val change1 = com.example.mesh.UnifiedSyncAppliedItemChange(
        barcode = "777000111",
        isNewBarcode = false,
        acceptedFields = setOf("Names", "Prices", "Categories", "Notes"),
        editedName = "Sender Cola",
        editedPrice = "2000",
        editedCategory = "DRINKS",
        editedNotes = "Aisle 4",
        incomingImageBase64 = null,
        incomingFeatureVectorCsv = null
      )

      val result1 = repo.applyUnifiedSyncChanges(
        itemChanges = listOf(change1),
        categories = listOf(com.example.mesh.CatalogSyncCategoryPayload(name = "DRINKS", iconKey = "DRINK")),
        fieldSelection = fillBlanksSelection
      )
      assertEquals(1, result1.updatedItemsCount)

      val afterFillBlanks = repo.getItemById(existingId)!!
      assertEquals("Receiver Cola", afterFillBlanks.name) // preserved (Overwrite OFF)
      assertEquals("1500", afterFillBlanks.price) // preserved (Overwrite OFF)
      assertEquals("Aisle 4", afterFillBlanks.notes) // filled from blank
      assertEquals("DRINKS", afterFillBlanks.category) // filled from GENERAL
      assertEquals(14, afterFillBlanks.usageCount) // usage stats strictly preserved
      assertEquals(888_000L, afterFillBlanks.lastUsedAt)

      // 2. Overwrite ON + Empty Sender Shield:
      // Sender has forcePrices = true with Price = "2250", and forceNotes = true with Notes = "" (blank!).
      // Price must update to "2250", while Empty Sender Shield must protect Receiver's Notes ("Aisle 4") from being wiped!
      val overwriteSelection = com.example.mesh.UnifiedSyncFieldSelection(
        syncNames = true, forceNames = true,
        syncPrices = true, forcePrices = true,
        syncCategories = true, forceCategories = true,
        syncNotes = true, forceNotes = true
      )
      val change2 = com.example.mesh.UnifiedSyncAppliedItemChange(
        barcode = "777000111",
        isNewBarcode = false,
        acceptedFields = setOf("Names", "Prices", "Categories", "Notes"),
        editedName = "777000111", // name equal to barcode = treated as empty! Must NOT overwrite "Receiver Cola"
        editedPrice = "2250",
        editedCategory = "GENERAL", // default! Must NOT overwrite "DRINKS"
        editedNotes = "", // blank! Must NOT overwrite "Aisle 4"
        incomingImageBase64 = null,
        incomingFeatureVectorCsv = null
      )

      repo.applyUnifiedSyncChanges(
        itemChanges = listOf(change2),
        categories = emptyList(),
        fieldSelection = overwriteSelection
      )

      val afterOverwrite = repo.getItemById(existingId)!!
      assertEquals("2250", afterOverwrite.price) // updated (Overwrite ON + non-empty)
      assertEquals("Receiver Cola", afterOverwrite.name) // protected by Empty Sender Shield (name == barcode)
      assertEquals("Aisle 4", afterOverwrite.notes) // protected by Empty Sender Shield (blank notes)
      assertEquals("DRINKS", afterOverwrite.category) // protected by Empty Sender Shield (category == GENERAL)
      assertEquals(14, afterOverwrite.usageCount) // usage stats strictly preserved
    } finally {
      db.close()
    }
  }

  @Test
  fun `duplicate UNIFIED_SYNC_COMMIT_OFFER retry pings are handled idempotently without duplicating offers`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager.getInstance(context)
    val prefix = com.example.mesh.NearbyMeshManager.SYNC_PAYLOAD_PREFIX

    manager.setLocalCatalogItemsProvider { emptyList() }
    manager.setLocalCategoriesProvider { emptyList() }
    manager.setLocalKeywordGroupsProvider { emptyList() }

    val sessionId = "session_ping_retry_idempotent"
    val beginJson = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_BEGIN_STAGING")
      put("sessionId", sessionId)
      put("senderDeviceName", "Register Retry")
      put("totalItems", 1)
      put("fieldSelection", com.example.mesh.UnifiedSyncFieldSelection().toJson())
      put("categories", org.json.JSONArray())
      put("keywordGroups", org.json.JSONArray())
    }
    manager.handleIncomingCatalogSyncMessage("ep_retry", "$prefix$beginJson")

    val item0 = com.example.mesh.CatalogSyncItemPayload(
      barcode = "888001",
      name = "Retry Coffee",
      category = "Drinks",
      price = "2500"
    )
    val chunk0 = manager.buildSafeSyncChunkJson(sessionId, 0, 1, item0)
    manager.handleIncomingCatalogSyncMessage("ep_retry", "$prefix$chunk0")

    val commitJson = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_COMMIT_OFFER")
      put("sessionId", sessionId)
      put("senderDeviceName", "Register Retry")
      put("totalItems", 1)
    }
    // First commit creates the offer
    manager.handleIncomingCatalogSyncMessage("ep_retry", "$prefix$commitJson")
    // Subsequent ping retries from sender must be answered idempotently without duplicating the offer
    manager.handleIncomingCatalogSyncMessage("ep_retry", "$prefix$commitJson")
    manager.handleIncomingCatalogSyncMessage("ep_retry", "$prefix$commitJson")

    val matchingOffers = manager.pendingUnifiedSyncOffers.value.filter { it.sessionId == sessionId }
    assertEquals(1, matchingOffers.size)
    assertEquals("888001", matchingOffers.first().itemCandidates.first().barcode)
    manager.dismissUnifiedSyncOffer(sessionId)
  }

  @Test
  fun `beam tray state stages items and supports per-item removal and clear`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager.getInstance(context)
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    val dao = db.barcodeDao()
    val repo = com.example.data.BarcodeRepository(dao, context)
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)

    try {
      val coordinator = com.example.ui.managers.PosSyncCoordinator(
        nearbyMeshManager = manager,
        repository = repo,
        scope = scope,
        localDeviceId = "test_device_1",
        isMeshEnabledFlow = kotlinx.coroutines.flow.MutableStateFlow(false),
        customDeviceNameFlow = kotlinx.coroutines.flow.MutableStateFlow("Test Register"),
        itemToBeamFlow = kotlinx.coroutines.flow.MutableStateFlow(null),
        beamFeedbackFlow = kotlinx.coroutines.flow.MutableStateFlow(null),
        onUserActivity = {},
        onAnalyticsUpdated = {}
      )

      val item1 = com.example.data.BarcodeItem(id = 1L, barcode = "1001", name = "Tray Milk", price = "1250")
      val item2 = com.example.data.BarcodeItem(id = 2L, barcode = "1002", name = "Tray Bread", price = "750")

      coordinator.addItemsToBeamTray(listOf(item1, item2))
      assertEquals(2, coordinator.beamTrayStateFlow.value.items.size)

      // Removing one item leaves the other intact
      coordinator.removeItemFromBeamTray("1001")
      assertEquals(1, coordinator.beamTrayStateFlow.value.items.size)
      assertEquals("1002", coordinator.beamTrayStateFlow.value.items.first().barcode)

      // Clearing tray empties it
      coordinator.clearBeamTray()
      assertEquals(0, coordinator.beamTrayStateFlow.value.items.size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `UnifiedSyncArchiveCodec round-trips bundle with DEFLATED manifest, STORED JPEGs, SHA-256 verification, and rejects corrupt archives`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.util.VisualFeatureExtractor.initialize(context)

    // Create a real JPEG file on sender side (non-solid color so isLegacyGeneratedArtwork returns false)
    val bmp = android.graphics.Bitmap.createBitmap(120, 120, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint()
    for (y in 0 until 120 step 12) {
      for (x in 0 until 120 step 12) {
        paint.color = android.graphics.Color.rgb((x * 2) % 255, (y * 2) % 255, ((x + y) * 3) % 255)
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + 12).toFloat(), (y + 12).toFloat(), paint)
      }
    }
    val senderRelPath = com.example.util.VisualFeatureExtractor.saveBitmapToDisk(bmp, context)
    val senderFile = com.example.util.VisualFeatureExtractor.resolveImageFile(senderRelPath, context)!!
    val senderSha = com.example.util.VisualFeatureExtractor.computeImageFileSha256(senderRelPath, context)
    org.junit.Assert.assertTrue(senderSha.length == 64)

    val item = com.example.data.BarcodeItem(
      barcode = "900100200",
      name = "Archive Coffee",
      category = "Drinks",
      price = "3500",
      notes = "Fresh",
      imagePath = senderRelPath,
      featureVectorCsv = "v4:0.1,0.2"
    )
    val zipFile = com.example.mesh.UnifiedSyncArchiveCodec.packSyncBundleToZipFile(
      context = context,
      sessionId = "codec_test_1",
      senderDeviceName = "Admin Hub",
      fieldSelection = com.example.mesh.UnifiedSyncFieldSelection(forcePhotos = true),
      items = listOf(
        com.example.mesh.UnifiedSyncArchiveCodec.SyncBundleItemSource(
          item = item,
          includePhoto = true,
          sourceImageFile = senderFile,
          photoSha256 = senderSha
        )
      ),
      categories = listOf(com.example.mesh.CatalogSyncCategoryPayload(name = "Drinks", iconKey = "DRINK")),
      keywordGroups = listOf(com.example.mesh.CatalogSyncKeywordGroupPayload(id = "kw1", words = listOf("coffee", "espresso")))
    )
    org.junit.Assert.assertNotNull(zipFile)

    try {
      // Unpack and verify byte-identical SHA-256
      val unpacked = zipFile!!.inputStream().use {
        com.example.mesh.UnifiedSyncArchiveCodec.unpackArchiveFromStream(context, it)
      }
      org.junit.Assert.assertTrue(unpacked is com.example.mesh.UnifiedSyncArchiveCodec.UnpackedSyncArchive.SyncBundle)
      val bundle = unpacked as com.example.mesh.UnifiedSyncArchiveCodec.UnpackedSyncArchive.SyncBundle
      assertEquals("codec_test_1", bundle.sessionId)
      assertEquals(1, bundle.items.size)
      val stagedPath = bundle.items.first().stagedPhotoPath!!
      val stagedSha = com.example.util.VisualFeatureExtractor.computeImageFileSha256(stagedPath, context)
      assertEquals(senderSha, stagedSha)

      // Importing staged file verbatim preserves exact SHA-256 hash on receiver
      val importedRelPath = com.example.util.VisualFeatureExtractor.importStagedImageFileVerbatim(java.io.File(stagedPath), context)
      org.junit.Assert.assertTrue(importedRelPath.isNotBlank())
      val importedSha = com.example.util.VisualFeatureExtractor.computeImageFileSha256(importedRelPath, context)
      assertEquals(senderSha, importedSha)

      com.example.mesh.UnifiedSyncArchiveCodec.cleanupStagingDir(bundle.stagingDirPath)
      com.example.util.VisualFeatureExtractor.deleteImageFile(importedRelPath, context)
    } finally {
      com.example.mesh.UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
      com.example.util.VisualFeatureExtractor.deleteImageFile(senderRelPath, context)
    }

    // Corrupt / truncated archive must be rejected cleanly
    val corruptStream = java.io.ByteArrayInputStream(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x01))
    val corruptResult = com.example.mesh.UnifiedSyncArchiveCodec.unpackArchiveFromStream(context, corruptStream)
    org.junit.Assert.assertTrue(corruptResult is com.example.mesh.UnifiedSyncArchiveCodec.UnpackedSyncArchive.Invalid)
  }

  @Test
  fun `concurrent applyUnifiedSyncChanges produces zero duplicate barcodes while allowing empty barcodes`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    val dao = db.barcodeDao()
    val repo = com.example.data.BarcodeRepository(dao, context)

    try {
      val changes = listOf(
        com.example.mesh.UnifiedSyncAppliedItemChange(
          barcode = "555000111",
          isNewBarcode = true,
          acceptedFields = setOf("Barcodes", "Names", "Prices"),
          editedName = "Shared Milk",
          editedPrice = "1500",
          editedCategory = "",
          editedNotes = ""
        ),
        com.example.mesh.UnifiedSyncAppliedItemChange(
          barcode = "555000222",
          isNewBarcode = true,
          acceptedFields = setOf("Barcodes", "Names", "Prices"),
          editedName = "Shared Bread",
          editedPrice = "1000",
          editedCategory = "",
          editedNotes = ""
        )
      )

      // Simulate 5 rapid concurrent confirm taps applying the exact same new items simultaneously
      kotlinx.coroutines.coroutineScope {
        val jobs = (1..5).map {
          async(kotlinx.coroutines.Dispatchers.IO) {
            repo.applyUnifiedSyncChanges(changes, emptyList(), com.example.mesh.UnifiedSyncFieldSelection())
          }
        }
        jobs.forEach { it.await() }
      }

      val allItems = dao.getAllItemsList()
      assertEquals(1, allItems.count { it.barcode == "555000111" })
      assertEquals(1, allItems.count { it.barcode == "555000222" })
      assertEquals(2, allItems.size)

      // Multiple non-barcoded items (barcode == "") must still be allowed
      repo.insertItem(com.example.data.BarcodeItem(barcode = "", name = "Loose Item 1"))
      repo.insertItem(com.example.data.BarcodeItem(barcode = "", name = "Loose Item 2"))
      assertEquals(2, dao.getAllItemsList().count { it.barcode.isEmpty() })
    } finally {
      db.close()
    }
  }

  @Test
  fun `Smart P2P_STAR identity strips role suffix and elects Admin as Hub over Peers`() {
    val (adminName, adminToken) = com.example.mesh.NearbyMeshManager.parsePeerEndpointIdentity("Admin Register::ff00aa11|A")
    assertEquals("Admin Register", adminName)
    assertEquals("ff00aa11", adminToken)
    assertEquals(
      com.example.mesh.PeerNodeRole.ADMIN,
      com.example.mesh.NearbyMeshManager.parsePeerEndpointRole("Admin Register::ff00aa11|A")
    )

    val (peerName, peerToken) = com.example.mesh.NearbyMeshManager.parsePeerEndpointIdentity("Cashier 2::00112233|P")
    assertEquals("Cashier 2", peerName)
    assertEquals("00112233", peerToken)
    assertEquals(
      com.example.mesh.PeerNodeRole.PEER,
      com.example.mesh.NearbyMeshManager.parsePeerEndpointRole("Cashier 2::00112233|P")
    )
    assertEquals(
      com.example.mesh.PeerNodeRole.LEGACY,
      com.example.mesh.NearbyMeshManager.parsePeerEndpointRole("Old Register::abcd1234")
    )

    // Admin always wins Hub role against non-admin even with a LOWER token
    org.junit.Assert.assertTrue(
      com.example.mesh.NearbyMeshManager.shouldBecomeStarHub(
        localIsAdmin = true,
        localNodeToken = "0000aaaa",
        remoteRole = com.example.mesh.PeerNodeRole.PEER,
        remoteToken = "ffffzzzz"
      )
    )
    org.junit.Assert.assertFalse(
      com.example.mesh.NearbyMeshManager.shouldBecomeStarHub(
        localIsAdmin = false,
        localNodeToken = "ffffzzzz",
        remoteRole = com.example.mesh.PeerNodeRole.ADMIN,
        remoteToken = "0000aaaa"
      )
    )

    // Peer <-> Peer fallback uses deterministic higher token
    val p1Hub = com.example.mesh.NearbyMeshManager.shouldBecomeStarHub(
      localIsAdmin = false, localNodeToken = "aaaa1111", remoteRole = com.example.mesh.PeerNodeRole.PEER, remoteToken = "bbbb2222"
    )
    val p2Hub = com.example.mesh.NearbyMeshManager.shouldBecomeStarHub(
      localIsAdmin = false, localNodeToken = "bbbb2222", remoteRole = com.example.mesh.PeerNodeRole.PEER, remoteToken = "aaaa1111"
    )
    org.junit.Assert.assertNotEquals(p1Hub, p2Hub)
    org.junit.Assert.assertFalse(p1Hub)
    org.junit.Assert.assertTrue(p2Hub)
  }

  @Test
  fun `UNIFIED_SYNC_CANCEL removes pending offer and deletes its staging directory`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager.getInstance(context)
    val stagingDir = java.io.File(context.cacheDir, "sync_staging/test_cancel_session").apply { mkdirs() }
    val dummyPhoto = java.io.File(stagingDir, "photo.jpg").apply { writeText("test") }
    org.junit.Assert.assertTrue(dummyPhoto.exists())

    val sessionId = "session_cancel_cleanup"
    val bundle = com.example.mesh.UnifiedSyncArchiveCodec.UnpackedSyncArchive.SyncBundle(
      sessionId = sessionId,
      senderDeviceName = "Admin Hub",
      fieldSelection = com.example.mesh.UnifiedSyncFieldSelection(),
      items = listOf(
        com.example.mesh.CatalogSyncItemPayload(
          barcode = "777888999",
          name = "Cancel Item",
          stagedPhotoPath = dummyPhoto.absolutePath
        )
      ),
      categories = emptyList(),
      keywordGroups = emptyList(),
      stagingDirPath = stagingDir.absolutePath
    )
    manager.setLocalCatalogItemsProvider { emptyList() }
    manager.setLocalCategoriesProvider { emptyList() }
    manager.setLocalKeywordGroupsProvider { emptyList() }

    manager.handleUnpackedIncomingSyncArchive("ep_cancel", bundle)
    org.junit.Assert.assertTrue(manager.pendingUnifiedSyncOffers.value.any { it.sessionId == sessionId })

    val cancelJson = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_CANCEL")
      put("sessionId", sessionId)
    }
    manager.handleIncomingCatalogSyncMessage("ep_cancel", "${com.example.mesh.NearbyMeshManager.SYNC_PAYLOAD_PREFIX}$cancelJson")

    org.junit.Assert.assertTrue(manager.pendingUnifiedSyncOffers.value.none { it.sessionId == sessionId })
    org.junit.Assert.assertFalse(stagingDir.exists())
  }

  @Test
  fun `receiver declining unified sync sets sender phase to DECLINED instead of COMPLETED`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager.getInstance(context)
    val prefix = com.example.mesh.NearbyMeshManager.SYNC_PAYLOAD_PREFIX

    // Seed an active outgoing sync session via reflection on outgoingPeerSyncTrackers + _catalogSyncProgress
    val sessionId = "session_declined_check"
    val progressField = manager.javaClass.getDeclaredField("_catalogSyncProgress").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    val progressFlow = progressField.get(manager) as kotlinx.coroutines.flow.MutableStateFlow<com.example.mesh.CatalogSyncProgress>
    progressFlow.value = com.example.mesh.CatalogSyncProgress(
      sessionId = sessionId,
      targetLabel = "Cashier 2",
      phase = com.example.mesh.CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION,
      peerStatuses = mapOf("Cashier 2" to "Pending Receiver Confirmation")
    )

    val trackerClass = Class.forName("com.example.mesh.NearbyMeshManager\$OutgoingPeerSyncTracker")
    val ctor = trackerClass.declaredConstructors
      .first { it.parameterCount >= 10 && !it.parameterTypes.last().name.contains("DefaultConstructorMarker") }
      .apply { isAccessible = true }
    val defaultArgs = arrayOfNulls<Any?>(ctor.parameterCount)
    defaultArgs[0] = sessionId
    defaultArgs[1] = "ep_decliner"
    defaultArgs[2] = "Cashier 2"
    defaultArgs[3] = emptyMap<String, com.example.mesh.CatalogSyncItemPayload>()
    defaultArgs[4] = emptyMap<String, com.example.mesh.CatalogSyncCategoryPayload>()
    defaultArgs[5] = true
    defaultArgs[6] = com.example.mesh.UnifiedSyncFieldSelection()
    defaultArgs[7] = emptyList<com.example.mesh.CatalogSyncKeywordGroupPayload>()
    defaultArgs[8] = emptyMap<String, com.example.data.BarcodeItem>()
    defaultArgs[9] = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    defaultArgs[10] = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
    // Set primitive defaults for trailing parameters
    val paramTypes = ctor.parameterTypes
    for (i in 11 until paramTypes.size) {
      defaultArgs[i] = when (paramTypes[i]) {
        Int::class.javaPrimitiveType -> 0
        Boolean::class.javaPrimitiveType -> false
        else -> null
      }
    }
    val tracker = ctor.newInstance(*defaultArgs)
    val trackersField = manager.javaClass.getDeclaredField("outgoingPeerSyncTrackers").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    val trackersMap = trackersField.get(manager) as java.util.concurrent.ConcurrentHashMap<String, Any>
    trackersMap["ep_decliner|$sessionId"] = tracker

    val declineJson = org.json.JSONObject().apply {
      put("msgType", "UNIFIED_SYNC_RECEIVER_DECISION")
      put("sessionId", sessionId)
      put("accepted", false)
      put("addedCount", 0)
      put("updatedCount", 0)
      put("categoriesCount", 0)
      put("addedKeywordsCount", 0)
      put("receiverDeviceName", "Cashier 2")
    }
    manager.handleIncomingCatalogSyncMessage("ep_decliner", "$prefix$declineJson")

    val updatedProgress = manager.catalogSyncProgress.value
    assertEquals(com.example.mesh.CatalogSyncPhase.DECLINED, updatedProgress.phase)
    org.junit.Assert.assertTrue(updatedProgress.statusMessage.contains("declined", ignoreCase = true))
    org.junit.Assert.assertTrue(updatedProgress.peerStatuses["Cashier 2"].orEmpty().contains("Declined", ignoreCase = true))

    manager.resetCatalogSyncProgress()
  }

  @Test
  fun `ScanSoundPlayer semantic methods and burst debounce execute safely without throwing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.util.ScanSoundPlayer.initialize(context, soundEnabled = true, vibrateEnabled = true)

    // Verify all reorganized sound + haptic profiles execute cleanly
    com.example.util.ScanSoundPlayer.playScanSuccess()
    com.example.util.ScanSoundPlayer.playItemSaved()
    com.example.util.ScanSoundPlayer.playBeamSent()
    com.example.util.ScanSoundPlayer.playDeliveryAck()
    com.example.util.ScanSoundPlayer.playSyncDeclined()
    com.example.util.ScanSoundPlayer.playPeerDisconnectedSound()
    com.example.util.ScanSoundPlayer.playRegisterFoundSound()
    com.example.util.ScanSoundPlayer.playBatchSyncComplete()
    com.example.util.ScanSoundPlayer.playItemDeleted()
    com.example.util.ScanSoundPlayer.playActionError()
    com.example.util.ScanSoundPlayer.playSoftClick()
    com.example.util.ScanSoundPlayer.playMeshToggleSound(true)
    com.example.util.ScanSoundPlayer.playMeshToggleSound(false)
    com.example.util.ScanSoundPlayer.triggerSelectionHaptic()
    com.example.util.ScanSoundPlayer.triggerCopyHaptic()
    com.example.util.ScanSoundPlayer.triggerLockHaptic()

    // Burst debounce: rapid playBeamReceived calls must update lastBeamReceivedAtMs only ONCE within 800ms
    val lastReceivedField = com.example.util.ScanSoundPlayer.javaClass
      .getDeclaredField("lastBeamReceivedAtMs")
      .apply { isAccessible = true }
    lastReceivedField.setLong(com.example.util.ScanSoundPlayer, 0L)

    com.example.util.ScanSoundPlayer.playBeamReceived()
    val firstTimestamp = lastReceivedField.getLong(com.example.util.ScanSoundPlayer)
    org.junit.Assert.assertTrue(firstTimestamp > 0L)

    Thread.sleep(20L)
    com.example.util.ScanSoundPlayer.playBeamReceived()
    com.example.util.ScanSoundPlayer.playBeamReceived()
    val afterBurstTimestamp = lastReceivedField.getLong(com.example.util.ScanSoundPlayer)
    assertEquals(firstTimestamp, afterBurstTimestamp)
  }

  @Test
  fun `deselecting last item automatically exits multi-select mode in PosViewModel`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.ui.PosViewModel(app)
    val field = vm.javaClass.getDeclaredField("selectionStateFlow").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    val selFlow = field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.ui.SelectionState>

    vm.enterSelectionMode(initialId = 42L)
    org.junit.Assert.assertTrue(selFlow.value.isSelectionMode)
    assertEquals(setOf(42L), selFlow.value.selectedIds)

    vm.toggleItemSelection(99L)
    org.junit.Assert.assertTrue(selFlow.value.isSelectionMode)
    assertEquals(setOf(42L, 99L), selFlow.value.selectedIds)

    vm.toggleItemSelection(42L)
    org.junit.Assert.assertTrue(selFlow.value.isSelectionMode)
    assertEquals(setOf(99L), selFlow.value.selectedIds)

    // Deselecting the final remaining item must exit multi-select mode cleanly
    vm.toggleItemSelection(99L)
    org.junit.Assert.assertFalse(selFlow.value.isSelectionMode)
    assertEquals(emptySet<Long>(), selFlow.value.selectedIds)
  }

  @Test
  fun `control zip does not trigger incoming sync progress while bundle tracks monotonic progress and unpacking`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.mesh.NearbyMeshManager(context)
    val endpointId = "EP_SENDER_1"
    val controlPayloadId = 1001L
    val bundlePayloadId = 1002L
    val sessionId = "sess-monotonic-1"

    // 1. Tag payloadId 1001 as CONTROL before/when it arrives
    val controlHeader = org.json.JSONObject().apply {
      put("msgType", "SYNC_FILE_KIND")
      put("sessionId", sessionId)
      put("payloadId", controlPayloadId)
      put("kind", com.example.mesh.NearbyMeshManager.FILE_KIND_CONTROL)
      put("totalBytes", 2048L)
    }
    manager.handleIncomingCatalogSyncMessage(
      endpointId,
      "${com.example.mesh.NearbyMeshManager.SYNC_PAYLOAD_PREFIX}$controlHeader"
    )
    manager.handleIncomingFilePayloadForTesting(
      payloadId = controlPayloadId,
      endpointId = endpointId,
      status = com.google.android.gms.nearby.connection.PayloadTransferUpdate.Status.IN_PROGRESS,
      bytesTransferred = 2048L,
      totalBytes = 2048L
    )
    org.junit.Assert.assertFalse(manager.incomingSyncTransferProgress.value.isReceiving)
    assertEquals(0f, manager.incomingSyncTransferProgress.value.progressFraction, 0.001f)

    manager.handleIncomingFilePayloadForTesting(
      payloadId = controlPayloadId,
      endpointId = endpointId,
      status = com.google.android.gms.nearby.connection.PayloadTransferUpdate.Status.SUCCESS,
      bytesTransferred = 2048L,
      totalBytes = 2048L
    )
    org.junit.Assert.assertFalse(manager.incomingSyncTransferProgress.value.isReceiving)

    // 2. Tag payloadId 1002 as BUNDLE and verify monotonic 0 -> 60% -> (ignored 20%) -> 100% unpacking
    val bundleHeader = org.json.JSONObject().apply {
      put("msgType", "SYNC_FILE_KIND")
      put("sessionId", sessionId)
      put("payloadId", bundlePayloadId)
      put("kind", com.example.mesh.NearbyMeshManager.FILE_KIND_BUNDLE)
      put("totalBytes", 10_000L)
    }
    manager.handleIncomingCatalogSyncMessage(
      endpointId,
      "${com.example.mesh.NearbyMeshManager.SYNC_PAYLOAD_PREFIX}$bundleHeader"
    )
    manager.handleIncomingFilePayloadForTesting(
      payloadId = bundlePayloadId,
      endpointId = endpointId,
      status = com.google.android.gms.nearby.connection.PayloadTransferUpdate.Status.IN_PROGRESS,
      bytesTransferred = 6_000L,
      totalBytes = 10_000L
    )
    org.junit.Assert.assertTrue(manager.incomingSyncTransferProgress.value.isReceiving)
    org.junit.Assert.assertFalse(manager.incomingSyncTransferProgress.value.isUnpacking)
    assertEquals(0.6f, manager.incomingSyncTransferProgress.value.progressFraction, 0.001f)

    // Out-of-order smaller update must NOT decrease progress backwards
    manager.handleIncomingFilePayloadForTesting(
      payloadId = bundlePayloadId,
      endpointId = endpointId,
      status = com.google.android.gms.nearby.connection.PayloadTransferUpdate.Status.IN_PROGRESS,
      bytesTransferred = 2_000L,
      totalBytes = 10_000L
    )
    assertEquals(0.6f, manager.incomingSyncTransferProgress.value.progressFraction, 0.001f)

    // Completion transitions to 100% + isUnpacking = true
    manager.handleIncomingFilePayloadForTesting(
      payloadId = bundlePayloadId,
      endpointId = endpointId,
      status = com.google.android.gms.nearby.connection.PayloadTransferUpdate.Status.SUCCESS,
      bytesTransferred = 10_000L,
      totalBytes = 10_000L
    )
    org.junit.Assert.assertTrue(manager.incomingSyncTransferProgress.value.isReceiving)
    org.junit.Assert.assertTrue(manager.incomingSyncTransferProgress.value.isUnpacking)
    assertEquals(1.0f, manager.incomingSyncTransferProgress.value.progressFraction, 0.001f)

    // Failure on a BUNDLE triggers onIncomingSyncError
    var errorReported: String? = null
    manager.onIncomingSyncError = { errorReported = it }
    manager.handleIncomingFilePayloadForTesting(
      payloadId = 1003L,
      endpointId = endpointId,
      status = com.google.android.gms.nearby.connection.PayloadTransferUpdate.Status.FAILURE,
      bytesTransferred = 0L,
      totalBytes = 5_000L
    )
    org.junit.Assert.assertNotNull(errorReported)
    org.junit.Assert.assertFalse(manager.incomingSyncTransferProgress.value.isReceiving)
  }

  @Test
  fun `stats sync queue exits cleanly without sticking and empty STATS_NEED_FROM replies immediately`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fakeDao = java.lang.reflect.Proxy.newProxyInstance(
      com.example.data.BarcodeDao::class.java.classLoader,
      arrayOf(com.example.data.BarcodeDao::class.java)
    ) { _, method, _ ->
      when (method.name) {
        "getMaxLocalSeqForDevice" -> 0L
        "getScanEventsSinceSeq", "getAllItemsList", "getAllCategoriesList", "getAllScanEventsList" -> emptyList<Any>()
        "getPeerCheckpoint" -> null
        "upsertPeerCheckpoint" -> Unit
        else -> when (method.returnType) {
          java.lang.Long.TYPE -> 0L
          java.lang.Integer.TYPE -> 0
          java.lang.Boolean.TYPE -> false
          else -> null
        }
      }
    } as com.example.data.BarcodeDao

    val repo = com.example.data.BarcodeRepository(fakeDao, context)
    val manager = com.example.mesh.NearbyMeshManager(context)
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    val coordinator = com.example.ui.managers.PosSyncCoordinator(
      nearbyMeshManager = manager,
      repository = repo,
      scope = scope,
      localDeviceId = "local-dev-1",
      isMeshEnabledFlow = kotlinx.coroutines.flow.MutableStateFlow(true),
      customDeviceNameFlow = kotlinx.coroutines.flow.MutableStateFlow("Reg 1"),
      itemToBeamFlow = kotlinx.coroutines.flow.MutableStateFlow(null),
      beamFeedbackFlow = kotlinx.coroutines.flow.MutableStateFlow(null),
      onUserActivity = {},
      onAnalyticsUpdated = {}
    )

    // 1. Register a connected peer via reflection and hammer syncStatsWithConnectedPeer concurrently
    val peersField = manager.javaClass.getDeclaredField("_connectedPeers").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    val peersFlow = peersField.get(manager) as kotlinx.coroutines.flow.MutableStateFlow<Map<String, String>>
    peersFlow.value = mapOf("EP_STAT_1" to "Reg 2")

    // Pre-seed remote STATS_CHECK so handshake completes immediately with 0 deltas
    val checkJson = org.json.JSONObject().apply {
      put("type", "STATS_CHECK")
      put("originDeviceId", "remote-dev-2")
      put("targetPeerId", "local-dev-1")
      put("maxSeq", 0L)
    }
    coordinator.handleIncomingStatsSyncPayload("EP_STAT_1", checkJson.toString())
    kotlinx.coroutines.delay(150L)

    coordinator.syncStatsWithConnectedPeer("EP_STAT_1", "remote-dev-2")
    coordinator.syncStatsWithConnectedPeer("EP_STAT_1", "remote-dev-2")
    kotlinx.coroutines.delay(80L)
    coordinator.syncStatsWithConnectedPeer("EP_STAT_1", "remote-dev-2")

    // Wait past STATS_MIN_SPIN_MS (600ms) + completion reset; must NOT stay stuck on STATS_SYNCING
    var escapedSyncing = false
    for (i in 0 until 30) {
      if (coordinator.currentStatsBadgePhaseForTesting() != com.example.mesh.MaintenanceSyncBadgePhase.STATS_SYNCING) {
        escapedSyncing = true
        break
      }
      kotlinx.coroutines.delay(100L)
    }
    org.junit.Assert.assertTrue("Expected stats badge to leave STATS_SYNCING", escapedSyncing)

    // 2. Verify empty STATS_NEED_FROM executes cleanly without crashing or stalling
    val needJson = org.json.JSONObject().apply {
      put("type", "STATS_NEED_FROM")
      put("originDeviceId", "remote-dev-2")
      put("targetOriginDeviceId", "local-dev-1")
      put("afterSeq", 5L)
    }
    coordinator.handleIncomingStatsSyncPayload("EP_STAT_1", needJson.toString())
    kotlinx.coroutines.delay(100L)
  }
}


