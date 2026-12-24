package com.example.mesh

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionOptions
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import com.example.util.BeamNotificationHelper
import com.example.util.NearbyPermissionsHelper
import com.example.util.ScanSoundPlayer
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.Job
import org.json.JSONArray
import com.example.data.BarcodeItem
import com.example.data.CategoryEntity
import com.example.util.PasswordSecurityUtil
import com.example.util.VisualFeatureExtractor


data class SharedBarcodePayload(
    val barcode: String,
    val name: String,
    val price: String = "",
    val notes: String = "",
    val categoryName: String = "",
    val senderDeviceName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val payloadId: String = UUID.randomUUID().toString(),
    val restrictSavingAndScreenshots: Boolean = false
) {
    fun toJson(): String {
        val json = JSONObject()
        json.put("barcode", barcode)
        json.put("name", name)
        json.put("price", price)
        json.put("notes", notes)
        json.put("categoryName", categoryName)
        json.put("senderDeviceName", senderDeviceName)
        json.put("timestamp", timestamp)
        json.put("payloadId", payloadId)
        json.put("restrictSavingAndScreenshots", restrictSavingAndScreenshots)
        return json.toString()
    }

    companion object {
        fun fromJson(jsonStr: String): SharedBarcodePayload? {
            return try {
                val json = JSONObject(jsonStr)
                val ts = json.optLong("timestamp", System.currentTimeMillis())
                val bc = json.optString("barcode", "")
                val nm = json.optString("name", "")
                val fallbackId = "${ts}_${bc.hashCode()}_${nm.hashCode()}"
                SharedBarcodePayload(
                    barcode = bc,
                    name = nm,
                    price = json.optString("price", ""),
                    notes = json.optString("notes", ""),
                    categoryName = json.optString("categoryName", ""),
                    senderDeviceName = json.optString("senderDeviceName", "Peer Register"),
                    timestamp = ts,
                    payloadId = json.optString("payloadId", fallbackId).ifBlank { fallbackId },
                    restrictSavingAndScreenshots = json.optBoolean("restrictSavingAndScreenshots", false)
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class CatalogSyncItemPayload(
    val barcode: String,
    val name: String,
    val category: String = "",
    val price: String = "",
    val notes: String = "",
    val imageBase64: String? = null,
    val featureVectorCsv: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val stagedPhotoPath: String? = null,
    val photoSha256: String? = null
) {
    fun toJson(includeImage: Boolean = true): JSONObject {
        val obj = JSONObject()
        obj.put("barcode", barcode.trim())
        obj.put("name", name)
        obj.put("category", category)
        obj.put("price", price)
        obj.put("notes", notes)
        if (includeImage && !imageBase64.isNullOrBlank()) {
            obj.put("imageBase64", imageBase64)
        }
        if (!featureVectorCsv.isNullOrBlank()) {
            obj.put("featureVectorCsv", featureVectorCsv)
        }
        obj.put("createdAt", createdAt)
        return obj
    }

    fun toBarcodeItem(): BarcodeItem {
        val savedPath = if (!imageBase64.isNullOrBlank()) {
            VisualFeatureExtractor.saveBase64ToDisk(imageBase64)
        } else {
            ""
        }
        return BarcodeItem(
            id = 0L,
            barcode = barcode.trim(),
            name = name,
            category = category,
            price = price,
            notes = notes,
            imagePath = savedPath,
            featureVectorCsv = featureVectorCsv.orEmpty(),
            createdAt = createdAt
        )
    }

    companion object {
        fun fromBarcodeItem(item: BarcodeItem): CatalogSyncItemPayload {
            val encodedBase64 = if (item.imagePath.isNotBlank()) {
                VisualFeatureExtractor.readImagePathAsBase64(item.imagePath).takeIf { it.isNotBlank() }
            } else {
                null
            }
            return CatalogSyncItemPayload(
                barcode = item.barcode.trim(),
                name = item.name,
                category = item.category,
                price = item.price,
                notes = item.notes,
                imageBase64 = encodedBase64,
                featureVectorCsv = item.featureVectorCsv,
                createdAt = item.createdAt
            )
        }

        fun fromJson(obj: JSONObject): CatalogSyncItemPayload? {
            val barcode = obj.optString("barcode", "").trim()
            if (barcode.isEmpty()) return null
            val name = obj.optString("name", "").trim().ifEmpty { barcode }
            return CatalogSyncItemPayload(
                barcode = barcode,
                name = name,
                category = obj.optString("category", "").trim(),
                price = obj.optString("price", "").trim(),
                notes = obj.optString("notes", "").trim(),
                imageBase64 = obj.optString("imageBase64", "").trim().takeIf { it.isNotEmpty() },
                featureVectorCsv = obj.optString("featureVectorCsv", "").trim().takeIf { it.isNotEmpty() },
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }
}

data class CatalogSyncCategoryPayload(
    val name: String,
    val iconKey: String = "BASKET",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("name", name.trim())
        obj.put("iconKey", iconKey.ifBlank { "BASKET" })
        obj.put("createdAt", createdAt)
        return obj
    }

    fun toCategoryEntity(): CategoryEntity {
        return CategoryEntity(
            id = 0L,
            name = name.trim(),
            iconKey = iconKey.ifBlank { "BASKET" },
            createdAt = createdAt
        )
    }

    companion object {
        fun fromCategoryEntity(cat: CategoryEntity): CatalogSyncCategoryPayload {
            return CatalogSyncCategoryPayload(
                name = cat.name.trim(),
                iconKey = cat.iconKey.ifBlank { "BASKET" },
                createdAt = cat.createdAt
            )
        }

        fun fromJson(obj: JSONObject): CatalogSyncCategoryPayload? {
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) return null
            return CatalogSyncCategoryPayload(
                name = name,
                iconKey = obj.optString("iconKey", "BASKET").ifBlank { "BASKET" },
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }
}

data class CatalogSyncKeywordGroupPayload(
    val id: String,
    val words: List<String>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        val arr = JSONArray()
        words.forEach { arr.put(it) }
        put("words", arr)
    }

    companion object {
        fun fromJson(obj: JSONObject): CatalogSyncKeywordGroupPayload? {
            val id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }
            val arr = obj.optJSONArray("words") ?: return null
            val words = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val w = arr.optString(i, "").trim()
                if (w.isNotEmpty() && words.none { it.equals(w, ignoreCase = true) }) {
                    words.add(w)
                }
            }
            if (words.isEmpty()) return null
            return CatalogSyncKeywordGroupPayload(id = id, words = words)
        }
    }
}

data class UnifiedSyncFieldSelection(
    val syncBarcodes: Boolean = true,
    val forceBarcodes: Boolean = false,
    val syncNames: Boolean = true,
    val forceNames: Boolean = false,
    val syncPhotos: Boolean = true,
    val forcePhotos: Boolean = false,
    val syncKeywords: Boolean = true,
    val forceKeywords: Boolean = false,
    val syncCategories: Boolean = true,
    val forceCategories: Boolean = false,
    val syncPrices: Boolean = true,
    val forcePrices: Boolean = false,
    val syncNotes: Boolean = true,
    val forceNotes: Boolean = false
) {
    val hasAnyItemFieldSelected: Boolean
        get() = syncNames || syncPhotos || syncCategories || syncPrices || syncNotes

    val hasAnySelected: Boolean
        get() = hasAnyItemFieldSelected || syncKeywords

    fun selectedFieldLabels(): List<String> = buildList {
        if (syncNames) add("Names")
        if (syncPhotos) add("Item Photos")
        if (syncKeywords) add("Keywords")
        if (syncCategories) add("Categories")
        if (syncPrices) add("Prices")
        if (syncNotes) add("Notes")
    }

    fun forcedFieldLabels(): List<String> = buildList {
        if (syncNames && forceNames) add("Names")
        if (syncPhotos && forcePhotos) add("Item Photos")
        if (syncKeywords && forceKeywords) add("Keywords")
        if (syncCategories && forceCategories) add("Categories")
        if (syncPrices && forcePrices) add("Prices")
        if (syncNotes && forceNotes) add("Notes")
    }

    fun isFieldForced(label: String): Boolean = when (label) {
        "Names" -> syncNames && forceNames
        "Item Photos" -> syncPhotos && forcePhotos
        "Keywords" -> syncKeywords && forceKeywords
        "Categories" -> syncCategories && forceCategories
        "Prices" -> syncPrices && forcePrices
        "Notes" -> syncNotes && forceNotes
        else -> false
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("syncBarcodes", true)
        put("forceBarcodes", false)
        put("syncNames", syncNames)
        put("forceNames", forceNames)
        put("syncPhotos", syncPhotos)
        put("forcePhotos", forcePhotos)
        put("syncKeywords", syncKeywords)
        put("forceKeywords", forceKeywords)
        put("syncCategories", syncCategories)
        put("forceCategories", forceCategories)
        put("syncPrices", syncPrices)
        put("forcePrices", forcePrices)
        put("syncNotes", syncNotes)
        put("forceNotes", forceNotes)
    }

    companion object {
        fun fromJson(obj: JSONObject?): UnifiedSyncFieldSelection {
            if (obj == null) return UnifiedSyncFieldSelection()
            return UnifiedSyncFieldSelection(
                syncBarcodes = true,
                forceBarcodes = false,
                syncNames = obj.optBoolean("syncNames", true),
                forceNames = obj.optBoolean("forceNames", false),
                syncPhotos = obj.optBoolean("syncPhotos", true),
                forcePhotos = obj.optBoolean("forcePhotos", false),
                syncKeywords = obj.optBoolean("syncKeywords", true),
                forceKeywords = obj.optBoolean("forceKeywords", false),
                syncCategories = obj.optBoolean("syncCategories", true),
                forceCategories = obj.optBoolean("forceCategories", false),
                syncPrices = obj.optBoolean("syncPrices", true),
                forcePrices = obj.optBoolean("forcePrices", false),
                syncNotes = obj.optBoolean("syncNotes", true),
                forceNotes = obj.optBoolean("forceNotes", false)
            )
        }
    }
}

data class UnifiedSyncItemCandidate(
    val barcode: String,
    val isNewBarcode: Boolean,
    val localItem: BarcodeItem?,
    val incomingItem: CatalogSyncItemPayload,
    val differingFields: List<String>,
    val forcedFields: List<String>,
    val defaultAcceptedFields: List<String>
)

data class UnifiedSyncAppliedItemChange(
    val barcode: String,
    val isNewBarcode: Boolean,
    val acceptedFields: Set<String>,
    val editedName: String,
    val editedPrice: String,
    val editedCategory: String,
    val editedNotes: String,
    val incomingImageBase64: String? = null,
    val incomingFeatureVectorCsv: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val incomingStagedPhotoPath: String? = null
)

data class UnifiedSyncOffer(
    val sessionId: String,
    val senderEndpointId: String,
    val senderDeviceName: String,
    val fieldSelection: UnifiedSyncFieldSelection,
    val itemCandidates: List<UnifiedSyncItemCandidate>,
    val categories: List<CatalogSyncCategoryPayload>,
    val keywordGroups: List<CatalogSyncKeywordGroupPayload>,
    val timestamp: Long = System.currentTimeMillis(),
    val stagingDirPath: String? = null
)

enum class PeerNodeRole {
    ADMIN,
    PEER,
    LEGACY
}

data class IncomingSyncTransferProgress(
    val sessionId: String = "",
    val senderDeviceName: String = "",
    val isReceiving: Boolean = false,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val statusMessage: String = "",
    val payloadId: Long = 0L,
    val isUnpacking: Boolean = false
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class CatalogSyncPhase {
    IDLE,
    COMPARING_CATALOGS,
    SENDING_CHUNKS,
    AWAITING_RECEIVER_CONFIRMATION,
    COMPLETED,
    DECLINED,
    UP_TO_DATE,
    FAILED_DISCONNECTED
}

data class CatalogSyncProgress(
    val sessionId: String = "",
    val targetLabel: String = "",
    val phase: CatalogSyncPhase = CatalogSyncPhase.IDLE,
    val sentChunks: Int = 0,
    val totalChunks: Int = 0,
    val missingCount: Int = 0,
    val statusMessage: String = "",
    val peerStatuses: Map<String, String> = emptyMap(),
    val isUnifiedSync: Boolean = true,
    val unifiedFieldSelection: UnifiedSyncFieldSelection = UnifiedSyncFieldSelection(),
    val newItemsSentCount: Int = 0,
    val updatedItemsSentCount: Int = 0,
    val categoriesSentCount: Int = 0,
    val keywordsSentCount: Int = 0,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val transferProgressFraction: Float = 0f
) {
    val totalItemsSentCount: Int
        get() = newItemsSentCount + updatedItemsSentCount
}

data class DeliveryAckEvent(
    val endpointId: String,
    val peerName: String,
    val payloadId: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class DiagnosticLogLevel {
    INFO,
    WARN,
    ERROR
}

enum class MeshHandshakePhase {
    MESH_LIFECYCLE,
    ADVERTISING,
    DISCOVERY,
    ENDPOINT_FOUND,
    TIE_BREAK_NEGOTIATION,
    REQUEST_CONNECTION,
    CONNECTION_INITIATED,
    ACCEPT_CONNECTION,
    HANDSHAKE_WATCHDOG,
    CONNECTION_RESULT,
    CONNECTED,
    DISCONNECTED,
    RECONNECT_BACKOFF,
    HEALTH_MONITOR,
    PAYLOAD_ACK
}

enum class EndpointHandshakeState {
    DISCOVERED,
    TIE_BREAK_WAITING,
    REQUESTING_CONNECTION,
    CONNECTION_INITIATED,
    ACCEPTING_CONNECTION,
    CONNECTED,
    HANDSHAKE_TIMED_OUT,
    RETRY_BACKOFF,
    DISCONNECTED
}

data class MeshDiagnosticLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val level: DiagnosticLogLevel,
    val phase: MeshHandshakePhase,
    val endpointId: String? = null,
    val peerName: String? = null,
    val statusCode: Int? = null,
    val statusName: String? = null,
    val handshakeState: EndpointHandshakeState? = null,
    val elapsedMs: Long? = null,
    val message: String
) {
    fun formatSummaryLine(): String {
        val peerPart = when {
            !peerName.isNullOrBlank() && !endpointId.isNullOrBlank() -> "[$peerName/$endpointId] "
            !endpointId.isNullOrBlank() -> "[$endpointId] "
            else -> ""
        }
        val statusPart = if (statusCode != null) {
            " (status=$statusCode/${statusName ?: "UNKNOWN"})"
        } else {
            ""
        }
        val elapsedPart = if (elapsedMs != null) " [${elapsedMs}ms]" else ""
        return "[${level.name}] [${phase.name}] $peerPart$message$statusPart$elapsedPart"
    }
}

fun interface DiagnosticLogListener {
    fun onDiagnosticLog(entry: MeshDiagnosticLogEntry)
}

data class KnownMeshPeer(
    val peerKey: String,
    val displayName: String,
    val nodeToken: String? = null,
    val lastEndpointId: String? = null,
    val lastConnectedAtMs: Long = System.currentTimeMillis(),
    val isOnline: Boolean = false,
    val isBanned: Boolean = false,
    val bannedAtMs: Long = 0L,
    val isAdminPeer: Boolean = false,
    val firstJoinedAtMs: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("peerKey", peerKey)
            put("displayName", displayName)
            if (!nodeToken.isNullOrBlank()) put("nodeToken", nodeToken)
            if (!lastEndpointId.isNullOrBlank()) put("lastEndpointId", lastEndpointId)
            put("lastConnectedAtMs", lastConnectedAtMs)
            put("isBanned", isBanned)
            put("bannedAtMs", bannedAtMs)
            put("isAdminPeer", isAdminPeer)
            put("firstJoinedAtMs", firstJoinedAtMs)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): KnownMeshPeer? {
            val peerKey = obj.optString("peerKey", "").trim()
            val displayName = obj.optString("displayName", "").trim()
            if (peerKey.isEmpty() || displayName.isEmpty()) return null
            val nodeToken = obj.optString("nodeToken", "").trim().takeIf { it.isNotEmpty() }
            val lastEndpointId = obj.optString("lastEndpointId", "").trim().takeIf { it.isNotEmpty() }
            val lastConnected = obj.optLong("lastConnectedAtMs", System.currentTimeMillis())
            return KnownMeshPeer(
                peerKey = peerKey,
                displayName = displayName,
                nodeToken = nodeToken,
                lastEndpointId = lastEndpointId,
                lastConnectedAtMs = lastConnected,
                isOnline = false,
                isBanned = obj.optBoolean("isBanned", false),
                bannedAtMs = obj.optLong("bannedAtMs", 0L),
                isAdminPeer = obj.optBoolean("isAdminPeer", false),
                firstJoinedAtMs = obj.optLong("firstJoinedAtMs", lastConnected)
            )
        }
    }
}

data class NewRegisterJoinedEvent(
    val peerKey: String,
    val displayName: String,
    val isAdminPeer: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class MaintenanceCommandType {
    DELETE,
    OVERWRITE
}

data class PeerAckRecord(
    val peerPersistentId: String,
    val peerDisplayName: String,
    val isFound: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("peerPersistentId", peerPersistentId)
        put("peerDisplayName", peerDisplayName)
        put("isFound", isFound)
        put("timestamp", timestamp)
    }

    companion object {
        fun fromJson(obj: JSONObject): PeerAckRecord? {
            val peerId = obj.optString("peerPersistentId", "").trim()
            if (peerId.isEmpty()) return null
            return PeerAckRecord(
                peerPersistentId = peerId,
                peerDisplayName = obj.optString("peerDisplayName", "Peer Register"),
                isFound = obj.optBoolean("isFound", true),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }
    }
}

data class AdminMaintenanceCommand(
    val commandId: String = UUID.randomUUID().toString(),
    val type: MaintenanceCommandType,
    val targetBarcode: String,
    val newBarcode: String? = null,
    val newName: String? = null,
    val newCategory: String? = null,
    val newPrice: String? = null,
    val newNotes: String? = null,
    val senderAdminName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val acknowledgedPeers: List<PeerAckRecord> = emptyList(),
    val signatureB64: String = ""
) {
    fun hasAnyOverwriteField(): Boolean =
        !newBarcode.isNullOrBlank() ||
            newName != null ||
            newCategory != null ||
            newPrice != null ||
            newNotes != null

    /**
     * Deterministic canonical representation signed by the store Admin's ECDSA private key.
     */
    fun canonicalSigningPayload(): String =
        "$commandId|${type.name}|$targetBarcode|${newBarcode.orEmpty()}|${newName.orEmpty()}|${newCategory.orEmpty()}|${newPrice.orEmpty()}|${newNotes.orEmpty()}|$timestamp"

    fun toJson(): JSONObject = JSONObject().apply {
        put("commandId", commandId)
        put("type", type.name)
        put("targetBarcode", targetBarcode)
        if (!newBarcode.isNullOrBlank()) {
            put("newBarcode", newBarcode)
        }
        if (newName != null) {
            put("newName", newName)
        }
        if (newCategory != null) {
            put("newCategory", newCategory)
        }
        if (newPrice != null) {
            put("newPrice", newPrice)
        }
        if (newNotes != null) {
            put("newNotes", newNotes)
        }
        put("senderAdminName", senderAdminName)
        put("timestamp", timestamp)
        if (signatureB64.isNotBlank()) {
            put("signatureB64", signatureB64)
        }
        val ackArr = JSONArray()
        acknowledgedPeers.forEach { ackArr.put(it.toJson()) }
        put("acknowledgedPeers", ackArr)
    }

    companion object {
        fun fromJson(obj: JSONObject): AdminMaintenanceCommand? {
            val commandId = obj.optString("commandId", "").trim().takeIf { it.isNotEmpty() } ?: return null
            val typeStr = obj.optString("type", "DELETE")
            val type = try {
                MaintenanceCommandType.valueOf(typeStr)
            } catch (_: Exception) {
                MaintenanceCommandType.DELETE
            }
            val targetBarcode = obj.optString("targetBarcode", "").trim()
            if (targetBarcode.isEmpty()) return null
            val newBarcode = obj.optString("newBarcode", "").trim().takeIf { it.isNotEmpty() }
            val newName = if (obj.has("newName") && !obj.isNull("newName")) {
                obj.optString("newName", "").trim().takeIf { it.isNotEmpty() }
            } else null
            val newCategory = if (obj.has("newCategory") && !obj.isNull("newCategory")) {
                obj.optString("newCategory", "").trim()
            } else null
            val newPrice = if (obj.has("newPrice") && !obj.isNull("newPrice")) {
                obj.optString("newPrice", "").trim()
            } else null
            val newNotes = if (obj.has("newNotes") && !obj.isNull("newNotes")) {
                obj.optString("newNotes", "").trim()
            } else null
            val senderAdminName = obj.optString("senderAdminName", "Admin")
            val timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            val signatureB64 = obj.optString("signatureB64", "").trim()
            val ackArr = obj.optJSONArray("acknowledgedPeers")
            val acks = mutableListOf<PeerAckRecord>()
            if (ackArr != null) {
                for (i in 0 until ackArr.length()) {
                    val ackObj = ackArr.optJSONObject(i) ?: continue
                    val rec = PeerAckRecord.fromJson(ackObj) ?: continue
                    acks.add(rec)
                }
            }
            return AdminMaintenanceCommand(
                commandId = commandId,
                type = type,
                targetBarcode = targetBarcode,
                newBarcode = newBarcode,
                newName = newName,
                newCategory = newCategory,
                newPrice = newPrice,
                newNotes = newNotes,
                senderAdminName = senderAdminName,
                timestamp = timestamp,
                acknowledgedPeers = acks,
                signatureB64 = signatureB64
            )
        }
    }
}

enum class MaintenanceSyncBadgePhase {
    IDLE,
    WAITING_TURN,
    SYNCING,
    STATS_SYNCING,
    RECEIVING_SYNC,
    SENDING_SYNC,
    AWAITING_CONFIRMATION,
    APPLYING_SYNC,
    COMPLETED,
    COMPLETED_DOUBLE,
    ERROR,
    APP_UPDATE_AVAILABLE,
    APP_UPDATE_DOWNLOADING,
    APP_UPDATE_READY_TO_INSTALL
}

data class MaintenanceSyncBadgeState(
    val phase: MaintenanceSyncBadgePhase = MaintenanceSyncBadgePhase.IDLE,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val peerName: String = "",
    val sessionId: Long = 0L,
    val progressFraction: Float = 0f,
    val hasKnownTotalBytes: Boolean = false,
    val statusMessage: String = "",
    val isReopenableSync: Boolean = false
)

